package com.github.kr328.clash

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.remote.StatusClient
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.backup.BackupBusyException
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.ServiceStart
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.util.stopClashService

/** Shared command behavior; the concrete component supplies the access policy. */
abstract class ControlActivity : Activity() {
    protected abstract val commandsAllowed: Boolean

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    protected fun control() {
        val action = intent.action
        if (action !in setOf(Intents.ACTION_START_CLASH, Intents.ACTION_STOP_CLASH, Intents.ACTION_TOGGLE_CLASH)) {
            return finish()
        }
        // Before querying status, requesting VPN consent, or delivering any command.
        if (!commandsAllowed) {
            toast(R.string.external_control_denied)
            return finish()
        }
        when (action) {
            Intents.ACTION_TOGGLE_CLASH -> if (running()) stopClash() else startClash()
            // Sent even to a running service: one still going down counts as running and would never hear it (F-492).
            Intents.ACTION_START_CLASH -> startClash()
            Intents.ACTION_STOP_CLASH -> stopClash()
        }
        finish()
    }

    /**
     * A running service may still be loading its profile. One asked off is not running, though Android may take seconds
     * to destroy it: a toggle then means on (F-492).
     */
    private fun running(): Boolean = try {
        BackupRuntime.crossProcessReady(this) && StatusClient(this).status().first && ServiceStore(this).tunnelStartedAt != 0L
    } catch (_: BackupBusyException) {
        false
    }

    private fun startClash() {
        when (startClashService()) {
            is ServiceStart.NeedsVpn -> {
                toast(R.string.external_vpn_denied)
                startActivity(HomeActivity::class.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            ServiceStart.Busy -> Log.w("External start refused: backup operation in progress")
            ServiceStart.Rejected -> toast(R.string.vpn_start_refused)
            ServiceStart.Started -> toast(R.string.external_started)
        }
    }

    private fun stopClash() {
        if (stopClashService()) toast(R.string.external_stopped)
        else Log.w("External stop refused: backup operation in progress")
    }

    protected fun toast(id: Int) = Toast.makeText(this, id, Toast.LENGTH_LONG).show()

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
