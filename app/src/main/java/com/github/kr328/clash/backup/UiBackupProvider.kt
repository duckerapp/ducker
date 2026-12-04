package com.github.kr328.clash.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import com.github.kr328.clash.common.Global
import com.github.kr328.clash.service.util.sendBroadcastSelf
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.github.kr328.clash.service.backup.BackupPreferenceValues
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.service.backup.BackupUiSnapshot
import com.github.kr328.clash.service.util.importedDir
import com.github.kr328.clash.store.AppStore
import com.github.kr328.clash.ui.config.ConfigEdits
import com.github.kr328.clash.ui.settings.SettingsStore
import java.io.File

/** Private `:background` to UI calls. Normal app startup can also undo this owner's writes locally. */
class UiBackupProvider : ContentProvider() {
    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val app = requireNotNull(context)
        val work = BackupRuntime.uiWork(app, requireNotNull(arg))
        val settings = SettingsStore(app)
        val store = AppStore(app)

        when (method) {
            "drain" -> {
                watchRestore(app)
                BackupRuntime.waitForUiOperations()
            }

            "capture" -> {
                val ui = settings.backupSnapshot()
                ui.copy(profileOrder = store.profileOrder.split(',').filter { it.isNotBlank() }, edited = ConfigEdits.backupMarks(app))
                    .save(work.resolve("ui-portable"))
            }

            "prepare" -> {
                settings.saveUndo(work.resolve(SETTINGS_UNDO))
                store.saveUndo(work.resolve(APP_UNDO))
                ConfigEdits.saveUndo(app, work.resolve(EDITS_UNDO))
            }

            "publish" -> {
                val ui = BackupUiSnapshot.read(work.resolve("ui-portable"))
                settings.publishBackup(ui)
                store.publishBackup(ui.profileOrder)
                ConfigEdits.publishBackup(app, ui.edited.keys.associateWith {
                    app.importedDir.resolve(it).resolve("config.yaml").lastModified().also { stamp -> check(stamp > 0) }
                })
            }

            "complete" -> BackupRuntime.finishUiParticipant(app, work) { recover(app, it) }
            else -> throw IllegalArgumentException("Unknown UI backup operation")
        }

        return Bundle().apply { putBoolean("ok", true) }
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, order: String?): Cursor? =
        throw UnsupportedOperationException()

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int =
        throw UnsupportedOperationException()

    companion object {
        internal const val SETTINGS_UNDO = "ui-settings-old"
        internal const val APP_UNDO = "ui-app-old"
        private const val EDITS_UNDO = "ui-edits-old"

        private var watching: Job? = null

        fun recoverAtStartup(context: Context) {
            BackupRuntime.recoverUi(context) { recover(context, it) }
            if (!BackupRuntime.crossProcessReady(context)) watchRestore(context)
        }

        @Synchronized
        private fun watchRestore(context: Context) {
            if (watching?.isActive == true) return
            val app = context.applicationContext ?: context
            watching = Global.launch(Dispatchers.IO) {
                while (!BackupRuntime.crossProcessReady(app)) {
                    delay(200)
                    BackupRuntime.recoverUi(app) { recover(app, it) }
                }
                app.sendBroadcastSelf(Intent(BackupRuntime.DATA_CHANGED))
            }
        }

        private fun recover(context: Context, work: File) {
            SettingsStore(context).restoreUndo(BackupPreferenceValues.read(work.resolve(SETTINGS_UNDO)))
            AppStore(context).restoreUndo(BackupPreferenceValues.read(work.resolve(APP_UNDO)))
            ConfigEdits.restoreUndo(context, BackupPreferenceValues.read(work.resolve(EDITS_UNDO)))
        }
    }
}
