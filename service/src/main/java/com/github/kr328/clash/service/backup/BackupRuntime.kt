package com.github.kr328.clash.service.backup

import android.app.Application
import android.content.Context
import android.net.Uri
import com.github.kr328.clash.common.compat.currentProcessName
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** The UI provider keeps the app's preference files in the process that normally opens them. */
object BackupRuntime {
    const val DATA_CHANGED = "app.ducker.android.internal.BACKUP_DATA_CHANGED"
    internal const val EXTRA_GENERATION = "backupGeneration"
    internal val serviceAccess = BackupAccess()
    internal val uiAccess = BackupAccess()
    private lateinit var instance: BackupJournal

    internal fun journal(context: Context): BackupJournal = synchronized(this) {
        if (!::instance.isInitialized) instance = BackupJournal(context.noBackupFilesDir.resolve("profile-backup"))
        instance
    }

    internal fun uiProvider(context: Context): Uri =
        Uri.parse("content://${context.packageName}.backup-ui")

    internal fun serviceReady(context: Context): Boolean {
        val restore = journal(context).record
        return serviceAccess.isOpen() && (restore == null || restore.serviceDone)
    }

    fun crossProcessReady(context: Context): Boolean = journal(context).record == null

    // While quiescing the UI, already admitted UI operations may still finish their service calls.
    internal fun acceptsServiceClients(context: Context): Boolean {
        val phase = journal(context).record?.phase
        return phase == null || phase == RestorePhase.Freezing
    }

    internal inline fun <T> serviceClient(context: Context, block: () -> T): T = serviceAccess.use {
        if (!acceptsServiceClients(context)) throw BackupBusyException()
        block()
    }

    internal suspend fun serviceJob(context: Context, block: suspend () -> Unit) {
        if (!serviceReady(context) || !serviceAccess.enter()) return
        try {
            block()
        } finally {
            serviceAccess.leave()
        }
    }

    fun generation(context: Context): String = journal(context).generation

    internal fun alarmGeneration(context: Context): String {
        val journal = journal(context)
        return journal.record?.takeIf { it.phase == RestorePhase.Committed }?.id ?: journal.generation
    }

    fun recoverService(context: Context) {
        // A preflight token belongs to the service instance that validated it.
        context.noBackupFilesDir.resolve("backup-preflight").deleteRecursively()
        val journal = journal(context)
        if (journal.record == null) return
        runBlocking(Dispatchers.IO) {
            // The only other lock holder at cold background startup is UI recovery already in progress.
            while (journal.exclusive { BackupCoordinator.recoverService(context, journal) } == null) delay(20)
        }
    }

    fun recoverUi(context: Context, recover: (File) -> Unit) {
        val journal = journal(context)
        if (journal.record == null) return
        runBlocking(Dispatchers.IO) {
            journal.exclusive {
                val current = journal.record
                if (current != null && !current.uiDone) {
                    if (current.phase == RestorePhase.Prepared) recover(journal.work)
                    journal.finish(RestoreOwner.Ui)
                } else {
                    journal.cleanIfFinished()
                }
            }
        }
    }

    fun finishUiParticipant(context: Context, work: File, undo: (File) -> Unit) {
        if (journal(context).record?.phase == RestorePhase.Prepared) undo(work)
    }

    fun uiWork(context: Context, id: String): File {
        val journal = journal(context)
        check(journal.record?.id == id)
        return journal.work
    }

    fun waitForUiOperations() = runBlocking(Dispatchers.IO) {
        try {
            withTimeout(60_000L) { uiAccess.freeze().await() }
        } finally {
            uiAccess.open()
        }
    }


    fun writeUi(context: Context, write: () -> Unit) {
        if (!uiAccess.enter()) return
        try {
            if (crossProcessReady(context)) write()
        } finally {
            uiAccess.leave()
        }
    }

    fun oldUiPreferences(context: Context, name: String): BackupPreferenceValues? {
        val journal = journal(context)
        val current = journal.record ?: return null
        if (current.phase == RestorePhase.Freezing || current.uiDone && current.phase == RestorePhase.Prepared) return null
        val file = journal.work.resolve(name)
        return try {
            BackupPreferenceValues.read(file)
        } catch (failure: java.io.FileNotFoundException) {
            if (journal.record?.id == current.id) throw failure
            null
        }
    }

    fun <T> readProfileFiles(context: Context, block: () -> T): T = uiAccess.use {
        if (!crossProcessReady(context)) throw BackupBusyException()
        block()
    }

    /**
     * The gate inside the stores (D-661): an app write to profile files is refused while a backup runs. `:background`
     * writes the same files only inside service operations, which [serviceClient] and [serviceJob] gate already.
     */
    internal fun <T> profileWrite(context: Context, block: () -> T): T =
        if ((context.applicationContext as? Application)?.currentProcessName == "${context.packageName}:background") block()
        else readProfileFiles(context, block)

    suspend fun <T> uiFileOperation(context: Context, block: suspend () -> T): T = uiAccess.use {
        if (!crossProcessReady(context)) throw BackupBusyException()
        block()
    }
}
