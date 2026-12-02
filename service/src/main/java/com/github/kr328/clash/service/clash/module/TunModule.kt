package com.github.kr328.clash.service.clash.module

import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.content.getSystemService
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.util.parseInetSocketAddress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicLong

class TunModule(private val vpn: VpnService, private val stopping: () -> Boolean) : Module<Unit>(vpn) {
    class TunnelUnavailable(message: String, cause: Exception? = null) : IllegalStateException(message, cause)

    data class TunDevice(
        var stack: String,
        val congestion: String,
        val gateway: String,
        val portal: String,
        val dns: String,
    )

    private val connectivity = service.getSystemService<ConnectivityManager>()!!
    private val close = Channel<Unit>(Channel.CONFLATED)

    /** This runtime's mark on the core's tunnel and HTTP proxy: [requestStop] with it stops nothing a later one opened. */
    val owner = owners.incrementAndGet()

    private fun queryUid(
        protocol: Int,
        source: InetSocketAddress,
        target: InetSocketAddress,
    ): Int {
        // Below Android 10 the core reads /proc/net itself and never asks (D-482).
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return -1
        return runCatching { connectivity.getConnectionOwnerUid(protocol, source, target) }
            .getOrElse { -1 }
    }

    override suspend fun run() {
        try {
            return close.receive()
        } finally {
            withContext(NonCancellable) {
                requestStop(owner)
            }
        }
    }

    fun listenHttp(): InetSocketAddress? {
        val r = { 1 + random.nextInt(199) }
        val listenAt = "127.${r()}.${r()}.${r()}:0"
        val address = synchronized(lock) { Clash.startHttp(listenAt) }

        return address?.let(::parseInetSocketAddress)
    }

    /** The platform can retire the old interface while establish is still in progress. */
    fun pauseListenerRecovery(paused: Boolean) {
        synchronized(lock) {
            if (owner == current) Clash.pauseTunListenerRecovery(paused)
        }
    }

    fun stopHttp() {
        synchronized(lock) {
            if (owner == current) Clash.stopHttp()
        }
    }

    fun attach(descriptor: ParcelFileDescriptor, device: TunDevice) {
        // Ядро не собрало туннель — служба останавливается с этой причиной, а не числится
        // включённой без туннеля (D-226). Подробности ядро пишет в журнал строкой «TUN:».
        val started = synchronized(lock) {
            if (stopping()) throw CancellationException()
            current = owner
            Clash.startTun(
                descriptor = descriptor,
                stack = device.stack,
                congestion = device.congestion,
                gateway = device.gateway,
                portal = device.portal,
                dns = device.dns,
                markSocket = vpn::protect,
                querySocketUid = this::queryUid
            )
        }
        check(started) { START_FAILED }
    }

    /**
     * Before the first establish(): the interface is up from it, and until [attach] the core's sockets would go into
     * it unprotected (F-414). Android lets the prepared VPN app protect with no interface yet (F-416). [requestStop]
     * releases it, after a failed establish() as well.
     */
    fun protectEarly() {
        synchronized(lock) {
            current = owner
            Clash.protectTun(markSocket = vpn::protect, querySocketUid = this::queryUid)
        }
    }

    suspend fun close() {
        close.send(Unit)
    }

    companion object {
        /** Причина остановки службы; по ней главная объясняет, почему VPN не включился. */
        const val START_FAILED = "Tunnel start failed"

        private val random = SecureRandom()

        private val owners = AtomicLong()
        private val lock = Any()

        /** The runtime whose tunnel the core holds; [lock] guards it with the core's start and stop calls. */
        private var current = 0L

        /**
         * Stops the core's tunnel and HTTP proxy if [owner]'s are still the ones up: a stop that comes late — an old
         * runtime's cleanup past its wait, the destroyed service's — leaves the next runtime's alone (D-643 1.1).
         */
        fun requestStop(owner: Long) {
            synchronized(lock) {
                if (owner != current) return

                Clash.stopHttp()
                Clash.stopTun()
            }
        }
    }
}
