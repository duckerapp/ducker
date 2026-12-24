package com.github.kr328.clash.service.clash.module

import android.app.Service
import android.content.Intent
import android.net.*
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.getSystemService
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.asSocketAddressText
import com.github.kr328.clash.service.util.privateDnsOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

/**
 * Its events are the network the tunnel is on after each change, null with none: Android 8–9 is handed it
 * (TunService). Callbacks only queue what they saw; one coroutine drains each burst and decides with [decide]
 * (D-676 «Wave 2 plan», 2c). From Android 12 they follow the network Android itself chose, after its own validation (2b).
 */
class NetworkObserveModule(service: Service) : Module<Network?>(service) {
    private val connectivity = service.getSystemService<ConnectivityManager>()!!
    private val store = ServiceStore(service)
    // Unbounded and trySend: a callback never waits for the decision.
    private val changes: Channel<Change> = Channel(Channel.UNLIMITED)
    private val request = NetworkRequest.Builder().apply {
        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        // Android 9+: older systems reject the unknown capability with an exception. Android 12+ rejects it too,
        // in the request a best-matching callback makes; the network Android chose is a foreground one anyway.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            addCapability(NetworkCapabilities.NET_CAPABILITY_FOREGROUND)
        }
        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
    }.build()

    private sealed class Change(val network: Network) {
        class Available(network: Network) : Change(network)
        class Losing(network: Network, val until: Long) : Change(network)
        class Lost(network: Network) : Change(network)
        class Link(network: Network, val dns: List<String>) : Change(network)
        class Caps(network: Network, val rank: Int, val validated: Boolean) : Change(network)
    }

    // Read and written only by the draining coroutine.
    private val state = NetworkQueueState<Network>(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
    private var dnsDue: Long? = null
    private var waitingFor: Network? = null

    private val dnsLock = Any()
    // Written only by the draining coroutine and the module's cleanup, under [dnsLock].
    private var curDnsList = emptyList<String>()

    /**
     * Какая сеть сейчас основная. По ней и определяется настоящая смена сети: колбэки
     * вроде `onLinkPropertiesChanged` прилетают и без неё — например при обновлении
     * списка DNS или адреса IPv6, — а закрывать соединения на каждый чих нельзя.
     */
    @Volatile
    private var current: Network? = null

    /** Когда подписались на сети, `elapsedRealtime`: от него отсчитываем первую раздачу. */
    private var registeredAt = 0L

    // Only TunService's loop calls applyUnderlyingNetwork: what Android 8–9 was last handed, valid while known.
    private var underlying: Network? = null
    private var underlyingKnown = false

    // The callbacks' own thread: the last link-properties line and how many times it came again unlogged.
    private var linkLine: String? = null
    private var linkRepeats = 0

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Log.i("NetworkObserve onAvailable network=$network")
            changes.trySend(Change.Available(network))
        }

        override fun onLosing(network: Network, maxMsToLive: Int) {
            Log.i("NetworkObserve onLosing network=$network")
            changes.trySend(Change.Losing(network, SystemClock.elapsedRealtime() + maxMsToLive))
        }

        override fun onLost(network: Network) {
            Log.i("NetworkObserve onLost network=$network")
            changes.trySend(Change.Lost(network))
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            // Целиком LinkProperties — около килобайта на строку, и меняется часто: самописец
            // забивался, а с ним адреса телефона (аудит, perf 2.5). Хватает интерфейса и DNS.
            // The same line again (a changed address or route it leaves out) is only counted (D-676 «Wave 2 plan», 2d).
            val line = "NetworkObserve onLinkPropertiesChanged network=$network ${linkProperties.interfaceName} " +
                "dns=${linkProperties.dnsServers} private DNS: ${privateDnsOf(service, linkProperties)}"
            if (line == linkLine) {
                linkRepeats++
            } else {
                Log.i(if (linkRepeats > 0) "$line (previous line repeated $linkRepeats times)" else line)
                linkLine = line
                linkRepeats = 0
            }
            changes.trySend(Change.Link(network, linkProperties.dnsServers.map { it.asSocketAddressText(53) }))
        }

        // Android's own check of the network, which fails too when the Private DNS server does not answer (D-528).
        // From API 26 it follows every onAvailable at once, so the transport comes from here, not from a query.
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            changes.trySend(Change.Caps(network, transportRank(capabilities), validated))
        }

        override fun onUnavailable() {
            Log.i("NetworkObserve onUnavailable")
        }
    }

    private fun register(): Boolean {
        Log.i("NetworkObserve start register")
        return try {
            registeredAt = SystemClock.elapsedRealtime()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // No overload without a Handler; the callbacks only queue, so the main thread is enough.
                connectivity.registerBestMatchingNetworkCallback(request, callback, Handler(Looper.getMainLooper()))
            } else {
                connectivity.registerNetworkCallback(request, callback)
            }

            true
        } catch (e: Exception) {
            Log.w("NetworkObserve register failed", e)

            false
        }
    }

    private fun unregister(): Boolean {
        Log.i("NetworkObserve start unregister")
        try {
            connectivity.unregisterNetworkCallback(callback)
        } catch (e: Exception) {
            Log.w("NetworkObserve unregister failed", e)
        }

        return false
    }

    private fun transportRank(capabilities: NetworkCapabilities): Int {
        // calculate priority based on transport type
        // lower value means higher priority
        // wifi > ethernet > usb tethering > bluetooth tethering > cellular > satellite > other
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> 90
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 0
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> 1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_USB) -> 2
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> 3
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> 4
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_SATELLITE) -> 5
            // TRANSPORT_LOWPAN / TRANSPORT_THREAD / TRANSPORT_WIFI_AWARE are not for general internet access, which will not set as default route.
            else -> 20
        }
    }

    private fun apply(change: Change) {
        val network = change.network
        when (change) {
            is Change.Available -> state.onAvailable(network)
            is Change.Losing -> state.onLosing(network, change.until)
            is Change.Lost -> state.onLost(network)
            is Change.Link -> state.onLink(network, change.dns)
            is Change.Caps -> if (state.onCaps(network, change.rank, change.validated)) {
                Log.i("NetworkObserve network $network validated: ${if (change.validated) "yes" else "no"}")
            }
        }
    }

    /**
     * Соединения, открытые через пропавший интерфейс, сами об этом не узнают и висят до
     * своего таймаута — десятки секунд, в которые приложения кажутся зависшими. Закрываем
     * их сразу, и приложения переподключаются по новой сети (D-59).
     */
    private fun reconcile() {
        val now = SystemClock.elapsedRealtime()
        val previous = state.current
        // Сразу после подписки Android по очереди присылает все уже подключённые сети —
        // «лучшая» за миллисекунды меняется с мобильной на Wi-Fi. Это знакомство, а не смена
        // сети: сброс мультиплекса (D-105) рвал бы проверки узлов, начатые в ту же секунду (D-109).
        val settling = now - registeredAt < SETTLE_MS
        val decision = state.reconcile(curDnsList, now, settling)
        val next = decision.current

        if (decision.move != Move.Wait) waitingFor = null
        if (decision.move.switches) dnsDue = null
        decision.dnsNow?.let(::publishDns)
        if (decision.coalesceDns && dnsDue == null) dnsDue = now + DNS_COALESCE_MS
        current = next

        when (decision.move) {
            Move.Stay, Move.Settle -> Unit

            Move.Wait -> if (waitingFor != decision.best) {
                waitingFor = decision.best
                Log.i("NetworkObserve best network ${decision.best} waits for validation, staying on $previous")
            }

            // При первом появлении сети закрывать нечего: соединений ещё нет. Но это смена сети, и шапка
            // выгрузки её считает (F-517).
            Move.First -> {
                // Another network carries the tunnel from now on, also when it comes after none at all:
                // delay checks made before this moment say nothing about it (D-299).
                store.networkChangedAt = System.currentTimeMillis()
                Log.i("NetworkObserve best network null -> $next")
                // WireGuard waited for this network, see below (F-818).
                Clash.restartWireGuard()
            }

            Move.Switch -> {
                if (next != null) store.networkChangedAt = System.currentTimeMillis()
                Log.i("NetworkObserve best network $previous -> $next, closing connections")

                // Сессии мультиплекса — отдельно: это не соединения туннеля, и без сброса новые
                // потоки уходили бы в канал через прежнюю сеть (D-105).
                Clash.resetMux()
                // WireGuard keeps its peer socket on the old network. With no network a restart would only
                // retry its connect and log each failure, so it waits for the next network (F-818). A switch
                // comes only once Android routes through the new network (D-673, D-676 variant А).
                if (next != null) Clash.restartWireGuard()
                Clash.closeAllConnections()
            }
        }

        if (decision.probeMux) {
            Log.i("NetworkObserve current network $next validated recovered, probing mux sessions")
            Clash.probeMux(force = true)
        }
    }

    private fun flushDns() {
        dnsDue = null
        val network = state.current ?: return
        if (state.dnsFor == network) state.seen[network]?.dns?.let(::publishDns)
    }

    /**
     * Android 8–9 only. Handed again only when the network changes (D-676 «Wave 2 plan», 2d); [rebuilt] after
     * `establish()`, whose new configuration carries none.
     */
    fun applyUnderlyingNetwork(vpn: VpnService, rebuilt: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return
        val network = current
        if (!rebuilt && underlyingKnown && network == underlying) return
        underlyingKnown = vpn.setUnderlyingNetworks(network?.let { arrayOf(it) })
        underlying = network
        Log.i("NetworkObserve underlying network -> $network")
    }

    // TunService calls it from its own thread after a rebuild: the lock keeps a stale list from following a new one.
    fun reapplyDns() = synchronized(dnsLock) {
        Clash.notifyDnsChanged(curDnsList)
    }

    private fun publishDns(dnsList: List<String>) = synchronized(dnsLock) {
        if (curDnsList != dnsList) {
            Log.i("notifyDnsChange $curDnsList -> $dnsList")
            curDnsList = dnsList
            Clash.notifyDnsChanged(dnsList)
        }
    }

    /**
     * A network gone because Wi-Fi was switched off looks in the log exactly like one that dropped (F-517).
     * The Wi-Fi broadcast is sticky: the state at the tunnel's start comes first.
     */
    private fun logSwitch(intent: Intent) {
        when (intent.action) {
            WifiManager.WIFI_STATE_CHANGED_ACTION -> when (intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1)) {
                WifiManager.WIFI_STATE_ENABLED -> Log.i("NetworkObserve Wi-Fi on")
                WifiManager.WIFI_STATE_DISABLED -> Log.i("NetworkObserve Wi-Fi off")
            }
            Intent.ACTION_AIRPLANE_MODE_CHANGED ->
                Log.i("NetworkObserve airplane mode ${if (intent.getBooleanExtra("state", false)) "on" else "off"}")
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun run() {
        val switches = receiveBroadcast(false) {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }

        register()

        try {
            while (true) {
                // The coalesced DNS waits inside this select, so it ends with the loop when the module stops.
                val first = select<Change?> {
                    changes.onReceive { it }
                    switches.onReceive {
                        logSwitch(it)

                        null
                    }
                    dnsDue?.let { due ->
                        onTimeout((due - SystemClock.elapsedRealtime()).coerceAtLeast(0)) {
                            flushDns()

                            null
                        }
                    }
                } ?: continue

                apply(first)
                while (true) apply(changes.tryReceive().getOrNull() ?: break)
                reconcile()

                enqueueEvent(current)
            }
        } finally {
            withContext(NonCancellable) {
                unregister()

                Log.i("NetworkObserve dns = []")
                synchronized(dnsLock) {
                    curDnsList = emptyList()
                    Clash.notifyDnsChanged(curDnsList)
                }
            }
        }
    }
}

/** What the callbacks told about one network; [decide] reads nothing else. */
internal data class NetSeen(
    val rank: Int = UNKNOWN_RANK,
    val validated: Boolean? = null,
    /** `elapsedRealtime` until which Android lingers the network: it routes through another one already. */
    val losingUntil: Long = 0,
    val dns: List<String>? = null,
)

internal enum class Move(val switches: Boolean) {
    Stay(false), Wait(false), Settle(true), First(true), Switch(true),
}

/**
 * Pure burst-and-reconcile state for [NetworkObserveModule], generic in [K] so JVM tests exercise
 * the exact same transition tracking (including single-burst `validated` flaps, D-687).
 */
internal class NetworkQueueState<K>(private val singleBestNetwork: Boolean = false) {
    val seen = LinkedHashMap<K, NetSeen>()
    var current: K? = null
        private set
    private var currentValidated: Boolean? = null
    private var currentSawUnvalidated = false
    var dnsFor: K? = null
        private set

    // A network Android announces again keeps what it already told about it.
    fun onAvailable(network: K) {
        // Android 12+ names its new choice with onAvailable alone: the previous one gets no onLost.
        if (singleBestNetwork) seen.keys.retainAll { it == network }
        seen[network] = seen[network]?.copy(losingUntil = 0) ?: NetSeen()
    }

    fun onLosing(network: K, until: Long) {
        seen[network]?.let { seen[network] = it.copy(losingUntil = until) }
    }

    fun onLost(network: K) {
        seen.remove(network)
        // Android takes back a lingering network it still needs once another one is gone, with no callback:
        // the mobile network lingered after Wi-Fi came, then carried the traffic again when Wi-Fi went.
        seen.replaceAll { _, it -> it.copy(losingUntil = 0) }
    }

    fun onLink(network: K, dns: List<String>) {
        seen[network]?.let { seen[network] = it.copy(dns = dns) }
    }

    /** Returns `true` when [network]'s recorded validation flag changed. */
    fun onCaps(network: K, rank: Int, validated: Boolean): Boolean {
        val prev = seen[network] ?: return false
        val changed = prev.validated != validated
        if (network == current && !validated) {
            currentSawUnvalidated = true
        }
        seen[network] = prev.copy(rank = rank, validated = validated)
        return changed
    }

    fun reconcile(publishedDns: List<String>, now: Long, settling: Boolean): Decision<K> {
        val previous = current
        val previousValidated = if (currentSawUnvalidated) false else currentValidated
        currentSawUnvalidated = false
        val decision = decide(seen, previous, dnsFor, publishedDns, now, settling, previousValidated)
        val next = decision.current
        if (decision.dnsNow != null) dnsFor = next
        current = next
        currentValidated = next?.let { seen[it]?.validated }
        return decision
    }
}

/**
 * [dnsNow]: the list to publish at once. [coalesceDns]: the network the tunnel is on changed only its DNS,
 * published after [DNS_COALESCE_MS]. [probeMux]: the current network stayed on the same handle and recovered
 * validation (`false -> true`), so open mux sessions should be probed immediately (D-687).
 */
internal data class Decision<K>(
    val current: K?,
    val best: K?,
    val move: Move,
    val dnsNow: List<String>?,
    val coalesceDns: Boolean,
    val probeMux: Boolean = false,
)

/**
 * Which network the tunnel is on after a burst of callbacks (D-676 «Wave 2 plan», 2c, variant А). A better network
 * waits for Android's validation while the current one is alive and validated, with no time limit: Android keeps
 * routing over the validated one meanwhile. It is taken at once when the current one is lost, not validated or
 * lingering. [dnsFor] is the network whose list [published] was published last. [currentValidated] is the prior
 * validation state of [current] before the current burst (D-687).
 */
internal fun <K> decide(
    networks: Map<K, NetSeen>,
    current: K?,
    dnsFor: K?,
    published: List<String>,
    now: Long,
    settling: Boolean,
    currentValidated: Boolean? = null,
): Decision<K> {
    fun NetSeen.lingering() = now < losingUntil
    fun NetSeen.order() = rank + if (lingering()) LOSING_PENALTY else 0

    val bestOrder = networks.values.minOfOrNull { it.order() }
    // A tie keeps the current network: no switch back and forth between equals.
    val best = when {
        bestOrder == null -> null
        current != null && networks[current]?.order() == bestOrder -> current
        else -> networks.entries.first { it.value.order() == bestOrder }.key
    }
    val cur = current?.let { networks[it] }

    val gated = when {
        best == current -> Move.Stay
        current == null -> Move.First
        cur == null || cur.validated != true || cur.lingering() -> Move.Switch
        networks[best]?.validated == true -> Move.Switch
        else -> Move.Wait
    }
    // The first callbacks only introduce the networks already there: the same choice, without resets.
    val move = if (settling && gated.switches) Move.Settle else gated
    val next = if (move == Move.Wait) current else best
    val dns = when {
        next == null -> emptyList()
        else -> networks[next]?.dns
    }
    val nextValidated = next?.let { networks[it]?.validated }
    val probeMux = !move.switches && next != null && next == current &&
        currentValidated == false && nextValidated == true

    // A network that has just become current may still be waiting for its link properties; its first list then goes
    // out at once. A confirmed empty list is published: the previous network's servers are not this one's (D-648).
    return when {
        move.switches || (dns != null && dnsFor != next) -> Decision(next, best, move, dns, false, probeMux)
        else -> Decision(next, best, move, null, dns != null && dns != published, probeMux)
    }
}

/** Первая раздача сетей после подписки приходит за миллисекунды; секунды хватает с запасом. */
private const val SETTLE_MS = 1000L

/** DNS-only changes of the current network within this window reach the core as one (D-676 «Wave 2 plan», 2c). */
internal const val DNS_COALESCE_MS = 1000L

/** No capabilities seen yet: last, as a failed query ranked before. */
private const val UNKNOWN_RANK = 100

private const val LOSING_PENALTY = 10
