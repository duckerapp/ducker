package com.github.kr328.clash

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.github.kr328.clash.service.StatusProvider
import com.github.kr328.clash.service.StopNotice
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.util.publishShortcuts
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.ServiceStart
import com.github.kr328.clash.common.log.Log

class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Refresh existing dynamic/pinned shortcuts before their first click after an update.
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            runCatching { context.publishShortcuts() }
        }
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                if (!StatusProvider.shouldStartClashOnBoot) return
                when (context.startClashService()) {
                    ServiceStart.Busy -> Log.w("Start on boot or update refused: backup operation in progress")
                    // Nothing else tells the person the tunnel stayed down: the notice offers «Подключить».
                    ServiceStart.Rejected -> StopNotice.show(context, Failure.KILLED)
                    else -> Unit
                }
            }
        }
    }
}
