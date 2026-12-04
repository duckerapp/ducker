package com.github.kr328.clash.service

import android.app.PendingIntent
import android.content.Context
import com.github.kr328.clash.service.backup.BackupRuntime
import android.content.Intent
import android.net.Uri
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.github.kr328.clash.common.compat.getColorCompat
import com.github.kr328.clash.common.compat.pendingIntentFlags
import com.github.kr328.clash.common.compat.startForegroundCompat
import com.github.kr328.clash.common.constants.Components
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.id.UndefinedIds
import com.github.kr328.clash.common.util.componentName
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.common.util.uuid
import com.github.kr328.clash.service.data.Imported
import com.github.kr328.clash.service.data.ImportedDao
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.util.Failure
import com.github.kr328.clash.service.util.outOfSpace
import com.github.kr328.clash.service.util.sendProfileUpdateCompleted
import com.github.kr328.clash.service.util.sendProfileUpdateFailed
import kotlinx.coroutines.*
import java.util.*
import java.util.concurrent.TimeUnit

class ProfileWorker : BaseService("ProfileWorker") {
    private val service: ProfileWorker
        get() = this

    // The main thread adds, a coroutine takes off: every access under the lock (D-293).
    private val jobs = mutableListOf<Job>()

    override fun onCreate() {
        super.onCreate()

        createChannels()

        foreground()

        launch {
            delay(TimeUnit.SECONDS.toMillis(10))

            while (true) {
                val job = synchronized(jobs) { jobs.removeFirstOrNull() } ?: break

                job.join()
            }

            stopSelf()
        }
    }

    override fun onDestroy() {
        stopForeground(true)

        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        when (intent?.action) {
            Intents.ACTION_PROFILE_REQUEST_UPDATE -> {
                intent.uuid?.also {
                    val retry = intent.getBooleanExtra(EXTRA_RETRY, false)
                    val job = launch {
                        BackupRuntime.serviceJob(service) {
                            if (intent.getStringExtra(BackupRuntime.EXTRA_GENERATION).orEmpty() == BackupRuntime.alarmGeneration(service)) {
                                run(it, retry)
                            }
                        }
                    }

                    synchronized(jobs) { jobs.add(job) }
                }
            }
            Intents.ACTION_PROFILE_SCHEDULE_UPDATES -> {
                val job = launch {
                    BackupRuntime.serviceJob(service) { ProfileReceiver.rescheduleAll(service) }

                    delay(TimeUnit.SECONDS.toMillis(30))
                }

                synchronized(jobs) { jobs.add(job) }
            }
        }

        return START_NOT_STICKY
    }

    /** @param retry pressed «Обновить» on a failure's card: the card itself says the update is under way. */
    private suspend fun run(uuid: UUID, retry: Boolean = false) {
        val imported = ImportedDao().queryByUUID(uuid) ?: return
        var updated = false

        try {
            if (retry) {
                updating(imported.uuid, shownName(imported))
                ProfileProcessor.update(this, imported.uuid, null)
            } else processing(shownName(imported)) {
                ProfileProcessor.update(this, imported.uuid, null)
            }
            updated = true

            completed(imported.uuid, shownName(imported))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed(imported.uuid, shownName(imported), e.message ?: "Unknown")
        } finally {
            withContext(NonCancellable) {
                // Подписка могла быть удалена или её интервал изменён, пока шла загрузка.
                val current = ImportedDao().queryByUUID(uuid)
                if (current != null) {
                    if (updated) ProfileReceiver.scheduleNext(this@ProfileWorker, current)
                    else ProfileReceiver.scheduleRetry(this@ProfileWorker, current)
                } else {
                    ProfileReceiver.cancelNext(this@ProfileWorker, imported)
                }
            }
        }
    }

    private fun createChannels() {
        NotificationManagerCompat.from(this).createNotificationChannelsCompat(
            listOf(
                NotificationChannelCompat.Builder(
                    SERVICE_CHANNEL,
                    NotificationManagerCompat.IMPORTANCE_LOW
                ).setName(getString(R.string.profile_service_status)).build(),
                NotificationChannelCompat.Builder(
                    STATUS_CHANNEL,
                    NotificationManagerCompat.IMPORTANCE_LOW
                ).setName(getString(R.string.profile_process_status)).build(),
                NotificationChannelCompat.Builder(
                    RESULT_CHANNEL,
                    NotificationManagerCompat.IMPORTANCE_DEFAULT
                ).setName(getString(R.string.profile_process_result)).build()
            )
        )
    }

    private fun foreground() {
        val notification = NotificationCompat.Builder(this, SERVICE_CHANNEL)
            .setContentTitle(getString(R.string.profile_updater))
            .setContentText(getString(R.string.running))
            .setColor(getColorCompat(R.color.color_clash))
            .setSmallIcon(R.drawable.ic_logo_service)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        startForegroundCompat(R.id.nf_profile_worker, notification)
    }

    private suspend inline fun processing(name: String, block: () -> Unit) {
        val id = UndefinedIds.next()

        val notification = NotificationCompat.Builder(this, STATUS_CHANNEL)
            .setContentTitle(getString(R.string.profile_updating))
            .setContentText(name)
            .setColor(getColorCompat(R.color.color_clash))
            .setSmallIcon(R.drawable.ic_logo_service)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(STATUS_CHANNEL)
            .build()

        NotificationManagerCompat.from(applicationContext)
            .notify(id, notification)
        try {
            block()
        } finally {
            withContext(NonCancellable) {
                NotificationManagerCompat.from(applicationContext)
                    .cancel(id)
            }
        }
    }

    private fun resultBuilder(uuid: UUID): NotificationCompat.Builder {
        val intent = PendingIntent.getActivity(
            this,
            uuid.hashCode(),
            Intent().setComponent(Components.PROPERTIES_ACTIVITY).setUUID(uuid),
            pendingIntentFlags(PendingIntent.FLAG_UPDATE_CURRENT)
        )

        return NotificationCompat.Builder(this, RESULT_CHANNEL)
            .setColor(getColorCompat(R.color.color_clash))
            .setSmallIcon(R.drawable.ic_logo_service)
            .setOnlyAlertOnce(true)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .setGroup(RESULT_CHANNEL)
    }

    // Итог — одна карточка на подписку: метка уведомления — её номер, и каждое следующее
    // обновление заменяет прежнюю карточку, а не добавляет новую.
    private fun completed(uuid: UUID, name: String) {
        val notification = resultBuilder(uuid)
            .setContentTitle(getString(R.string.update_successfully))
            .setContentText(name)
            .build()

        NotificationManagerCompat.from(this)
            .notify(uuid.toString(), RESULT_ID, notification)

        sendProfileUpdateCompleted(uuid)
    }

    private fun updating(uuid: UUID, name: String) {
        val notification = resultBuilder(uuid)
            .setContentTitle(getString(R.string.profile_updating))
            .setContentText(name)
            .setProgress(0, 0, true)
            .build()

        NotificationManagerCompat.from(this)
            .notify(uuid.toString(), RESULT_ID, notification)
    }

    private fun failed(uuid: UUID, name: String, reason: String) {
        // В шторке — объяснение словами (D-227); экрану уходит сырой текст, он переведёт сам.
        val content = getString(
            R.string.format_update_failure, name, Failure.of(reason, Failure.Kind.BadConfig, outOfSpace).text(this),
        )

        // «Обновить» updates from the shade without opening the app. Its own request code: with the alarm's 0 it
        // would be the alarm's PendingIntent, as extras do not tell two apart. Foreground queue and a new record,
        // as for the alarm (D-434, D-435).
        val retry = PendingIntent.getBroadcast(
            this,
            RETRY_REQUEST,
            Intent(Intents.ACTION_PROFILE_REQUEST_UPDATE)
                .setComponent(ProfileReceiver::class.componentName)
                .setUUID(uuid)
                .putExtra(EXTRA_RETRY, true)
                .putExtra(BackupRuntime.EXTRA_GENERATION, BackupRuntime.alarmGeneration(this))
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            pendingIntentFlags(PendingIntent.FLAG_CANCEL_CURRENT),
        )

        val notification = resultBuilder(uuid)
            .setContentTitle(getString(R.string.update_failure))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .addAction(0, getString(R.string.update_retry), retry)
            .build()

        NotificationManagerCompat.from(this)
            .notify(uuid.toString(), RESULT_ID, notification)

        sendProfileUpdateFailed(uuid, reason)
    }

    companion object {
        private const val SERVICE_CHANNEL = "profile_service_channel"
        private const val STATUS_CHANNEL = "profile_status_channel"
        private const val RESULT_CHANNEL = "profile_result_channel"
        private const val RESULT_ID = 1
        private const val RETRY_REQUEST = 1
        private const val EXTRA_RETRY = "retry"
    }

    override fun onBind(intent: Intent?): IBinder {
        return Binder()
    }
}

// Как на карточке подписки (D-117): своё имя, иначе название провайдера, иначе домен.
internal fun Context.shownName(imported: Imported): String {
    val own = imported.name.isNotEmpty() &&
        imported.name != Uri.parse(imported.source).host.orEmpty()
    if (own) return imported.name

    return ProviderInfo.read(importedDir.resolve(imported.uuid.toString()))
        .profileTitle.ifEmpty { imported.name }
}
