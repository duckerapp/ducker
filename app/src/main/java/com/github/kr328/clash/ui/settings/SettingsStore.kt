package com.github.kr328.clash.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import android.content.SharedPreferences
import com.github.kr328.clash.backup.UiBackupProvider
import com.github.kr328.clash.service.backup.BackupAppearance
import com.github.kr328.clash.service.backup.BackupPreferenceValues
import com.github.kr328.clash.service.backup.BackupRuntime
import com.github.kr328.clash.service.backup.BackupUiSnapshot
import java.io.File

/**
 * Настройки внешнего вида приложения.
 *
 * Своё хранилище, а не `UiStore` из модуля `design`: тот модуль мы заменяем целиком (D-2),
 * и тянуть за собой его настройки — значит потом переносить их ещё раз.
 * Настройки сети и VPN остаются в `ServiceStore`: они нужны службе, а не интерфейсу.
 */
class SettingsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    // A TV keeps a theme of its own. These settings go into Android's cloud backup, and a TV signed in to the same
    // Google account can get a phone's light theme back on install instead of its own dark default (D-254).
    private val themeKey by lazy {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) KEY_THEME_TV else KEY_THEME
    }

    /** `system`, `light` или `dark`. */
    var theme: String
        get() = string(themeKey, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = write { putString(themeKey, value) }

    /** Настоящий чёрный фон вместо тёмно-серого — заметная экономия на OLED (D-21). */
    var oled: Boolean
        get() = boolean(KEY_OLED, false)
        set(value) = write { putBoolean(KEY_OLED, value) }

    /** Air's palette (D-634): [PALETTE_NEUTRAL] or one of the tinted ones. */
    var palette: String
        // Sand became Mocha, then Chocolate (the owner, 30.11): a stored "sand" or "mocha" keeps its place. Any other
        // name this version lacks (a newer build's, restored from a backup) is Neutral, which the screen can show.
        get() = string(KEY_PALETTE, PALETTE_NEUTRAL)
            .let { if (it == "sand" || it == "mocha") PALETTE_CHOCOLATE else it }
            ?.takeIf { it in PALETTES } ?: PALETTE_NEUTRAL
        set(value) = write { putString(KEY_PALETTE, value) }

    /** Home's power button in the palette's hue (D-634); the petal behind it takes the hue always. */
    var paletteButton: Boolean
        get() = boolean(KEY_PALETTE_BUTTON, true)
        set(value) = write { putBoolean(KEY_PALETTE_BUTTON, value) }

    /** Air's traffic bar drawn as a wave instead of a flat line (D-634). */
    var trafficWave: Boolean
        get() = boolean(KEY_TRAFFIC_WAVE, false)
        set(value) = write { putBoolean(KEY_TRAFFIC_WAVE, value) }

    /** DUCKER in Home's header; off leaves the header empty where no provider brand stands (D-634). */
    var wordmark: Boolean
        get() = boolean(KEY_WORDMARK, true)
        set(value) = write { putBoolean(KEY_WORDMARK, value) }

    /** New key: absent on both fresh and existing installations, so access starts disabled. */
    var allowExternalControl: Boolean
        get() = boolean(KEY_EXTERNAL_CONTROL, false)
        set(value) = write { putBoolean(KEY_EXTERNAL_CONTROL, value) }

    /** Получать выпуски на несколько дней раньше остальных. */
    var betaUpdates: Boolean
        get() = boolean(KEY_BETA, false)
        set(value) = write { putBoolean(KEY_BETA, value) }

    /**
     * Fingerprint, face or the screen lock before the subscription link, the QR code and the config, and no screenshots
     * of them (stage 15). Off by default until the owner answers Q-108.
     */
    var lockSensitive: Boolean
        get() = boolean(KEY_LOCK_SENSITIVE, false)
        set(value) = write { putBoolean(KEY_LOCK_SENSITIVE, value) }

    /** Не показывать приложение в списке недавних. */
    var hideFromRecents: Boolean
        get() = boolean(KEY_HIDE_RECENTS, false)
        set(value) = write { putBoolean(KEY_HIDE_RECENTS, value) }

    /**
     * Узлы, которые человек поднял наверх звёздочкой.
     *
     * Список общий, а не по профилю: имена узлов приходят от провайдера и у одного
     * человека обычно одна подписка. Набор из `SharedPreferences` возвращается тем же
     * объектом, что лежит внутри, поэтому наружу отдаём копию — иначе правка на месте
     * не сохранится.
     */
    var favorites: Set<String>
        get() = strings(KEY_FAVORITES, null)?.toSet() ?: emptySet()
        set(value) = write { putStringSet(KEY_FAVORITES, value.toSet()) }

    /** Subscriptions marked as favourites, by number: on “Подписки” they come first after the active one. */
    var favoriteProfiles: Set<String>
        get() = strings(KEY_FAVORITE_PROFILES, null)?.toSet() ?: emptySet()
        set(value) = write { putStringSet(KEY_FAVORITE_PROFILES, value.toSet()) }

    /** The look: Air, or liquid glass on phones with Android 13+ ([STYLE_AIR], [STYLE_GLASS]). */
    var style: String
        get() = string(KEY_STYLE, STYLE_AIR) ?: STYLE_AIR
        set(value) = write { putString(KEY_STYLE, value) }

    /**
     * The glass style: the picture behind Home's glass, one of [BACKDROPS]. The gradients and the own picture are not
     * offered for now (the owner, 23.11), so a choice made among them earlier reads as the first picture.
     */
    var glassBackdrop: String
        get() = string(KEY_GLASS_BACKDROP, null)?.takeIf { it in BACKDROPS } ?: BACKDROPS.first()
        set(value) = write { putString(KEY_GLASS_BACKDROP, value) }

    /** Experiment: the own picture is dark on average, so the app takes the dark palette over it. */
    var glassImageDark: Boolean
        get() = boolean(KEY_GLASS_IMAGE_DARK, false)
        set(value) = write { putBoolean(KEY_GLASS_IMAGE_DARK, value) }

    /** The own picture's top, under the status bar and the headers, is dark; null — not measured yet. */
    var glassImageTopDark: Boolean?
        get() = if (prefs.contains(KEY_GLASS_IMAGE_TOP_DARK)) boolean(KEY_GLASS_IMAGE_TOP_DARK, false) else null
        set(value) = write {
            if (value == null) remove(KEY_GLASS_IMAGE_TOP_DARK) else putBoolean(KEY_GLASS_IMAGE_TOP_DARK, value)
        }

    /**
     * Appearance's «Размытие»: how much blurrier than tuned the panes are, 0, 10, 20 or 30 points of 100. The glass's
     * own sliders are gone (the owner, 23.11): its look is the owner's tuning.
     */
    var glassBlurBoost: Int
        get() = int(KEY_GLASS_BLUR_BOOST, 0).coerceIn(0, GLASS_BLUR_BOOST_MAX)
        set(value) = write { putInt(KEY_GLASS_BLUR_BOOST, value) }

    /** Размер шрифта в редакторе конфига, sp (D-124): кому-то мелко, кому-то нужно больше строк. */
    var configTextSize: Float
        get() = float(KEY_CONFIG_TEXT, CONFIG_TEXT_DEFAULT)
        set(value) = write { putFloat(KEY_CONFIG_TEXT, value) }

    private fun write(edit: SharedPreferences.Editor.() -> Unit) =
        BackupRuntime.writeUi(context) { prefs.edit().apply(edit).apply() }

    private fun undoView() = BackupRuntime.oldUiPreferences(context, UiBackupProvider.SETTINGS_UNDO)

    private fun string(key: String, default: String?): String? =
        undoView().let { if (key in it?.missing.orEmpty()) default else it?.strings?.get(key) ?: prefs.getString(key, default) }

    private fun boolean(key: String, default: Boolean): Boolean =
        undoView().let { if (key in it?.missing.orEmpty()) default else it?.booleans?.get(key) ?: prefs.getBoolean(key, default) }

    private fun strings(key: String, default: Set<String>?): Set<String>? =
        undoView().let { if (key in it?.missing.orEmpty()) default else it?.sets?.get(key) ?: prefs.getStringSet(key, default) }

    private fun int(key: String, default: Int): Int =
        undoView().let { if (key in it?.missing.orEmpty()) default else it?.ints?.get(key) ?: prefs.getInt(key, default) }

    private fun float(key: String, default: Float): Float =
        undoView().let { if (key in it?.missing.orEmpty()) default else it?.floats?.get(key) ?: prefs.getFloat(key, default) }

    internal fun backupSnapshot() = BackupUiSnapshot(
        appearance = BackupAppearance(theme, oled, palette, paletteButton, trafficWave, wordmark, style,
            glassBackdrop, glassBlurBoost, configTextSize),
        favoriteProfiles = favoriteProfiles.sorted(), favoriteNodes = favorites.sorted(),
    )

    internal fun saveUndo(file: File) {
        val keys = setOf(themeKey, KEY_OLED, KEY_PALETTE, KEY_PALETTE_BUTTON, KEY_TRAFFIC_WAVE, KEY_WORDMARK,
            KEY_STYLE, KEY_GLASS_BACKDROP, KEY_GLASS_BLUR_BOOST, KEY_CONFIG_TEXT, KEY_FAVORITES, KEY_FAVORITE_PROFILES)
        BackupPreferenceValues.capture(prefs, keys).save(file)
    }

    internal fun restoreUndo(undo: BackupPreferenceValues) = undo.commit(prefs)

    internal fun publishBackup(ui: BackupUiSnapshot) {
        val look = ui.appearance
        check(prefs.edit().putString(themeKey, look.theme).putBoolean(KEY_OLED, look.oled)
            .putString(KEY_PALETTE, look.palette).putBoolean(KEY_PALETTE_BUTTON, look.paletteButton)
            .putBoolean(KEY_TRAFFIC_WAVE, look.trafficWave).putBoolean(KEY_WORDMARK, look.wordmark)
            .putString(KEY_STYLE, look.style).putString(KEY_GLASS_BACKDROP, look.glassBackdrop)
            .putInt(KEY_GLASS_BLUR_BOOST, look.glassBlurBoost).putFloat(KEY_CONFIG_TEXT, look.configTextSize)
            .putStringSet(KEY_FAVORITES, ui.favoriteNodes.toSet()).putStringSet(KEY_FAVORITE_PROFILES, ui.favoriteProfiles.toSet())
            .commit()) { "Could not write appearance settings" }
    }

    companion object {
        private const val FILE_NAME = "ducker"
        private const val KEY_CONFIG_TEXT = "config_text_size"

        const val CONFIG_TEXT_DEFAULT = 13f

        private const val KEY_THEME = "theme"
        private const val KEY_THEME_TV = "theme_tv"
        private const val KEY_OLED = "oled"
        private const val KEY_PALETTE = "palette"
        private const val KEY_PALETTE_BUTTON = "palette_button"
        private const val KEY_TRAFFIC_WAVE = "traffic_wave"
        private const val KEY_WORDMARK = "wordmark"
        private const val KEY_HIDE_RECENTS = "hide_from_recents"
        private const val KEY_LOCK_SENSITIVE = "lock_sensitive"
        private const val KEY_EXTERNAL_CONTROL = "allow_external_control"
        private const val KEY_FAVORITES = "favorite_nodes"
        private const val KEY_FAVORITE_PROFILES = "favorite_profiles"
        private const val KEY_BETA = "beta_updates"
        private const val KEY_STYLE = "style"
        private const val KEY_GLASS_BACKDROP = "glass_backdrop"
        private const val KEY_GLASS_BLUR_BOOST = "glass_blur_boost"
        private const val KEY_GLASS_IMAGE_DARK = "glass_image_dark"
        private const val KEY_GLASS_IMAGE_TOP_DARK = "glass_image_top_dark"

        /** The glass's look beyond the panes' own (the header's buttons, the pills): frosted over the pictures (F-388). */
        const val GLASS_BLUR = 35
        const val GLASS_TINT = 65
        const val GLASS_BLUR_BOOST_MAX = 30

        /** The own picture, a copy fitted to the screen: the picked file may go from the gallery later. */
        const val GLASS_IMAGE_FILE = "glass_backdrop.jpg"

        const val STYLE_AIR = "air"
        const val STYLE_GLASS = "glass"

        const val BACKDROP_NONE = "none"
        const val BACKDROP_SUNSET = "sunset"
        const val BACKDROP_GREY = "grey"
        const val BACKDROP_BLACK_GRADIENT = "black_gradient"
        const val BACKDROP_GREEN = "green"
        const val BACKDROP_PINK = "pink"
        const val BACKDROP_BLACK = "black"
        const val BACKDROP_BLACK_WHITE = "black_white"
        const val BACKDROP_IMAGE = "image"
        const val BACKDROP_FERN = "fern"
        const val BACKDROP_LIQUID = "liquid"

        /** The built-in pictures, the only backdrops offered. */
        val BACKDROPS = listOf(BACKDROP_LIQUID, BACKDROP_FERN)

        const val PALETTE_NEUTRAL = "neutral"
        const val PALETTE_CHOCOLATE = "chocolate"
        const val PALETTE_SAGE = "sage"
        const val PALETTE_MIST = "mist"
        const val PALETTE_LAVENDER = "lavender"
        val PALETTES = listOf(PALETTE_NEUTRAL, PALETTE_CHOCOLATE, PALETTE_SAGE, PALETTE_MIST, PALETTE_LAVENDER)

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
