package com.github.kr328.clash.service.clash.module

import android.app.Service
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.getSystemService
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.core.Clash
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

class SuspendModule(service: Service) : Module<Unit>(service) {
    override suspend fun run() {
        val power = service.getSystemService<PowerManager>()
        val interactive = power?.isInteractive ?: true

        Clash.suspendCore(!interactive)

        val screenToggle = receiveBroadcast(false, Channel.CONFLATED) {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        // Doze cuts the network off, and its end may come long before the screen turns on. The broadcast comes on entry
        // too, and at each maintenance window; only the way out is probed (D-676 amendment «Wave 2 plan», 2a).
        val idleToggle = receiveBroadcast(false, Channel.CONFLATED) {
            addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED)
        }

        try {
            while (true) select<Unit> {
                idleToggle.onReceive {
                    if (power?.isDeviceIdleMode == false) {
                        Clash.probeMux()

                        Log.i("Doze ended, probing mux sessions")
                    }
                }
                screenToggle.onReceive { intent ->
                    when (intent.action) {
                        Intent.ACTION_SCREEN_ON -> {
                            Clash.suspendCore(false)

                            // Пока экран был выключен, оператор мог забыть канал мультиплекса
                            // в NAT, а оболочка телефона — заморозить службу. Проверяем сейчас,
                            // чтобы к моменту, когда человек откроет приложение, мёртвые сессии
                            // уже были закрыты (D-105).
                            Clash.probeMux()

                            Log.d("Clash resumed")
                        }
                        Intent.ACTION_SCREEN_OFF -> {
                            Clash.suspendCore(true)

                            Log.d("Clash suspended")
                        }
                        else -> {
                            // unreachable

                            Clash.healthCheckAll()
                        }
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                Clash.suspendCore(false)
            }
        }
    }
}