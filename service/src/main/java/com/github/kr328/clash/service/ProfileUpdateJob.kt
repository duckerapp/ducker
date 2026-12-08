package com.github.kr328.clash.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.service.backup.BackupRuntime
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * The scheduled update when Android refuses [ProfileWorker]'s foreground start. From Android 12 an alarm may start one
 * from the background only under an exemption; Ducker has one while it holds the VPN consent or runs battery
 * unrestricted. After another VPN app takes the consent every alarm was refused and the update waited for the next
 * open (F-396, F-844). Android runs this job once a network is up; the update then sets its next alarm.
 */
class ProfileUpdateJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val generation = params.extras.getString(BackupRuntime.EXTRA_GENERATION).orEmpty()
        val uuids = params.extras.getStringArray(EXTRA_UUIDS).orEmpty()

        work = Global.launch {
            createProfileChannels()
            for (value in uuids) {
                val uuid = runCatching { UUID.fromString(value) }.getOrNull() ?: continue
                BackupRuntime.serviceJob(this@ProfileUpdateJob) {
                    // A restored backup replaced the subscriptions and their alarms after this job was set.
                    if (generation == BackupRuntime.alarmGeneration(this@ProfileUpdateJob)) runProfileUpdate(uuid)
                }
            }
            jobFinished(params, false)
        }

        return true
    }

    // Stopped midway: the cancelled update sets its retry alarm, which comes back here if Android refuses again.
    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()

        return false
    }

    companion object {
        private const val ID = 7003
        private const val EXTRA_UUIDS = "uuids"

        /** Adds [uuid] to the one pending job, so a refusal for another subscription does not replace it. */
        fun enqueue(context: Context, uuid: UUID) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            val generation = BackupRuntime.alarmGeneration(context)
            val pending = scheduler.getPendingJob(ID)?.extras
                ?.takeIf { it.getString(BackupRuntime.EXTRA_GENERATION) == generation }
                ?.getStringArray(EXTRA_UUIDS).orEmpty()

            val extras = PersistableBundle().apply {
                putString(BackupRuntime.EXTRA_GENERATION, generation)
                putStringArray(EXTRA_UUIDS, (pending.toList() + uuid.toString()).distinct().toTypedArray())
            }

            scheduler.schedule(
                JobInfo.Builder(ID, ComponentName(context, ProfileUpdateJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setExtras(extras)
                    .build()
            )
        }
    }
}
