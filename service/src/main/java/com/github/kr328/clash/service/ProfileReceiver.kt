package com.github.kr328.clash.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.common.compat.pendingIntentFlags
import com.github.kr328.clash.common.compat.startForegroundServiceCompat
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.common.util.componentName
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.common.util.uuid
import com.github.kr328.clash.service.TunGuard.Companion.restoreTunnel
import com.github.kr328.clash.service.data.Imported
import com.github.kr328.clash.service.data.ImportedDao
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.service.util.ProviderInfo
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.service.backup.BackupRuntime
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class ProfileReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!BackupRuntime.serviceReady(context)) return

        // Short work runs under goAsync(): returning at once let Android freeze or kill the cached process midway
        // (D-676 amendment «goAsync»).
        val work = mutableListOf<Job>()
        fun run(block: suspend () -> Unit) {
            work += Global.launch { BackupRuntime.serviceJob(context, block) }
        }

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> {
                when (intent.action) {
                    // Обновление убило процесс вместе с туннелем, а человек его не
                    // выключал — поднимаем. Система при «Постоянной VPN» пытается сама,
                    // но промахивается: старый туннель у неё ещё числится живым (F-110).
                    Intent.ACTION_MY_PACKAGE_REPLACED -> context.restoreTunnel(afterCrash = false)
                    // Выключение телефона службу штатно не останавливает, и отметка
                    // подъёма переживает перезагрузку. Не сотрём — ближайшее обновление
                    // поднимет туннель, который человек после перезагрузки не включал.
                    Intent.ACTION_BOOT_COMPLETED ->
                        if (!StatusProvider.serviceRunning) ServiceStore(context).tunnelStartedAt = 0
                }

                // Planning alarms needs no foreground service: it used to hold one for 30 s at every boot.
                run {
                    reset()
                    rescheduleAll(context)
                }

                // Перезагрузка и обновление стирают будильники, смена времени сдвигает пороги.
                run { ExpiryNotice.check(context) }
                run { TrafficNotice.check(context) }
                run { VerboseLog.checkIfOn(context) }
            }
            VerboseLog.ACTION -> {
                run { VerboseLog.checkIfOn(context) }
            }
            // Срок мог прийти новый с обновлением подписки, активной могла стать другая (D-149).
            ExpiryNotice.ACTION, Intents.ACTION_PROFILE_CHANGED -> {
                run { ExpiryNotice.check(context) }
                // Traffic comes only with an update, and an update ends in a change (stage 15).
                if (intent.action == Intents.ACTION_PROFILE_CHANGED) run { TrafficNotice.check(context) }
            }
            Intents.ACTION_PROFILE_REQUEST_UPDATE -> {
                if (intent.getStringExtra(BackupRuntime.EXTRA_GENERATION).orEmpty() != BackupRuntime.alarmGeneration(context)) return
                val redirect = intent.setComponent(ProfileWorker::class.componentName)

                if (!context.startForegroundServiceCompat(redirect)) {
                    // Будильник уже доставлен: не потерять автообновление при отказе Android.
                    // A refusal repeats for every alarm (another VPN app took the consent), so a retry alarm alone
                    // waited for the app to open (F-396, F-844).
                    val uuid = runCatching { intent.uuid }.getOrNull() ?: return
                    ProfileUpdateJob.enqueue(context, uuid)
                }
            }
        }

        if (work.isEmpty()) return
        val pending = goAsync()
        // Global is a supervisor scope: a failed check does not cancel the others, and joinAll() still returns.
        Global.launch {
            try {
                work.joinAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val lock = Mutex()
        private var initialized: Boolean = false
        private val updateFailures = ConcurrentHashMap<UUID, Int>()

        suspend fun rescheduleAll(context: Context): Unit = lock.withLock {
            if (initialized)
                return

            initialized = true

            Log.i("Reschedule all profiles update")

            ImportedDao().queryAllUUIDs()
                .mapNotNull { ImportedDao().queryByUUID(it) }
                .filter { it.type != Profile.Type.File }
                .forEach { scheduleNext(context, it) }
        }

        internal suspend fun replaceUpdateAlarms(context: Context, before: List<Imported>) = lock.withLock {
            before.forEach { cancelNext(context, it) }
            ImportedDao().backupRows().filter { it.type != Profile.Type.File }.forEach { scheduleNext(context, it) }
            initialized = true
        }

        fun cancelNext(context: Context, imported: Imported) {
            updateFailures.remove(imported.uuid)
            val intent = pendingIntentOf(context, imported)

            context.getSystemService<AlarmManager>()?.cancel(intent)
        }

        fun schedule(context: Context, imported: Imported) {
            val intent = pendingIntentOf(context, imported)

            context.getSystemService<AlarmManager>()?.cancel(intent)

            intent.send(context, 0, null)
        }

        fun scheduleNext(context: Context, imported: Imported) {
            updateFailures.remove(imported.uuid)
            scheduleAlarm(context, imported, failures = 0)
        }

        fun scheduleRetry(context: Context, imported: Imported) {
            if (updateIntervalOf(context, imported) < TimeUnit.MINUTES.toMillis(15)) {
                cancelNext(context, imported)
                return
            }

            val failures = updateFailures.compute(imported.uuid) { _, previous ->
                ((previous ?: 0) + 1).coerceAtMost(3)
            } ?: 1
            scheduleAlarm(context, imported, failures)
        }

        private fun scheduleAlarm(context: Context, imported: Imported, failures: Int) {
            val intent = pendingIntentOf(context, imported)

            context.getSystemService<AlarmManager>()?.cancel(intent)

            val current = System.currentTimeMillis()
            val last = context.importedDir
                .resolve(imported.uuid.toString())
                .resolve("config.yaml")
                .lastModified()

            // После ошибки — отдельная пауза от текущего времени: старый файл не должен дать цикл
            // без задержки.
            val next = nextProfileUpdateAt(updateIntervalOf(context, imported), last, current, failures) ?: return

            // Окно в час, как у уведомлений о сроке: неточный set уплывает на ¾ срока (F-180).
            context.getSystemService<AlarmManager>()
                ?.setWindow(AlarmManager.RTC, next, TimeUnit.HOURS.toMillis(1), intent)
        }

        /** The provider's hours are read at every scheduling, so a changed header is picked up (D-311). */
        private fun updateIntervalOf(context: Context, imported: Imported): Long =
            imported.updateInterval(ProviderInfo.read(context.importedDir.resolve(imported.uuid.toString())).updateIntervalHours)

        private suspend fun reset() = lock.withLock {
            initialized = false
        }

        private fun pendingIntentOf(context: Context, imported: Imported): PendingIntent {
            // Foreground queue: on a slow phone the background one holds a manifest receiver's broadcast
            // for over an hour, and «Обновить» answered «Нет ответа» without downloading anything (F-421).
            val intent = Intent(Intents.ACTION_PROFILE_REQUEST_UPDATE)
                .setComponent(ProfileReceiver::class.componentName)
                .setUUID(imported.uuid)
                .putExtra(BackupRuntime.EXTRA_GENERATION, BackupRuntime.alarmGeneration(context))
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)

            // Cancel, not update: an update keeps the flags of the intent the alarm already holds, and the request
            // stayed in the background queue after an app update. Cancelling drops that alarm; every caller sets or
            // sends a new one.
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                pendingIntentFlags(PendingIntent.FLAG_CANCEL_CURRENT)
            )
        }
    }
}
