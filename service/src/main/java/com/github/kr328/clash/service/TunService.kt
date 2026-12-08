package com.github.kr328.clash.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import com.github.kr328.clash.common.compat.pendingIntentFlags
import com.github.kr328.clash.common.compat.registerReceiverCompat
import com.github.kr328.clash.common.compat.startForegroundServiceCompat
import com.github.kr328.clash.common.constants.Components
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.constants.Permissions
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.service.clash.clashRuntime
import com.github.kr328.clash.service.clash.module.*
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.ProfileNetwork
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.service.util.Cidr
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.service.model.AccessControlMode
import com.github.kr328.clash.service.util.PackageFilter
import com.github.kr328.clash.service.util.directorySwap
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.store.ConfigAppsStore
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.cancelAndJoinBlocking
import com.github.kr328.clash.service.util.parseCIDR
import com.github.kr328.clash.service.util.sendClashStarted
import com.github.kr328.clash.service.util.sendClashStopped
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.select
import java.net.InetSocketAddress
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.measureTime

class TunService : VpnService(), CoroutineScope by CoroutineScope(Dispatchers.Default) {
    private val self: TunService
        get() = this

    private var reason: String? = null
    private var ownsTunnel = false
    private val tunnelClosed = CompletableDeferred<Unit>()

    /** С каким режимом блокировки собран текущий туннель. */
    private var lockdownApplied = false

    // Android 10+: an older system does not tell the app whether it is always-on or locked down (D-482).
    private val lockdownOn: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isLockdownEnabled
    private val alwaysOn: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isAlwaysOn

    private data class TunPolicy(val profile: ProfileNetwork, val changes: PackageFilter.Changes)

    /** The policy and proxy installed on the current interface. Guarded by [openLock]. */
    private var builtPolicy: TunPolicy? = null
    private var loadedPolicy: TunPolicy? = null
    private var httpAddress: InetSocketAddress? = null
    private val openLock = Any()

    /** This instance's [TunModule.owner], for the stop in [onDestroy]. */
    @Volatile
    private var tunOwner = 0L

    /** `elapsedRealtime` of [onCreate]: the connect's timing line counts from it (D-454). */
    private var createdAt = 0L

    /**
     * Apps the filter names that were installed while this tunnel is up, once for each install; [openLock] guards it.
     * Android works out the tunnel's uid ranges anew only when `establish()` is given another list of names than the
     * last time: the same names are a seamless handover that keeps the old ranges, so the new app stayed on the wrong
     * side (F-445). Naming these once more makes the list differ.
     */
    private var installedLate = emptyList<String>()

    /**
     * Set once this instance is asked off or its runtime ends. Android keeps a VPN service bound until its interface is
     * gone, so a start in that time is delivered here, and the instance it starts again is never destroyed: no tunnel,
     * every screen saying on, stops unheard (F-492). Such a start brings up the next instance instead ([restartWanted]).
     */
    @Volatile
    private var stopping = false
    @Volatile
    private var revoked = false
    private var restartWanted = false

    /** [stopping] came from a stop sent before [onCreate]: the start that created this instance is not a new one. */
    private var stoppedBeforeStart = false

    /**
     * Heard from [onCreate] on: the runtime's own receiver came up only after the previous runtime's cleanup and the
     * core's reset, and a stop before it was lost while every screen already showed the VPN on (F-492).
     */
    private val stops = Channel<Unit>(Channel.CONFLATED)
    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d("User request close")

            stopping = true
            // Asked off, whoever asked (the notification's button too): a toggle sent while this instance is still
            // going down sees it off, and no restore brings it back (F-423).
            ServiceStore(self).apply {
                tunnelStartedAt = 0
                stopRequestedAt = 0
            }
            stops.trySend(Unit)
        }
    }

    private val network by lazy { NetworkObserveModule(self) }

    private val runtime = clashRuntime {
        val store = ServiceStore(self)

        // До первой загрузки конфига: истёкший «Подробный журнал» в неё уже не попадёт (D-224).
        runCatching { VerboseLog.check(self) }

        val tun = install(TunModule(self) { stopping })
        tunOwner = tun.owner
        // Before the config starts loading: a socket its downloads open before this stays unprotected, and once the
        // interface is up its packets go into the tunnel (D-431). Every stop releases it: TunModule's finally, onDestroy.
        tun.protectEarly()

        // Первая проверка групп с автовыбором идёт при загрузке конфига, а конфиг и туннель
        // встают одновременно: кто первым — дело случая. Проверка до туннеля или в первые
        // мгновения после него записывает узлы мёртвыми, и автовыбор держит первый попавшийся
        // до пяти минут. Перемеряем один раз, когда готово и то и другое: запускает тот,
        // кто закончил вторым (D-110). Флаги ставятся до проверки чужого — хотя бы одна
        // сторона увидит другую; дважды не запустится.
        val rechecked = AtomicBoolean(false)
        val tunOpened = AtomicBoolean(false)
        val recheck = {
            if (rechecked.compareAndSet(false, true)) Clash.healthCheckAuto()
        }

        val config = install(ConfigurationModule(self) { uuid, apply -> tun.applyConfig(uuid, apply) }.apply {
            onLoaded = { if (tunOpened.get()) recheck() }
        })
        install(network)
        val lockdown = install(LockdownModule(self))

        if (store.dynamicNotification)
            install(DynamicNotificationModule(self))
        else
            install(StaticNotificationModule(self))

        install(AppListCacheModule(self))
        install(TimeZoneModule(self))
        install(SuspendModule(self))
        install(ShareModule(self))
        install(MobileModule(self) { config.ready })

        try {
            // Asked off by now: the interface is not built at all. A stop during the build takes it down at the loop.
            if (stopping) return@clashRuntime

            synchronized(openLock) { tun.open(resetMs = resetMs, policy = loadedPolicy) }

            // After the first build: it has every app installed before it, only a later install matters (D-454).
            val installs = install(AppInstallModule(self))

            tunOpened.set(true)

            // В самописец: «постоянный VPN» и блокировка без VPN меняют маршруты (F-110).
            Log.i("Tunnel up: always-on=$alwaysOn, lockdown=$lockdownOn")

            if (config.ready) {
                recheck()
            }

            while (isActive) {
                val quit = select<Boolean> {
                    stops.onReceive {
                        true
                    }
                    config.onEvent {
                        reason = it.message

                        true
                    }
                    // Android 8–9 as CMFA did it (D-482); from 10 the system follows the default network itself.
                    // The event is read on every version, or nothing drains the module's queue. It is the best network
                    // left: the one an event was about could be the network just lost. None — the system's default.
                    network.onEvent {
                        network.applyUnderlyingNetwork(self)

                        false
                    }
                    // Блокировку включили или выключили — пересобираем туннель на месте:
                    // ядро само подменит старый интерфейс новым.
                    lockdown.onEvent {
                        val rebuilt = synchronized(openLock) {
                            val now = lockdownOn
                            now != lockdownApplied && tun.open(now, policy = builtPolicy)
                        }
                        if (rebuilt && !stopping) sendClashStarted()

                        false
                    }
                    // An app the filter names was installed with the tunnel up: the interface was built without
                    // it, so it is on the wrong side until rebuilt (D-454). Open connections break once.
                    installs.onEvent { installed ->
                        val now = lockdownOn

                        val rebuilt = synchronized(openLock) {
                            val named = installed.namedBy(
                                PackageFilter.decide(
                                    store.accessControlMode, store.accessControlPackages, builtPolicy?.profile ?: ProfileNetwork(),
                                    builtPolicy?.changes ?: PackageFilter.Changes(),
                                )
                            )

                            when {
                                named.isEmpty() -> false

                                // While Android swaps the old network for the new one, no rule sends the apps
                                // into a tunnel for tens of milliseconds, and what they send then leaves with the
                                // phone's own address (F-446). Its lockdown drops those packets instead, so only
                                // under it is the rebuild done; otherwise the app waits for the next connect.
                                !now -> {
                                    Log.i("An app the filter names was installed: no lockdown, it waits for the next connect")

                                    false
                                }

                                else -> {
                                    Log.i("An app the filter names was installed: rebuilding the interface")

                                    tun.open(now, policy = builtPolicy, lateInstalls = installedLate + named)
                                }
                            }
                        }

                        if (rebuilt && !stopping) sendClashStarted()

                        false
                    }
                }

                if (quit) break
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Create clash runtime: ${e.message}", e)

            reason = e.message
        } finally {
            withContext(NonCancellable) {
                tun.close()

                stopping = true
                stopSelf()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        if (StatusProvider.serviceRunning || !BackupRuntime.serviceReady(this)) {
            // Started through startForegroundService: stopping before startForeground still kills the process on
            // Android 9+, so go foreground first. onDestroy leaves a running instance alone (D-661).
            StaticNotificationModule.createNotificationChannel(this)
            StaticNotificationModule.notifyLoadingNotification(this)
            return stopSelf()
        }

        ownsTunnel = true
        tunnels.add(this)
        StatusProvider.serviceRunning = true
        createdAt = SystemClock.elapsedRealtime()

        registerReceiverCompat(
            stopReceiver, IntentFilter(Intents.ACTION_CLASH_REQUEST_STOP), Permissions.RECEIVE_SELF_BROADCASTS,
        )

        // A stop sent before the receiver above was up: the runtime then builds no interface. Bounded in time, so a
        // stop that found nothing to stop holds back no later start but one within seconds.
        ServiceStore(this).apply {
            val asked = stopRequestedAt
            if (asked != 0L && System.currentTimeMillis() - asked in 0..STOP_PENDING_MS) {
                Log.i("Asked off while starting")

                stopping = true
                stoppedBeforeStart = true
            }
            stopRequestedAt = 0
        }

        // Причина прошлой остановки к новому подъёму не относится (D-227).
        StopNotice.clear(this)

        FlightRecorder.attachCore()

        // Отсюда считается время работы туннеля на главном экране.
        ServiceStore(this).tunnelStartedAt = System.currentTimeMillis()

        StaticNotificationModule.createNotificationChannel(this)
        StaticNotificationModule.notifyLoadingNotification(this)

        // Страж поднимет туннель, если процесс умрёт на ходу (D-90). Стартуем после
        // уведомления: служба уже на переднем плане, и фоновый запуск разрешён.
        startService(TunGuard::class.intent)

        runtime.launch()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!ownsTunnel) return START_NOT_STICKY
        if (!BackupRuntime.serviceReady(this)) return START_NOT_STICKY

        // The receiver and this both run on the main thread, so a start after a stop always sees it. stopSelf() takes
        // back what the start asked of Android, and onDestroy brings up the next instance. A runtime that ends by
        // itself sets [stopping] on its own thread: a start just before that joins this instance and hears its stop
        // with the reason, which is right — starting again would only fail the same way.
        if (stopping) {
            if (stoppedBeforeStart) stoppedBeforeStart = false else restartWanted = !revoked

            stopSelf()
        } else {
            sendClashStarted()
        }

        return super.onStartCommand(intent, flags, startId)
    }

    override fun onRevoke() {
        revoked = true
        stopping = true
        stops.trySend(Unit)
        super.onRevoke()
    }

    override fun onDestroy() {
        if (!ownsTunnel) {
            super.onDestroy()
            return
        }

        stopping = true
        // Not registered when onCreate found another instance running.
        runCatching { unregisterReceiver(stopReceiver) }

        // Off the main thread: the stop waits for a tunnel swap or a socket protect in flight, and Android counted
        // that against the service (1.2). The owner keeps a late one off the next instance's tunnel.
        val owner = tunOwner
        Thread({
            try {
                TunModule.requestStop(owner)
                tunnelClosed.complete(Unit)
            } catch (failure: Throwable) {
                tunnelClosed.completeExceptionally(failure)
                throw failure
            }
        }, "TunService stop").start()

        StatusProvider.serviceRunning = false

        ServiceStore(this).apply {
            tunnelStartedAt = 0
            lockdownOffline = false
        }

        // Остановка штатная — поднимать после неё нечего.
        stopService(TunGuard::class.intent)

        // До сообщения об остановке: главная по нему перечитывает причину с диска (D-227).
        reason?.let { StopNotice.show(this, it) }

        sendClashStopped(reason)

        // The runtime's cleanup resets the core, which waits while a config is still loading — up to the 20 s
        // of a provider download. On the main thread that froze `:background`: an ANR, and a start tapped
        // meanwhile could not reach startForeground in time. The next start waits for this runtime anyway
        // (`globalLock` in ClashRuntime), so the wait here can be short.
        cancelAndJoinBlocking(STOP_WAIT_MS)

        Log.i("TunService destroyed: ${reason ?: "successfully"}")

        // Allowed from the background: the prepared VPN app may start its service (F-113).
        if (restartWanted && !revoked && BackupRuntime.serviceReady(this)) {
            Log.i("Started while going down: starting again")

            startForegroundServiceCompat(TunService::class.intent)
        }

        Global.launch(Dispatchers.Main.immediate) {
            this@TunService.coroutineContext.job.join()
            runCatching { tunnelClosed.await() }
            tunnels.remove(this@TunService)
        }
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)

        runtime.requestGc()
    }


    /**
     * Какие приложения идут в туннель.
     *
     * Android разрешает либо белый список, либо чёрный, но не оба сразу, поэтому порядок
     * такой: если профиль задал `include-package`, это белый список, иначе — чёрный из
     * `exclude-package`. Выбор человека в настройках складывается с профильным, а не
     * отменяет его: список провайдера нужен, чтобы банковские и госприложения видели сеть
     * без VPN, и молча его терять нельзя.
     *
     * Returns what the system took of the list.
     */
    private fun applyPackageFilter(
        builder: Builder, store: ServiceStore, policy: TunPolicy, lateInstalls: List<String>,
    ): Filtered {
        val mode = store.accessControlMode
        // An uninstalled app's mark alone left «Через VPN» with Ducker the only app in the tunnel (D-677). The stored
        // mark stays: the app counts again once installed. «Без VPN» keeps it, so a reinstall rebuilds as D-454 says.
        val chosen = store.accessControlPackages.let { marks ->
            if (mode != AccessControlMode.AcceptSelected) marks
            else marks.filterTo(HashSet()) { runCatching { packageManager.getApplicationInfo(it, 0) }.isSuccess }
        }
        val decision = PackageFilter.decide(mode, chosen, policy.profile, policy.changes)

        val allowed = decision.allowed

        if (allowed != null) {
            val asked = allowed + packageName
            val accepted = asked.count { runCatching { builder.addAllowedApplication(it) }.isSuccess }

            lateInstalls.forEach { if (it in asked) runCatching { builder.addAllowedApplication(it) } }

            return Filtered(accepted, asked.size, outside = true)
        }

        // В списке провайдера сотни пакетов, а стоит из них горстка: считаем только те,
        // что система приняла.
        // The Builder takes a name that is not installed as well (F-445), so the count is every name asked.
        val asked = decision.denied - packageName
        val accepted = asked.count { runCatching { builder.addDisallowedApplication(it) }.isSuccess }

        lateInstalls.forEach { if (it in asked) runCatching { builder.addDisallowedApplication(it) } }

        return Filtered(accepted, asked.size, outside = accepted > 0)
    }

    /** How many of the [asked] names the system [accepted]; [outside] — some app is left past the tunnel. */
    private class Filtered(val accepted: Int, val asked: Int, val outside: Boolean)

    private fun TunModule.applyConfig(uuid: UUID, apply: () -> Unit) {
        val rebuilt = synchronized(openLock) {
            if (stopping) throw CancellationException()
            val requested = readTunPolicy(uuid)
            val rebuild = builtPolicy != null && requested != builtPolicy
            if (rebuild) {
                Log.i("Subscription TUN policy changed: rebuilding the interface")
                val applied = try {
                    open(lockdownApplied, policy = requested, applyConfig = apply)
                } catch (e: TunModule.TunnelUnavailable) {
                    throw e
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    throw TunModule.TunnelUnavailable(TunModule.START_FAILED, e)
                }
                check(applied) { "VPN interface update rejected by Android" }
            } else {
                apply()
            }
            if (stopping) throw CancellationException()
            loadedPolicy = requested
            rebuild
        }
        if (rebuilt && !stopping) sendClashStarted()
    }

    private fun readTunPolicy(uuid: UUID?): TunPolicy = synchronized(directorySwap) {
        if (uuid == null) {
            TunPolicy(ProfileNetwork().tunValues(), PackageFilter.Changes())
        } else {
            val profile = Clash.queryProfileNetwork(self.importedDir.resolve(uuid.toString()).absolutePath)
            TunPolicy(profile.tunValues(), ConfigAppsStore(self).changes(uuid))
        }
    }

    /**
     * [resetMs] — the core's reset before a connect; null for a rebuild of a running tunnel. [restoring] — this call
     * brings back the previous interface after a failed rebuild, and does not fall back again.
     */
    private fun TunModule.open(
        lockdown: Boolean = false,
        resetMs: Long? = null,
        policy: TunPolicy? = null,
        lateInstalls: List<String> = installedLate,
        applyConfig: () -> Unit = {},
        restoring: Boolean = false,
    ): Boolean {
        if (stopping) throw CancellationException()
        val started = SystemClock.elapsedRealtime()
        val store = ServiceStore(self)

        // Раздел `tun:` профиля ядро на Android не применяет — интерфейс создаём мы,
        // поэтому списки пакетов и признак отключённого DNS читаем сами (F-69).
        val requested: TunPolicy
        val profileMs = measureTime {
            requested = policy ?: readTunPolicy(store.activeProfile)
        }.inWholeMilliseconds
        val profile = requested.profile
        val replacing = builtPolicy != null

        // В режиме «Блокировать соединения без VPN» система режет всё, что идёт мимо
        // туннеля (F-110): исключённые из маршрутов адреса — и домашняя сеть в первую
        // очередь — стали бы недоступны. Поэтому в этом режиме маршрутов не вырезаем,
        // а локальные адреса ядро само отправит напрямую: правило для них в шаблоне
        // есть, а сокеты ядра блокировка не трогает.
        val filtered: Filtered
        val filterMs: Long
        val establishMs: Long
        var candidateHttp: InetSocketAddress? = null

        var recoveryPaused = false
        val descriptor = try {
            with(Builder()) {
                // Interface address
                addAddress(TUN_GATEWAY, TUN_SUBNET_PREFIX)
                if (store.allowIpv6) {
                    addAddress(TUN_GATEWAY6, TUN_SUBNET_PREFIX6)
                }

                // Route
                // Исключения собираем из двух источников: приватные сети (настройка
                // приложения) и `tun.route-exclude-address` из профиля (D-56). Встроенный
                // список приложения задан уже как маршруты-дополнения, поэтому обратно в
                // исключения его переводит та же арифметика.
                val excludedV4 = if (lockdown) emptyList() else buildList {
                    if (store.bypassPrivateNetwork) {
                        addAll(
                            Cidr.complementV4(
                                resources.getStringArray(R.array.bypass_private_route).toList()
                            ).map { "${it.address}/${it.prefix}" }
                        )
                    }

                    addAll(profile.routeExcludeAddress)
                }

                if (excludedV4.isNotEmpty()) {
                    Cidr.complementV4(excludedV4).forEach { addRoute(it.address, it.prefix) }

                    if (store.allowIpv6) {
                        if (store.bypassPrivateNetwork) {
                            resources.getStringArray(R.array.bypass_private_route6)
                                .map(::parseCIDR)
                                .forEach { addRoute(it.ip, it.prefix) }
                        } else {
                            addRoute(NET_ANY6, 0)
                        }
                    }

                    if (!profile.dnsDisabled) {
                        addRoute(TUN_DNS, 32)
                        if (store.allowIpv6) {
                            addRoute(TUN_DNS6, 128)
                        }
                    }
                } else {
                    addRoute(NET_ANY, 0)
                    if (store.allowIpv6) {
                        addRoute(NET_ANY6, 0)
                    }
                }

                // Access Control
                filterMs = measureTime { filtered = applyPackageFilter(this, store, requested, lateInstalls) }.inWholeMilliseconds

                // Blocking
                setBlocking(false)

                // Mtu
                setMtu(TUN_MTU)

                // Session Name
                // Это имя система показывает в своём уведомлении «VPN включён»,
                // поэтому здесь название приложения, а не ядра.
                setSession("ducker")

                // Virtual Dns Server
                // Если профиль отключил DNS ядра, перехватывать запросы нельзя: обслуживать
                // их будет некому. Пусть приложения спрашивают системный DNS через туннель.
                if (!profile.dnsDisabled) {
                    addDnsServer(TUN_DNS)
                    if (store.allowIpv6) {
                        addDnsServer(TUN_DNS6)
                    }
                }

                // Open MainActivity
                setConfigureIntent(
                    PendingIntent.getActivity(
                        self,
                        R.id.nf_vpn_status,
                        Intent().setComponent(Components.MAIN_ACTIVITY),
                        pendingIntentFlags(PendingIntent.FLAG_UPDATE_CURRENT)
                    )
                )

                // Metered
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) setMetered(false)

                // System Proxy: a VPN can set one from Android 10.
                if (store.systemProxy && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    candidateHttp = httpAddress ?: listenHttp()
                    candidateHttp?.let {
                        setHttpProxy(
                            ProxyInfo.buildDirectProxy(
                                it.address.hostAddress,
                                it.port,
                                HTTP_PROXY_BLACK_LIST + if (store.bypassPrivateNetwork) HTTP_PROXY_LOCAL_LIST else emptyList()
                            )
                        )
                    }
                }

                if (store.allowBypass) {
                    allowBypass()
                }

                if (stopping) throw CancellationException()
                pauseListenerRecovery(true)
                recoveryPaused = true
                val descriptor: ParcelFileDescriptor?
                establishMs = measureTime { descriptor = establish() }.inWholeMilliseconds
                descriptor
            }
        } catch (e: RuntimeException) {
            if (stopping || !replacing || e is CancellationException ||
                (e !is IllegalArgumentException && e !is IllegalStateException)
            ) throw e

            if (httpAddress == null && candidateHttp != null) stopHttp()
            if (recoveryPaused) pauseListenerRecovery(false)
            Log.w("VPN rebuild rejected by Android (${e.javaClass.simpleName})")
            return false
        }
        if (descriptor == null) {
            revoked = true
            stopping = true
            throw TunModule.TunnelUnavailable(Failure.VPN_REJECTED)
        }

        // establish() has taken the previous interface down (F-446). On a running tunnel a failure from here brings that
        // one back once, so the VPN stays up on the loaded config instead of stopping (audit H2).
        val fallback = replacing && !restoring
        var held: ParcelFileDescriptor? = null
        val coreMs = try {
            // The core closes the descriptor when its stack fails to start. This copy keeps the new interface up until
            // the previous one is back, so Android hands over between the two rather than dropping the VPN in between:
            // about four times less past the tunnel than without it (F-850).
            if (fallback) held = runCatching { descriptor.dup() }.getOrNull()
            descriptor.use {
                val device = TunModule.TunDevice(
                    // Пока человек не выбрал стек, решает `tun.stack` провайдера (D-56);
                    // выбрал — его выбор главнее, иначе настройка была бы декоративной (D-86).
                    stack = store.tunStackMode.ifEmpty { profile.stack },
                    // Действует только на стеке mips; значение провайдера идёт как есть (D-235).
                    congestion = profile.congestionController,
                    gateway = "$TUN_GATEWAY/$TUN_SUBNET_PREFIX" + if (store.allowIpv6) ",$TUN_GATEWAY6/$TUN_SUBNET_PREFIX6" else "",
                    portal = TUN_PORTAL + if (store.allowIpv6) ",$TUN_PORTAL6" else "",
                    // Перехват DNS имеет смысл, только если запросы есть кому обслуживать.
                    // При `dns.enable: false` в профиле резолвера у ядра нет, и перехваченные
                    // запросы просто умирали бы: имена перестали бы разрешаться совсем.
                    // The native listener disables the virtual portal when the hijack list is empty.
                    dns = when {
                        profile.dnsDisabled -> ""
                        store.dnsHijacking -> NET_ANY
                        else -> TUN_DNS + if (store.allowIpv6) ",$TUN_DNS6" else ""
                    },
                )
                val duration = measureTime { attach(it, device) }.inWholeMilliseconds
                if (stopping) throw CancellationException()
                applyConfig()
                if (stopping) throw CancellationException()
                duration
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!fallback || stopping) throw TunModule.TunnelUnavailable(TunModule.START_FAILED, e)

            Log.w("VPN rebuild failed, restoring the previous interface: ${e.message}")
            // The core keeps the loaded config: apply() either never ran or failed. A false here is the refused rebuild
            // the callers already handle.
            if (!open(lockdownApplied, policy = builtPolicy, restoring = true))
                throw TunModule.TunnelUnavailable(TunModule.START_FAILED, e)
            return false
        } finally {
            held?.close()
        }

        if (httpAddress != null && candidateHttp == null) stopHttp()
        httpAddress = candidateHttp
        lockdownApplied = lockdown
        builtPolicy = requested
        installedLate = lateInstalls
        store.lockdownOffline = filtered.outside && lockdown
        if (replacing) {
            network.applyUnderlyingNetwork(self)
            network.reapplyDns()
        }

        // Where a connect's time goes (D-454). The total of a connect counts from the service's creation, so what the
        // parts leave out shows as the difference. Numbers only: no addresses, no package names (invariant 4).
        val total = SystemClock.elapsedRealtime() - if (resetMs != null) createdAt else started

        Log.i(
            (if (resetMs != null) "Connect $total ms: reset $resetMs, " else "Rebuild $total ms: ") +
                    "profile $profileMs, apps $filterMs (accepted ${filtered.accepted} of ${filtered.asked}), " +
                    "establish $establishMs, core $coreMs"
        )

        // Про блокировку система отвечает только тому, у кого туннель уже поднят: до
        // establish() ответ всегда «нет». Поэтому поднимаемся как обычно и, если режим
        // не совпал, сразу пересобираемся — ядро подменит интерфейс на месте.
        if (!stopping && lockdownOn != lockdown) open(!lockdown, policy = requested)
        return true
    }

    companion object {
        // Main-thread ownership includes services whose destruction has begun but whose runtime is still closing.
        private val tunnels = LinkedHashSet<TunService>()

        internal suspend fun stopForBackup() {
            val closing = withContext(Dispatchers.Main.immediate) {
                tunnels.toList().onEach {
                    it.stopping = true
                    it.restartWanted = false
                    it.stops.trySend(Unit)
                    it.stopSelf()
                }
            }
            closing.forEach {
                it.coroutineContext.job.join()
                it.tunnelClosed.await()
            }
        }

        private const val STOP_WAIT_MS = 3_000L

        /** A cold start of `:background`, a database extraction after an update included, with room to spare. */
        private const val STOP_PENDING_MS = 10_000L
        private const val TUN_MTU = 9000
        private const val TUN_SUBNET_PREFIX = 30
        private const val TUN_GATEWAY = "172.19.0.1"
        private const val TUN_SUBNET_PREFIX6 = 126
        private const val TUN_GATEWAY6 = "fdfe:dcba:9876::1"
        private const val TUN_PORTAL = "172.19.0.2"
        private const val TUN_PORTAL6 = "fdfe:dcba:9876::2"
        private const val TUN_DNS = TUN_PORTAL
        private const val TUN_DNS6 = TUN_PORTAL6
        private const val NET_ANY = "0.0.0.0"
        private const val NET_ANY6 = "::"

        private val HTTP_PROXY_LOCAL_LIST: List<String> = listOf(
            "localhost",
            "*.local",
            "127.*",
            "10.*",
            "172.16.*",
            "172.17.*",
            "172.18.*",
            "172.19.*",
            "172.2*",
            "172.30.*",
            "172.31.*",
            "192.168.*"
        )
        private val HTTP_PROXY_BLACK_LIST: List<String> = listOf(
            "*zhihu.com",
            "*zhimg.com",
            "*jd.com",
            "100ime-iat-api.xfyun.cn",
            "*360buyimg.com",
        )
    }
}

/** What of a subscription the interface is built from: all but `mode`, which the core applies by itself. */
internal fun ProfileNetwork.tunValues() = copy(mode = "")
