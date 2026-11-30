package com.github.kr328.clash.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.isUnspecified
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.github.kr328.clash.ui.settings.SettingsStore
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Immutable
internal data class AirPalette(
    val scheme: ColorScheme,
    val graphite: Color,
    val selectedSurface: Color,
    val sheetNestedSurface: Color,
    val proxySelectedSurface: Color,
    val proxySelectionBadge: Color,
    val onProxySelectionBadge: Color,
    val dockSurface: Color,
    val dockActiveSurface: Color,
    val dockActiveInk: Color,
    val dockInactive: Color,
    val powerIdle: Color,
    val powerOn: List<Color>,
    val onPowerOn: Color,
    val positive: Color,
    val oled: Boolean = false,
    /** The chosen palette's hue on every gray; null — Neutral. */
    val tint: AirTint? = null,
)

/**
 * A palette of Appearance (D-634): every Air gray keeps its lightness and takes [hue] (OKLCH degrees) at [chroma] in
 * the middle tones, fading towards black and white, so pure black and white stay as they are. A color with a hue of
 * its own — the running green, the warnings, the failure red — passes unchanged. Hues and chromas measured from the
 * owner's Gemini spec of 30.11.2026 (its 40 % intensity); Neutral keeps the accepted grays and has no tint.
 */
internal data class AirTint(val hue: Float, val chroma: Float) {
    private val cosHue = cos(Math.toRadians(hue.toDouble())).toFloat()
    private val sinHue = sin(Math.toRadians(hue.toDouble())).toFloat()
    private val cache = ConcurrentHashMap<Any, Any>()

    /** The same hue at a strength that shows: the palette samples, Home's petal, the optional power button. */
    val vivid: AirTint by lazy { copy(chroma = VIVID_CHROMA) }

    operator fun invoke(color: Color): Color {
        if (color.isUnspecified) return color
        val lab = color.convert(ColorSpaces.Oklab)
        if (hypot(lab.green, lab.blue) > GRAY_CHROMA) return color
        val l = lab.red
        val c = chroma * minOf(l / DARK_RAMP, (1f - l) / LIGHT_RAMP).coerceIn(0f, 1f)
        return Color(l, c * cosHue, c * sinHue, color.alpha, ColorSpaces.Oklab).convert(ColorSpaces.Srgb)
    }

    /** [base] tinted by [map] once per palette: the helpers below are read per tile and per row. */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> cached(base: T, map: AirTint.(T) -> T): T = cache.getOrPut(base) { map(base) } as T

    private companion object {
        /** Above this OKLab chroma a color has a hue of its own; a tinted gray stays under it at the ends. */
        const val GRAY_CHROMA = 0.004f
        const val DARK_RAMP = 0.3f
        const val LIGHT_RAMP = 0.1f
        const val VIVID_CHROMA = 0.045f
    }
}

/** The tint of a stored palette name, see [SettingsStore.palette]. */
internal fun airTint(palette: String): AirTint? = when (palette) {
    SettingsStore.PALETTE_SAND -> AirTint(80f, 0.0085f)
    SettingsStore.PALETTE_SAGE -> AirTint(152f, 0.012f)
    SettingsStore.PALETTE_MIST -> AirTint(252f, 0.012f)
    SettingsStore.PALETTE_LAVENDER -> AirTint(300f, 0.013f)
    else -> null
}

/** A fixed Air gray in the chosen palette; Neutral, or outside Air, as it is. */
internal fun AirPalette?.tone(color: Color): Color = this?.tint?.invoke(color) ?: color

/** A gray in the chosen palette's hue at [AirTint.vivid]; Neutral, or outside Air, as it is. */
internal fun AirPalette?.vivid(color: Color): Color = this?.tint?.vivid?.invoke(color) ?: color

internal val AirOledEdge = Color(0xFFFFFFFF).copy(alpha = 0.08f)

/** The running green: Home's timer dot, and the same on «Активна» and the features' live badges (the owner, 30.11). */
internal val AirPositive = Color(0xFF2E8B57)

internal val LocalAirPalette = staticCompositionLocalOf<AirPalette?> { null }

private val LightPage = Color(0xFFF2F2F2)
private val DarkPage = Color(0xFF111111)
private val LightInk = Color(0xFF1A1A1A)
private val DarkInk = Color(0xFFF2F2F2)
private val LightSecondaryInk = Color(0xFF6B6B6B)
private val DarkSecondaryInk = Color(0xFF9B9B9B)
private val LightMutedInk = Color(0xFF969696)
private val DarkMutedInk = Color(0xFF6E6E6E)
private val LightAccent = Color(0xFF222222)
private val DarkAccent = Color(0xFFEBEBEB)
private val LightCard = Color(0xFFFFFFFF)
private val DarkCard = Color(0xFF1B1B1B)
private val LightField = Color(0xFFECECEC)
private val DarkField = Color(0xFF262626)
private val LightDockActiveSurface = Color(0xFFEFEFEF)
private val DarkDockActiveSurface = Color(0xFF282828)
private val LightSelected = Color(0xFFE2E2E2)
private val DarkSelected = Color(0xFF323232)
private val LightTrack = Color(0xFFE5E5E5)
private val LightRecessed = Color(0xFFEAEAEA)
private val DarkRecessed = Color(0xFF101010)
private val LightError = Color(0xFF9B3934)
private val DarkError = Color(0xFFFFB8B0)

private val NeutralGrayLight = AirPalette(
    scheme = lightColorScheme(
        primary = LightAccent,
        onPrimary = LightCard,
        primaryContainer = LightSelected,
        onPrimaryContainer = LightInk,
        inversePrimary = DarkAccent,
        secondary = LightSecondaryInk,
        onSecondary = LightCard,
        secondaryContainer = LightField,
        onSecondaryContainer = LightInk,
        tertiary = LightSecondaryInk,
        onTertiary = LightCard,
        tertiaryContainer = LightSelected,
        onTertiaryContainer = LightInk,
        background = LightPage,
        onBackground = LightInk,
        surface = LightPage,
        onSurface = LightInk,
        surfaceVariant = LightTrack,
        onSurfaceVariant = LightSecondaryInk,
        surfaceTint = LightAccent,
        outline = LightMutedInk,
        outlineVariant = Color(0xFFD8D8D8),
        inverseSurface = DarkPage,
        inverseOnSurface = DarkInk,
        surfaceBright = LightCard,
        surfaceDim = LightSelected,
        surfaceContainerLowest = LightRecessed,
        surfaceContainerLow = Color(0xFFF8F8F8),
        surfaceContainer = LightCard,
        surfaceContainerHigh = LightDockActiveSurface,
        surfaceContainerHighest = LightSelected,
        error = LightError,
        onError = Color(0xFFF8F8F8),
        errorContainer = Color(0xFFF9E6E4),
        onErrorContainer = LightError,
    ),
    graphite = Color(0xFF464646),
    selectedSurface = LightSelected,
    sheetNestedSurface = Color(0xFFF5F5F5),
    proxySelectedSurface = Color(0xFFDCDCDC),
    proxySelectionBadge = Color(0xFF2C2C2C),
    onProxySelectionBadge = Color.White,
    dockSurface = LightCard,
    dockActiveSurface = LightDockActiveSurface,
    dockActiveInk = Color(0xFF464646),
    dockInactive = Color(0xFF5E5E5E),
    powerIdle = LightRecessed,
    powerOn = listOf(Color(0xFF3F3F3F), Color(0xFF2C2C2C)),
    onPowerOn = LightCard,
    positive = AirPositive,
)

private val NeutralGrayDark = AirPalette(
    scheme = darkColorScheme(
        primary = DarkAccent,
        onPrimary = Color(0xFF171717),
        primaryContainer = DarkSelected,
        onPrimaryContainer = DarkInk,
        inversePrimary = LightAccent,
        secondary = DarkSecondaryInk,
        onSecondary = DarkPage,
        secondaryContainer = DarkField,
        onSecondaryContainer = DarkInk,
        tertiary = DarkSecondaryInk,
        onTertiary = DarkPage,
        tertiaryContainer = DarkSelected,
        onTertiaryContainer = DarkInk,
        background = DarkPage,
        onBackground = DarkInk,
        surface = DarkPage,
        onSurface = DarkInk,
        surfaceVariant = DarkSelected,
        onSurfaceVariant = DarkSecondaryInk,
        surfaceTint = DarkAccent,
        outline = DarkMutedInk,
        outlineVariant = Color(0xFF3D3D3D),
        inverseSurface = LightPage,
        inverseOnSurface = LightInk,
        surfaceBright = DarkSelected,
        surfaceDim = DarkRecessed,
        surfaceContainerLowest = DarkRecessed,
        surfaceContainerLow = Color(0xFF181818),
        surfaceContainer = DarkCard,
        surfaceContainerHigh = DarkDockActiveSurface,
        surfaceContainerHighest = DarkSelected,
        error = DarkError,
        onError = Color(0xFF381310),
        errorContainer = Color(0xFF4A2826),
        onErrorContainer = DarkError,
    ),
    graphite = Color(0xFFC6C6C6),
    selectedSurface = DarkSelected,
    sheetNestedSurface = Color(0xFF242424),
    proxySelectedSurface = Color(0xFF383838),
    proxySelectionBadge = Color(0xFFE6E6E6),
    onProxySelectionBadge = Color(0xFF171717),
    dockSurface = DarkCard,
    dockActiveSurface = DarkDockActiveSurface,
    dockActiveInk = Color(0xFFC6C6C6),
    dockInactive = Color(0xFFA3A3A3),
    powerIdle = Color(0xFF282828),
    powerOn = listOf(Color(0xFFE6E6E6), Color(0xFFD2D2D2)),
    onPowerOn = Color(0xFF171717),
    positive = AirPositive,
)

internal fun airPalette(dark: Boolean, oled: Boolean, wallpaper: Int?, tint: AirTint? = null): AirPalette {
    val gray = neutralPalette(dark, oled, wallpaper)
    return if (tint == null) gray else gray.tinted(tint)
}

private fun neutralPalette(dark: Boolean, oled: Boolean, wallpaper: Int?): AirPalette {
    val base = if (dark) NeutralGrayDark else NeutralGrayLight
    val palette = if (wallpaper == null) base else wallpaperTinted(base, wallpaper)
    return if (dark && oled) {
        val card = Color(0xFF161616)
        val nested = Color(0xFF222222)
        val dockActive = Color(0xFF242424)
        val selected = Color(0xFF2E2E2E)
        palette.copy(
            scheme = palette.scheme.copy(
                primaryContainer = selected,
                secondaryContainer = nested,
                tertiaryContainer = selected,
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = selected,
                surfaceBright = selected,
                surfaceContainer = card,
                surfaceContainerHigh = dockActive,
                surfaceContainerHighest = selected,
            ),
            selectedSurface = selected,
            sheetNestedSurface = Color(0xFF202020),
            proxySelectedSurface = Color(0xFF343434),
            dockSurface = card,
            dockActiveSurface = dockActive,
            dockInactive = Color(0xFF9E9E9E),
            oled = true,
        )
    } else palette
}

private fun AirPalette.tinted(t: AirTint): AirPalette = copy(
    scheme = scheme.tinted(t),
    graphite = t(graphite),
    selectedSurface = t(selectedSurface),
    sheetNestedSurface = t(sheetNestedSurface),
    proxySelectedSurface = t(proxySelectedSurface),
    proxySelectionBadge = t(proxySelectionBadge),
    onProxySelectionBadge = t(onProxySelectionBadge),
    dockSurface = t(dockSurface),
    dockActiveSurface = t(dockActiveSurface),
    dockActiveInk = t(dockActiveInk),
    dockInactive = t(dockInactive),
    powerIdle = t(powerIdle),
    powerOn = powerOn.map(t::invoke),
    onPowerOn = t(onPowerOn),
    tint = t,
)

/** The scheme's grays; the error roles keep their red ([AirTint] passes any hue). */
private fun ColorScheme.tinted(t: AirTint): ColorScheme = copy(
    primary = t(primary),
    onPrimary = t(onPrimary),
    primaryContainer = t(primaryContainer),
    onPrimaryContainer = t(onPrimaryContainer),
    inversePrimary = t(inversePrimary),
    secondary = t(secondary),
    onSecondary = t(onSecondary),
    secondaryContainer = t(secondaryContainer),
    onSecondaryContainer = t(onSecondaryContainer),
    tertiary = t(tertiary),
    onTertiary = t(onTertiary),
    tertiaryContainer = t(tertiaryContainer),
    onTertiaryContainer = t(onTertiaryContainer),
    background = t(background),
    onBackground = t(onBackground),
    surface = t(surface),
    onSurface = t(onSurface),
    surfaceVariant = t(surfaceVariant),
    onSurfaceVariant = t(onSurfaceVariant),
    surfaceTint = t(surfaceTint),
    outline = t(outline),
    outlineVariant = t(outlineVariant),
    inverseSurface = t(inverseSurface),
    inverseOnSurface = t(inverseOnSurface),
    surfaceBright = t(surfaceBright),
    surfaceDim = t(surfaceDim),
    surfaceContainerLowest = t(surfaceContainerLowest),
    surfaceContainerLow = t(surfaceContainerLow),
    surfaceContainer = t(surfaceContainer),
    surfaceContainerHigh = t(surfaceContainerHigh),
    surfaceContainerHighest = t(surfaceContainerHighest),
)

/** The Air wallpaper path uses the role's HCT tone with zero chroma. */
private fun wallpaperTinted(base: AirPalette, wallpaper: Int): AirPalette {
    val tint = WallpaperTint(wallpaper)
    fun gray(color: Color): Color {
        val result = tint.withToneOf(color, maxChroma = 0f)
        return if (result.red == result.green && result.green == result.blue) result else color
    }
    val scheme = base.scheme
    val page = gray(scheme.background)
    val ink = gray(scheme.onSurface)
    val secondaryInk = gray(scheme.onSurfaceVariant)
    val field = gray(scheme.secondaryContainer)
    val selected = gray(base.selectedSurface)
    val card = gray(scheme.surfaceContainer)

    if (contrast(ink, selected) < 4.5 || contrast(secondaryInk, selected) < 4.5) return base

    return base.copy(
        scheme = scheme.copy(
            primaryContainer = selected,
            onPrimaryContainer = ink,
            inversePrimary = gray(scheme.inversePrimary),
            secondary = secondaryInk,
            secondaryContainer = field,
            onSecondaryContainer = ink,
            tertiary = secondaryInk,
            tertiaryContainer = selected,
            onTertiaryContainer = ink,
            background = page,
            onBackground = ink,
            surface = page,
            onSurface = ink,
            onSurfaceVariant = secondaryInk,
            outline = gray(scheme.outline),
            outlineVariant = gray(scheme.outlineVariant),
            inverseSurface = gray(scheme.inverseSurface),
            inverseOnSurface = gray(scheme.inverseOnSurface),
            surfaceBright = gray(scheme.surfaceBright),
            surfaceDim = gray(scheme.surfaceDim),
            surfaceContainer = card,
            surfaceContainerLow = gray(scheme.surfaceContainerLow),
            surfaceContainerLowest = gray(scheme.surfaceContainerLowest),
            surfaceContainerHighest = selected,
        ),
        selectedSurface = selected,
        dockSurface = card,
    )
}

internal class WallpaperTint(wallpaper: Int) {
    private val seed = FloatArray(3).also { ColorUtils.colorToM3HCT(wallpaper, it) }

    fun atTone(tone: Float, maxChroma: Float): Color =
        Color(ColorUtils.M3HCTToColor(seed[0], minOf(seed[1], maxChroma), tone))

    fun withToneOf(color: Color, maxChroma: Float): Color {
        val hct = FloatArray(3).also { ColorUtils.colorToM3HCT(color.toArgb(), it) }
        return atTone(hct[2], maxChroma)
    }

    fun neutral(color: Color): Color = withToneOf(color, maxChroma = 4f)
}

private fun contrast(ink: Color, background: Color): Double =
    ColorUtils.calculateContrast(ink.toArgb(), background.toArgb())

internal data class AirProxyTileColors(
    val surface: Color,
    val selectedSurface: Color,
    val name: Color,
    val selectedName: Color,
    val protocol: Color,
    val delay: Color,
    val selectedDelay: Color,
    val favorite: Color,
    val favoriteOutline: Color,
    val badge: Color,
    val check: Color,
)

private val LightProxyTile = AirProxyTileColors(
    surface = Color(0xFFF5F5F5),
    selectedSurface = Color(0xFFEAEAEA),
    name = Color(0xFF3A3A3A),
    selectedName = Color(0xFF1A1A1A),
    protocol = Color(0xFF8A8A8A),
    delay = Color(0xFF686868),
    selectedDelay = Color(0xFF464646),
    favorite = Color(0xFF525252),
    favoriteOutline = Color(0xFFA8A8A8),
    badge = Color(0xFF464646),
    check = Color.White,
)

private val DarkProxyTile = AirProxyTileColors(
    surface = Color(0xFF232323),
    selectedSurface = Color(0xFF2E2E2E),
    name = Color(0xFFC8C8C8),
    selectedName = Color(0xFFF2F2F2),
    protocol = Color(0xFF808080),
    delay = Color(0xFF9A9A9A),
    selectedDelay = Color(0xFFD6D6D6),
    favorite = Color(0xFFC6C6C6),
    favoriteOutline = Color(0xFF6E6E6E),
    badge = Color(0xFFC6C6C6),
    check = Color(0xFF141414),
)

private val OledProxyTile = DarkProxyTile.copy(
    surface = Color(0xFF1C1C1C),
    selectedSurface = Color(0xFF272727),
    selectedName = Color(0xFFF5F5F5),
    protocol = Color(0xFF787878),
    delay = Color(0xFF949494),
    favoriteOutline = Color(0xFF666666),
    check = Color(0xFF0D0D0D),
)

internal fun AirPalette.proxyTiles(dark: Boolean): AirProxyTileColors = when {
    oled -> OledProxyTile
    dark -> DarkProxyTile
    else -> LightProxyTile
}.let { base ->
    tint?.cached(base) {
        AirProxyTileColors(
            this(it.surface), this(it.selectedSurface), this(it.name), this(it.selectedName), this(it.protocol),
            this(it.delay), this(it.selectedDelay), this(it.favorite), this(it.favoriteOutline), this(it.badge), this(it.check),
        )
    } ?: base
}

/** Air's switch: a borderless pill, on in the graphite of Air's accents. */
@Immutable
internal data class AirSwitchColors(val trackOff: Color, val thumbOff: Color, val trackOn: Color, val thumbOn: Color)

private val LightSwitch = AirSwitchColors(Color(0xFFE4E4E4), Color.White, Color(0xFF383838), Color.White)
private val DarkSwitch = AirSwitchColors(Color(0xFF2C2C2C), Color(0xFF9A9A9A), Color(0xFFE6E6E6), Color(0xFF171717))
private val OledSwitch = DarkSwitch.copy(trackOff = Color(0xFF262626), thumbOff = Color(0xFF8E8E8E))

internal fun AirPalette.switches(dark: Boolean): AirSwitchColors = when {
    oled -> OledSwitch
    dark -> DarkSwitch
    else -> LightSwitch
}.let { base ->
    tint?.cached(base) { AirSwitchColors(this(it.trackOff), this(it.thumbOff), this(it.trackOn), this(it.thumbOn)) } ?: base
}

/** A segmented control's track and its chosen pill; the OLED track also takes [AirOledEdge]. */
internal data class AirSegmentColors(val track: Color, val pill: Color)

private val LightSegments = AirSegmentColors(Color(0xFFEFEFEF), Color.White)
private val DarkSegments = AirSegmentColors(Color(0xFF171717), Color(0xFF2F2F2F))
private val OledSegments = DarkSegments.copy(track = Color(0xFF121212))
// On the page itself the card's track merged with the gray page (the owner, 30.11): a step deeper in light, a step
// up in dark; OLED keeps its hairline.
private val LightPageSegments = LightSegments.copy(track = Color(0xFFE3E3E3))
private val DarkPageSegments = DarkSegments.copy(track = Color(0xFF1F1F1F))

/** [onPage] — the track stands on the page, not on a card or a sheet. */
internal fun AirPalette.segments(dark: Boolean, onPage: Boolean = false): AirSegmentColors = when {
    oled -> OledSegments
    dark -> if (onPage) DarkPageSegments else DarkSegments
    else -> if (onPage) LightPageSegments else LightSegments
}.let { base -> tint?.cached(base) { AirSegmentColors(this(it.track), this(it.pill)) } ?: base }

/** A round button on a floating sheet: a step above the nested surface, the tone of the subscription card's circles. */
internal fun airSheetControl(dark: Boolean): Color = if (dark) Color(0xFF2C2C2C) else Color(0xFFEFEFEF)

/** The line between the rows of a card. */
internal fun airHairline(dark: Boolean): Color = if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f)


@Immutable
internal data class AirFieldNoticeColors(val fill: Color, val ink: Color)

private val WarningFillLight = Color(0xFFC98212)
private val WarningFillDark = Color(0xFFE5A93C)
private val WarningInkLight = Color(0xFF9E630A)
private val WarningInkDark = Color(0xFFF0B956)
private val ErrorFillLight = Color(0xFFD9383A)
private val ErrorFillDark = Color(0xFFF26D6E)
private val ErrorInkLight = Color(0xFFC62828)
private val ErrorInkDark = Color(0xFFF28B82)

internal fun airFieldNoticeColors(dark: Boolean, warning: Boolean): AirFieldNoticeColors = when {
    warning && dark -> AirFieldNoticeColors(WarningFillDark.copy(alpha = 0.12f), WarningInkDark)
    warning -> AirFieldNoticeColors(WarningFillLight.copy(alpha = 0.09f), WarningInkLight)
    dark -> AirFieldNoticeColors(ErrorFillDark.copy(alpha = 0.12f), ErrorInkDark)
    else -> AirFieldNoticeColors(ErrorFillLight.copy(alpha = 0.08f), ErrorInkLight)
}

/** The status capsule of [com.github.kr328.clash.ui.components.DuckerAlertCard]: the field notice hues, a denser fill. */
internal fun airAlertColors(dark: Boolean, warning: Boolean): AirFieldNoticeColors = when {
    warning && dark -> AirFieldNoticeColors(WarningFillDark.copy(alpha = 0.14f), WarningInkDark)
    warning -> AirFieldNoticeColors(WarningFillLight.copy(alpha = 0.11f), WarningInkLight)
    dark -> AirFieldNoticeColors(ErrorFillDark.copy(alpha = 0.14f), ErrorInkDark)
    else -> AirFieldNoticeColors(ErrorFillLight.copy(alpha = 0.10f), ErrorInkLight)
}
