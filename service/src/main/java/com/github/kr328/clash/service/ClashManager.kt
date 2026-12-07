package com.github.kr328.clash.service

import com.github.kr328.clash.service.store.UserRulesStore
import kotlinx.coroutines.sync.withLock
import com.github.kr328.clash.service.clash.module.configLoadLock
import com.github.kr328.clash.service.clash.module.coreConfig
import com.github.kr328.clash.service.clash.module.coreProfile
import android.content.Context
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.common.util.backgroundScope
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.bridge.Bridge
import com.github.kr328.clash.core.model.*
import com.github.kr328.clash.service.data.ImportedDao
import com.github.kr328.clash.service.data.Selection
import com.github.kr328.clash.service.data.SelectionDao
import com.github.kr328.clash.service.data.carriedSelections
import com.github.kr328.clash.service.data.renamedFor
import com.github.kr328.clash.service.model.LogSlice
import com.github.kr328.clash.service.model.ShareState
import com.github.kr328.clash.service.clash.module.ShareModule
import com.github.kr328.clash.service.clash.module.MobileModule
import com.github.kr328.clash.service.model.MobileState
import com.github.kr328.clash.service.model.CoreConfig
import com.github.kr328.clash.service.remote.IClashManager
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.AgeKeys
import com.github.kr328.clash.service.util.directorySwap
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.util.sendOverrideChanged
import com.github.kr328.clash.service.util.sendSelectorChanged
import kotlinx.coroutines.*

class ClashManager(private val context: Context) : IClashManager,
    CoroutineScope by backgroundScope("ClashManager") {
    private val store = ServiceStore(context)

    /** Профиль и время его файла, уже загруженные ради замера. */
    private var previewLoaded: Pair<java.util.UUID, Long>? = null

    /**
     * Интерфейс ушёл — профиль, загруженный ради показа узлов ([loadForPreview]), из ядра убираем.
     * Иначе при выключенном VPN процесс службы оставался с загруженным профилем и его таймерами:
     * проверки групп, NTP, обновления провайдеров (аудит, perf 1.3, F-208).
     */
    fun unloadPreview() {
        // Замок занят — конфиг грузит туннель, и ядро уже его.
        if (!configLoadLock.tryLock()) return

        try {
            if (previewLoaded == null || StatusProvider.serviceRunning) return

            Clash.reset()

            previewLoaded = null
            coreProfile = null
        } finally {
            configLoadLock.unlock()
        }
    }

    override fun queryTunnelState(): TunnelState = BackupRuntime.serviceClient(context) {
        Clash.queryTunnelState()
    }

    override fun queryCoreVersion(): String {
        return Bridge.nativeCoreVersion().replace("_", "-")
    }

    override fun queryTrafficTotal(): Long {
        return Clash.queryTrafficTotal()
    }

    override fun queryTrafficNow(): Long {
        return Clash.queryTrafficNow()
    }

    override fun queryProxyGroupNames(excludeNotSelectable: Boolean): List<String> = BackupRuntime.serviceClient(context) {
        Clash.queryGroupNames(excludeNotSelectable)
    }

    override suspend fun queryProfileGroups(): List<ProfileGroup> = BackupRuntime.serviceClient(context) {
        val active = store.activeProfile ?: return@serviceClient emptyList()

        val groups = Clash.queryProfileGroups(context.importedDir.resolve(active.toString()).absolutePath)
        val selected = SelectionDao().querySelections(active).renamedFor(groups.map { it.name }.toSet())
            .associate { it.proxy to it.selected }

        return@serviceClient groups.map { group ->
            // Ядро про сохранённый выбор не знает: в файле профиля его нет.
            group.copy(now = selected[group.name] ?: group.proxies.firstOrNull().orEmpty())
        }
    }

    override suspend fun queryProfileNetwork(uuid: java.util.UUID?): ProfileNetwork = BackupRuntime.serviceClient(context) {
        val profile = uuid ?: store.activeProfile ?: return@serviceClient ProfileNetwork()

        return@serviceClient synchronized(directorySwap) {
            Clash.queryProfileNetwork(context.importedDir.resolve(profile.toString()).absolutePath)
        }
    }

    /**
     * Замер узлов при выключенном туннеле (D-63).
     *
     * Ядру для этого нужен разобранный конфиг: имена групп и участники живут в нём.
     * Туннель при этом не поднимается, а сессионный оверрайд глушит всё, что слушает
     * порты: от ядра нужны только исходящие соединения до узлов.
     *
     * Загружаем не чаще, чем надо: повторный вызов на том же профиле ничего не делает.
     */
    override suspend fun loadForPreview(): Boolean = BackupRuntime.serviceClient(context) {
        configLoadLock.withLock {
            // Туннель уже поднят — конфиг в ядре и так настоящий, трогать нельзя.
            // Признак именно `serviceRunning`: поле с именем профиля после остановки
            // остаётся заполненным, оно только для показа. Проверка — под замком загрузки
            // (D-110): иначе замер мог наложить свои правки поверх конфига туннеля.
            if (StatusProvider.serviceRunning) return@withLock true

            val active = store.activeProfile ?: return@withLock false
            val imported = ImportedDao().queryByUUID(active) ?: return@withLock false

            val dir = context.importedDir.resolve(active.toString())
            val stamp = active to dir.resolve("config.yaml").lastModified()

            // Одной отметки мало: после остановки туннеля ядро выгружает профиль, а отметка
            // остаётся, и список узлов молча становился пустым. Верим ей, только пока ядро
            // и правда отвечает группами.
            if (stamp == previewLoaded && Clash.queryGroupNames(false).isNotEmpty()) return@withLock true

            runCatching {
                val override = Clash.queryOverride(Clash.OverrideSlot.Session)

                override.mixedPort = 0
                override.httpPort = 0
                override.socksPort = 0
                override.redirectPort = 0
                override.tproxyPort = 0
                override.listeners = emptyList()
                override.allowLan = false
                // The profile's DNS stays on: node names resolve through it as they will with the
                // tunnel up. Only its server is left without an address (D-306).
                override.dns.listen = ""

                Clash.patchOverride(Clash.OverrideSlot.Session, override)

                AgeKeys.apply()
                Clash.setUserRules(UserRulesStore(context).raw(active))
                ProfileProcessor.publishLock.withLock { Clash.load(dir).await() }

                // Выбор узла показываем тот же, что применится при запуске.
                SelectionDao().carriedSelections(active, Clash.queryGroupNames(false).toSet()).forEach {
                    Clash.patchSelector(it.proxy, it.selected)
                }

                keepGlobalOffDirect(active)

                previewLoaded = stamp
                coreProfile = active

                true
            }.getOrElse {
                // The caller left (D-500): kaidl ends the call, nothing failed.
                if (it is CancellationException) throw it

                Log.w("Load profile for preview: $it", it)

                false
            }
        }
    }

    override fun setLogLevel(level: LogMessage.Level) {
        Clash.setLogLevel(level)
    }

    override fun patchStoredSelector(group: String, name: String): Unit = BackupRuntime.serviceClient(context) {
        val active = store.activeProfile ?: return@serviceClient

        // With the VPN off the core may hold no config: the main group is then the one saved to bring back.
        if (group == MobileModule.mainGroup() || group == store.mobileBackGroup) MobileModule.manual(context)

        // A Binder thread: Room 2 blocked it the same way inside its non-suspend DAO calls.
        runBlocking { SelectionDao().setSelected(Selection(active, group, name)) }
    }

    override fun queryProxyGroup(name: String, proxySort: ProxySort): ProxyGroup = BackupRuntime.serviceClient(context) {
        Clash.queryGroup(name, proxySort)
    }

    override fun queryProviders(): ProviderList = BackupRuntime.serviceClient(context) {
        ProviderList(Clash.queryProviders())
    }

    /**
     * Раньше режим менялся через оверрайд с рассылкой, и служба заново грузила весь конфиг:
     * секунды, перемер всех узлов, а чип на экране ждал этого. Теперь ядро переключается
     * на лету, а оверрайд без рассылки нужен, чтобы выбор пережил следующую загрузку —
     * например, обновление подписки. Под замком загрузки: иначе она могла прочитать
     * оверрайд до записи и вернуть прежний режим.
     */
    override suspend fun setMode(mode: TunnelState.Mode) = BackupRuntime.serviceClient(context) {
        configLoadLock.withLock {
            val override = Clash.queryOverride(Clash.OverrideSlot.Session)

            override.mode = mode

            Clash.patchOverride(Clash.OverrideSlot.Session, override)

            Clash.setTunnelMode(mode)

            store.activeProfile?.let { keepGlobalOffDirect(it) }

            Unit
        }
    }

    override fun validateConfig(path: String): String = Clash.validateConfig(path)

    override fun queryOverride(slot: Clash.OverrideSlot): ConfigurationOverride {
        // Постоянный оверрайд читают настройки ради тумблера журнала — сверяем его срок (D-224).
        if (slot == Clash.OverrideSlot.Persist) VerboseLog.check(context)

        return Clash.queryOverride(slot)
    }

    override suspend fun patchSelector(group: String, name: String): Boolean = BackupRuntime.serviceClient(context) {
        // A node of the main group picked by the person holds against «Мобильная сеть» until the network changes.
        if (group == MobileModule.mainGroup()) MobileModule.manual(context)

        // Under the load's lock: a load swapping the config and its subscription's mark between the pick and its
        // saving put the pick under the other subscription.
        val picked = configLoadLock.withLock {
            Clash.patchSelector(group, name).also {
                // A pick the core refused keeps the saved one, which the group still uses; a group gone from the
                // config loses its record at the next load (ConfigurationModule).
                if (it) coreProfile?.let { profile -> SelectionDao().setSelected(Selection(profile, group, name)) }
            }
        }

        if (picked) context.sendSelectorChanged()

        return@serviceClient picked
    }

    override fun patchOverride(slot: Clash.OverrideSlot, configuration: ConfigurationOverride) {
        Clash.patchOverride(slot, configuration)

        // Журнал включили — отсюда идут его сутки, выключили — будильник снимается (D-224).
        if (slot == Clash.OverrideSlot.Persist) VerboseLog.check(context)

        context.sendOverrideChanged()
    }

    override fun clearOverride(slot: Clash.OverrideSlot) {
        Clash.clearOverride(slot)
    }

    override fun probeProxy(name: String): ProbeResult {
        return Clash.probeProxy(name)
    }

    override suspend fun healthCheck(group: String) {
        return Clash.healthCheck(group).await()
    }

    override suspend fun healthCheckChosen(group: String) {
        return Clash.healthCheckChosen(group).await()
    }

    override suspend fun updateProvider(type: Provider.Type, name: String): Unit = BackupRuntime.serviceClient(context) {
        return@serviceClient Clash.updateProvider(type, name).await()
    }

    override suspend fun queryLogs(epoch: Long, after: Long): LogSlice {
        return LogTail.read(epoch, after)
    }

    override fun clearLogs() {
        LogTail.clear()
    }

    override fun queryConnections(): List<Connection> = Clash.queryConnections()

    override fun closeAllConnections() {
        Clash.closeAllConnections()
    }

    override fun closeConnections(ids: List<String>) {
        Clash.closeConnections(ids)
    }

    override fun queryShare(): ShareState =
        ShareModule.active?.state ?: ShareState(closed = ShareModule.providerClosed, password = store.sharePassword)

    override suspend fun setShare(on: Boolean): ShareState = ShareModule.active?.turn(on) ?: queryShare()

    override suspend fun setSharePassword(on: Boolean): ShareState {
        ShareModule.active?.let { return it.password(on) }

        store.sharePassword = on

        return queryShare()
    }

    override suspend fun newSharePassword(): ShareState = ShareModule.active?.renew() ?: queryShare()

    override suspend fun queryMobile(): MobileState = BackupRuntime.serviceClient(context) { MobileModule.state(context) }

    override suspend fun setMobile(on: Boolean, profile: String, nodes: List<String>, provider: Boolean): MobileState = BackupRuntime.serviceClient(context) {
        val uuid = profile.takeIf { it.isNotEmpty() }?.let(java.util.UUID::fromString)
        val preset = if (provider) MobileModule.presetOf(context, uuid) else emptyList()
        val follow = preset.isNotEmpty()
        val list = if (follow) preset else nodes

        store.mobileSetUp = true

        // A sheet closed without a change, a node put back where it was: nothing to switch again.
        if (on == store.mobileOn && uuid == store.mobileProfile && list == store.mobileNodes && follow == store.mobileProvider)
            return@serviceClient MobileModule.state(context)

        store.mobileOn = on
        store.mobileProfile = uuid
        store.mobileNodes = list
        store.mobileProvider = follow

        // Off: nothing is brought back or shown, with the VPN off too.
        if (!on) MobileModule.forget(context)

        MobileModule.active?.changed()

        // The picked subscription's files come now, not inside the first switch to it.
        if (on && uuid != null) ProfileProcessor.prefetch(context, uuid)

        return@serviceClient MobileModule.state(context)
    }

    override fun queryCoreConfig(): CoreConfig = coreConfig

    override suspend fun queryMobileNodes(profile: String): List<String> = BackupRuntime.serviceClient(context) {
        val uuid = java.util.UUID.fromString(profile)

        // The core knows the members a file does not name (`use:` providers); it runs only the active subscription.
        if (StatusProvider.serviceRunning && uuid == store.activeProfile) {
            MobileModule.mainGroup()?.let { main -> MobileModule.members(main).let { if (it.isNotEmpty()) return@serviceClient it } }
        }

        return@serviceClient Clash.queryProfileGroups(context.importedDir.resolve(profile).absolutePath)
            .firstOrNull { it.type.equals("select", ignoreCase = true) }
            ?.proxies.orEmpty()
    }
}

/**
 * Группу GLOBAL, которую провайдер не описал, ядро собирает само, и первым в ней — а значит,
 * выбранным — стоит DIRECT (F-125). В режиме Global весь трафик тогда шёл мимо прокси. Если
 * выбран встроенный выход и человек его сам не выбирал, ставим первый настоящий узел (D-136).
 * Выбор не запоминаем: при следующей загрузке он получится тот же. Сбой здесь загрузку
 * профиля не ломает — остаётся выбор ядра.
 */
internal suspend fun keepGlobalOffDirect(profile: java.util.UUID) = runCatching {
    if (Clash.queryTunnelState().mode != TunnelState.Mode.Global) return@runCatching

    val selections = SelectionDao()
    val stored = selections.querySelections(profile).firstOrNull { it.proxy == GLOBAL }?.selected
    val global = Clash.queryGroup(GLOBAL, ProxySort.Default)

    // A stored pick the core did not apply (its node is gone) is no longer the person's choice.
    if (stored != null && stored != global.now) selections.removeSelections(profile, listOf(GLOBAL))

    globalOffDirectPick(stored, global)?.let { Clash.patchSelector(GLOBAL, it) }
}.onFailure { Log.w("Keep GLOBAL off DIRECT: $it", it) }

/**
 * The node to put in [global] instead of a built-in exit, or null to leave it. Only a [stored] pick the core
 * applied counts as the person's own, a `DIRECT` one included.
 */
internal fun globalOffDirectPick(stored: String?, global: ProxyGroup): String? {
    if (stored == global.now) return null
    if (global.proxies.firstOrNull { it.name == global.now }?.type !in BUILTIN_PROXY_TYPES) return null

    return global.proxies.firstOrNull { it.type !in BUILTIN_PROXY_TYPES }?.name
}

private const val GLOBAL = "GLOBAL"

/** Встроенные выходы ядра: имена типов из `constant/adapters.go` mihomo. */
val BUILTIN_PROXY_TYPES = setOf("Direct", "Reject", "RejectDrop", "Compatible", "Pass", "PassRule", "Dns")
