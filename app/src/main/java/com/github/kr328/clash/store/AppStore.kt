package com.github.kr328.clash.store

import android.content.Context
import com.github.kr328.clash.common.store.Store
import com.github.kr328.clash.common.store.asStoreProvider
import com.github.kr328.clash.backup.UiBackupProvider
import com.github.kr328.clash.service.backup.BackupPreferenceValues
import com.github.kr328.clash.service.backup.BackupRuntime
import java.io.File

class AppStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private val store = Store(prefs.asStoreProvider())

    var updatedAt: Long by store.long(
        key = "updated_at",
        defaultValue = -1,
    )

    /**
     * Порядок подписок, заданный перетаскиванием (этап 13, пакет 5): номера через запятую. Здесь, а
     * не в базе службы: порядок нужен только вкладке «Подписки», и базе не нужна миграция.
     */
    var profileOrder: String
        get() {
            val undo = BackupRuntime.oldUiPreferences(context, UiBackupProvider.APP_UNDO)
            if (KEY_PROFILE_ORDER in undo?.missing.orEmpty()) return ""
            return undo?.strings?.get(KEY_PROFILE_ORDER) ?: prefs.getString(KEY_PROFILE_ORDER, "").orEmpty()
        }
        set(value) = BackupRuntime.writeUi(context) { prefs.edit().putString(KEY_PROFILE_ORDER, value).apply() }

    internal fun saveUndo(file: File) = BackupPreferenceValues.capture(prefs, setOf(KEY_PROFILE_ORDER)).save(file)

    internal fun restoreUndo(undo: BackupPreferenceValues) = undo.commit(prefs)

    internal fun publishBackup(order: List<String>) {
        check(prefs.edit().putString(KEY_PROFILE_ORDER, order.joinToString(",")).commit()) { "Could not write profile order" }
    }

    /**
     * Up to when each subscription's announcements have been seen (stage 15): «number:millis» through commas. Here, as
     * the order: only «Подписки» needs it. A deleted subscription's pair stays harmlessly.
     */
    var announcementsSeen: String by store.string(
        key = "announcements_seen",
        defaultValue = "",
    )

    /** Ducker Bird's record: the one thing the game keeps after it closes. */
    var birdBest: Int by store.int(
        key = "bird_best",
        defaultValue = 0,
    )

    companion object {
        private const val KEY_PROFILE_ORDER = "profile_order"
        private const val FILE_NAME = "app"
    }
}