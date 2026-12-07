package com.github.kr328.clash.util

import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.github.kr328.clash.common.compat.startForegroundServiceCompat
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.service.TunService
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.service.backup.BackupBusyException
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.sendBroadcastSelf

sealed interface ServiceStart {
    data object Started : ServiceStart
    /** A backup operation holds the service: nothing was asked of it (D-661). */
    data object Busy : ServiceStart
    /** Android refused to start the service from the background; the wrapper logged why. */
    data object Rejected : ServiceStart
    class NeedsVpn(val request: Intent) : ServiceStart
}

fun Context.startClashService(): ServiceStart {
    if (!BackupRuntime.crossProcessReady(this)) return ServiceStart.Busy
    val vpnRequest = VpnService.prepare(this)
    if (vpnRequest != null)
        return ServiceStart.NeedsVpn(vpnRequest)

    // The latest ask wins over a stop the starting service has not heard yet.
    try {
        ServiceStore(this).stopRequestedAt = 0
    } catch (_: BackupBusyException) {
        return ServiceStart.Busy
    }

    return if (startForegroundServiceCompat(TunService::class.intent)) ServiceStart.Started else ServiceStart.Rejected
}

/** False when a backup operation holds the service and the stop was not sent (D-661). */
fun Context.stopClashService(): Boolean {
    if (!BackupRuntime.crossProcessReady(this)) return false
    // Asked off: no restore brings the tunnel back. With the service not up yet the request reaches nobody, and the
    // mark left by an update made the next start restore it seconds after a stop (F-423).
    try {
        ServiceStore(this).apply {
            tunnelStartedAt = 0
            stopRequestedAt = System.currentTimeMillis()
        }
    } catch (_: BackupBusyException) {
        return false
    }

    sendBroadcastSelf(Intent(Intents.ACTION_CLASH_REQUEST_STOP))
    return true
}
