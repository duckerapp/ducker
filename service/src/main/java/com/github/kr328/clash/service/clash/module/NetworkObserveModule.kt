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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

/** Its events are the best network after each change, null with none: Android 8–9 is handed it (TunService). */
class NetworkObserveModule(service: Service) : Module<Network?>(service) {
    private val connectivity = service.getSystemService<ConnectivityManager>()!!
    private val store = ServiceStore(service)
    private val networks: Channel<Network?> = Channel(Channel.UNLIMITED)
    private val request = NetworkRequest.Builder().apply {
        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        // Android 9+: older systems reject the unknown capability with an exception.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            addCapability(NetworkCapabilities.NET_CAPABILITY_FOREGROUND)
        }
        addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
    }.build()

    private data class NetworkInfo(
        @Volatile var losingMs: Long = 0,
        @Volatile var dnsList: List<InetAddress>? = null,
        @Volatile var validated: Boolean? = null,
    ) {
        fun isAvailable(): Boolean = losingMs < System.currentTimeMillis()
    }

    private val networkInfos = ConcurrentHashMap<Network, NetworkInfo>()

    private val reconcileLock = Any()
    private var curDnsList = emptyList<String>()

    /**
     * Какая сеть сейчас основная. По ней и определяется настоящая смена сети: колбэки
     * вроде `onLinkPropertiesChanged` прилетают и без неё — например при обновлении
     * списка DNS или адреса IPv6, — а закрывать соединения на каждый чих нельзя.
     */
    @Volatile
    private var bestNetwork: Network? = null

    /** Когда подписались на сети, `elapsedRealtime`: от него отсчитываем первую раздачу. */
    @Volatile
    private var registeredAt = 0L

    /**
     * The best network whose tunnel restart waits for Android to validate it (Q-160). Compared with `equals`:
     * each callback brings its own `Network` instance.
     */
    private var pendingRestart: Network? = null
    private val pendingLock = Any()
    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            Log.i("NetworkObserve onAvailable network=$network")
            networkInfos[network] = NetworkInfo()

            notifyNetworkChange()
        }

        override fun onLosing(network: Network, maxMsToLive: Int) {
            Log.i("NetworkObserve onLosing network=$network")
            networkInfos[network]?.losingMs = System.currentTimeMillis() + maxMsToLive
            notifyDnsChange()
            notifyNetworkChange()

            networks.trySend(bestNetwork)
        }

        override fun onLost(network: Network) {
            Log.i("NetworkObserve onLost network=$network")
            networkInfos.remove(network)
            notifyDnsChange()
            notifyNetworkChange()

            networks.trySend(bestNetwork)
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            // Целиком LinkProperties — около килобайта на строку, и меняется часто: самописец
            // забивался, а с ним адреса телефона (аудит, perf 2.5). Хватает интерфейса и DNS.
            Log.i(
                "NetworkObserve onLinkPropertiesChanged network=$network ${linkProperties.interfaceName} " +
                    "dns=${linkProperties.dnsServers} private DNS: ${privateDnsOf(service, linkProperties)}"
            )
            networkInfos[network]?.dnsList = linkProperties.dnsServers
            notifyDnsChange()
            notifyNetworkChange()

            networks.trySend(bestNetwork)
        }

        // Android's own check of the network, which fails too when the Private DNS server does not answer (D-528).
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val info = networkInfos[network] ?: return
            val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (info.validated == validated) return
            info.validated = validated
            Log.i("NetworkObserve network $network validated: ${if (validated) "yes" else "no"}")
            if (validated && takePendingRestart(network)) Clash.restartWireGuard()
        }

        override fun onUnavailable() {
            Log.i("NetworkObserve onUnavailable")
        }
    }

    private fun register(): Boolean {
        Log.i("NetworkObserve start register")
        return try {
            registeredAt = SystemClock.elapsedRealtime()
            connectivity.registerNetworkCallback(request, callback)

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

    private fun networkToInt(entry: Map.Entry<Network, NetworkInfo>): Int {
        val capabilities = connectivity.getNetworkCapabilities(entry.key)
        // calculate priority based on transport type, available state
        // lower value means higher priority
        // wifi > ethernet > usb tethering > bluetooth tethering > cellular > satellite > other
        return when {
            capabilities == null -> 100
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> 90
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> 0
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> 1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_USB) -> 2
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> 3
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> 4
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_SATELLITE) -> 5
            // TRANSPORT_LOWPAN / TRANSPORT_THREAD / TRANSPORT_WIFI_AWARE are not for general internet access, which will not set as default route.
            else -> 20
        } + (if (entry.value.isAvailable()) 0 else 10)
    }

    /**
     * Соединения, открытые через пропавший интерфейс, сами об этом не узнают и висят до
     * своего таймаута — десятки секунд, в которые приложения кажутся зависшими. Закрываем
     * их сразу, и приложения переподключаются по новой сети (D-59).
     */
    private fun notifyNetworkChange() {
        val best = networkInfos.asSequence().minByOrNull { networkToInt(it) }?.key

        if (best == bestNetwork) return

        val previous = bestNetwork

        bestNetwork = best
        synchronized(pendingLock) { pendingRestart = null }

        // Сразу после подписки Android по очереди присылает все уже подключённые сети —
        // «лучшая» за миллисекунды меняется с мобильной на Wi-Fi. Это знакомство, а не смена
        // сети: сброс мультиплекса (D-105) рвал бы проверки узлов, начатые в ту же секунду (D-109).
        if (SystemClock.elapsedRealtime() - registeredAt < SETTLE_MS) return

        // Another network carries the tunnel from now on, also when it comes after none at all:
        // delay checks made before this moment say nothing about it (D-299).
        if (best != null) store.networkChangedAt = System.currentTimeMillis()

        // При первом появлении сети закрывать нечего: соединений ещё нет. Но это смена сети, и шапка
        // выгрузки её считает (F-517).
        if (previous == null) {
            Log.i("NetworkObserve best network null -> $best")
            // WireGuard waited for this network, see below (F-818).
            Clash.restartWireGuard()
            return
        }

        Log.i("NetworkObserve best network $previous -> $best, closing connections")

        // Сессии мультиплекса — отдельно: это не соединения туннеля, и без сброса новые
        // потоки уходили бы в канал через прежнюю сеть (D-105).
        Clash.resetMux()
        // WireGuard keeps its peer socket on the old network. With no network a restart would only
        // retry its connect and log each failure, so it waits for the next network (F-818).
        if (best != null) restartTunnelsOn(best)
        Clash.closeAllConnections()
    }

    /**
     * Protected sockets follow Android's default network, which moves to a new network only once it is validated.
     * Restarted earlier, a WireGuard or OpenVPN session reconnected on the old network and stayed there (Q-160,
     * F-827). Until validation the old session keeps working on the old network; a network that is not validated
     * in [RESTART_FALLBACK_MS] gets the restart anyway.
     */
    private fun restartTunnelsOn(network: Network) {
        if (networkInfos[network]?.validated == true) {
            Clash.restartWireGuard()
            return
        }
        synchronized(pendingLock) { pendingRestart = network }
        handler.postDelayed({
            if (takePendingRestart(network)) {
                Log.i("NetworkObserve network $network not validated in time, restarting tunnels")
                Clash.restartWireGuard()
            }
        }, RESTART_FALLBACK_MS)
    }

    private fun takePendingRestart(network: Network): Boolean = synchronized(pendingLock) {
        (pendingRestart == network).also { if (it) pendingRestart = null }
    }

    fun applyUnderlyingNetwork(vpn: VpnService) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            synchronized(reconcileLock) {
                vpn.setUnderlyingNetworks(bestNetwork?.let { arrayOf(it) })
            }
        }
    }

    fun reapplyDns() = synchronized(reconcileLock) {
        Clash.notifyDnsChanged(curDnsList)
    }

    private fun notifyDnsChange() = synchronized(reconcileLock) {
        val selected = networkInfos.asSequence().minByOrNull { networkToInt(it) }
        // A newly available network may still be waiting for its link properties. A confirmed empty list is
        // published: the previous network's servers are not this one's (D-648).
        val servers = if (selected == null) emptyList() else selected.value.dnsList ?: return@synchronized
        val dnsList = servers.map { it.asSocketAddressText(53) }
        val prevDnsList = curDnsList
        if (prevDnsList != dnsList) {
            Log.i("notifyDnsChange $prevDnsList -> $dnsList")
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

    override suspend fun run() {
        val switches = receiveBroadcast(false) {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }

        register()

        try {
            while (true) {
                val quit = select {
                    networks.onReceive {
                        enqueueEvent(it)

                        false
                    }
                    switches.onReceive {
                        logSwitch(it)

                        false
                    }
                }
                if (quit) {
                    return
                }
            }
        } finally {
            withContext(NonCancellable) {
                unregister()
                handler.removeCallbacksAndMessages(null)

                Log.i("NetworkObserve dns = []")
                synchronized(reconcileLock) {
                    curDnsList = emptyList()
                    Clash.notifyDnsChanged(curDnsList)
                }
            }
        }
    }
}

/** Первая раздача сетей после подписки приходит за миллисекунды; секунды хватает с запасом. */
private const val SETTLE_MS = 1000L

/** Android usually validates a usable network within a second (0.66 s on the emulator, F-827). */
private const val RESTART_FALLBACK_MS = 5000L
