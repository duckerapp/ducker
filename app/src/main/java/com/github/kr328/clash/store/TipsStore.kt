package com.github.kr328.clash.store

import android.content.Context
import androidx.core.content.edit
import com.github.kr328.clash.common.store.Store
import com.github.kr328.clash.common.store.asStoreProvider

class TipsStore(context: Context) {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
    private val store = Store(preferences.asStoreProvider())

    var requestDonate: Boolean by store.boolean(
        key = "request_donate",
        defaultValue = true,
    )

    var primaryVersion: Int by store.int(
        key = "primary_version",
        defaultValue = -1,
    )

    /** Окно «Разрешить работу в фоне?» после первого подключения уже показывали (D-106). */
    var backgroundAsked: Boolean by store.boolean(
        key = "background_asked",
        defaultValue = false,
    )

    internal var backgroundReminder: BackgroundReminder
        get() = BackgroundReminder(
            attempts = preferences.getInt(BACKGROUND_REQUEST_ATTEMPTS, 0),
            snoozedUntil = preferences.getLong(BACKGROUND_SNOOZED_UNTIL, 0),
            firstTrueAt = preferences.getLong(FIRST_TRUE_AT, -1).takeIf { it >= 0 },
        )
        set(value) {
            preferences.edit {
                putInt(BACKGROUND_REQUEST_ATTEMPTS, value.attempts)
                putLong(BACKGROUND_SNOOZED_UNTIL, value.snoozedUntil)
                val firstTrueAt = value.firstTrueAt
                if (firstTrueAt == null) remove(FIRST_TRUE_AT) else putLong(FIRST_TRUE_AT, firstTrueAt)
            }
        }

    /**
     * Подсказку про оболочку телефона на главной уже открывали (D-107). Ключ новый, не
     * `transsion_hint_seen` из D-106: подсказка теперь для многих оболочек и с другим текстом.
     */
    var backgroundHintSeen: Boolean by store.boolean(
        key = "background_hint_seen",
        defaultValue = false,
    )

    /** Панель перед системным окном VPN уже показывали и человек пошёл дальше. */
    var vpnExplained: Boolean by store.boolean(
        key = "vpn_explained",
        defaultValue = false,
    )

    companion object {
        const val CURRENT_PRIMARY_VERSION = 1

        private const val FILE_NAME = "tips"
        private const val BACKGROUND_REQUEST_ATTEMPTS = "background_request_attempts"
        private const val BACKGROUND_SNOOZED_UNTIL = "background_snoozed_until"
        private const val FIRST_TRUE_AT = "first_true_at"
    }
}
