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

fun Context.startClashService(): Intent? {
    if (!BackupRuntime.crossProcessReady(this)) return null
    val vpnRequest = VpnService.prepare(this)
    if (vpnRequest != null)
        return vpnRequest

    // The latest ask wins over a stop the starting service has not heard yet.
    try {
        ServiceStore(this).stopRequestedAt = 0
    } catch (_: BackupBusyException) {
        return null
    }

    startForegroundServiceCompat(TunService::class.intent)

    return null
}

fun Context.stopClashService() {
    if (!BackupRuntime.crossProcessReady(this)) return
    // Asked off: no restore brings the tunnel back. With the service not up yet the request reaches nobody, and the
    // mark left by an update made the next start restore it seconds after a stop (F-423).
    try {
        ServiceStore(this).apply {
            tunnelStartedAt = 0
            stopRequestedAt = System.currentTimeMillis()
        }
    } catch (_: BackupBusyException) {
        return
    }

    sendBroadcastSelf(Intent(Intents.ACTION_CLASH_REQUEST_STOP))
}