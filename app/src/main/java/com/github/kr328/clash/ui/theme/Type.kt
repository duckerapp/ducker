package com.github.kr328.clash.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R

/** One bundled variable font supplies the weights used by the existing Material text roles. */
@OptIn(ExperimentalTextApi::class)
internal val Onest = FontFamily(
    listOf(400, 450, 500, 600, 650, 700, 900).map { weight ->
        Font(
            resId = R.font.onest,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

/** Preserve the type scale; small labels carry quiet metadata rather than button emphasis. */
private val Defaults = Typography()

internal val DuckerTypography = with(Defaults) {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = Onest),
        displayMedium = displayMedium.copy(fontFamily = Onest),
        displaySmall = displaySmall.copy(fontFamily = Onest),
        headlineLarge = headlineLarge.copy(fontFamily = Onest),
        headlineMedium = headlineMedium.copy(fontFamily = Onest),
        headlineSmall = headlineSmall.copy(fontFamily = Onest),
        titleLarge = titleLarge.copy(fontFamily = Onest),
        titleMedium = titleMedium.copy(fontFamily = Onest),
        titleSmall = titleSmall.copy(fontFamily = Onest),
        bodyLarge = bodyLarge.copy(fontFamily = Onest),
        bodyMedium = bodyMedium.copy(fontFamily = Onest),
        bodySmall = bodySmall.copy(fontFamily = Onest),
        labelLarge = labelLarge.copy(fontFamily = Onest),
        labelMedium = labelMedium.copy(fontFamily = Onest),
        labelSmall = labelSmall.copy(fontFamily = Onest, fontWeight = FontWeight.Normal),
    )
}

/**
 * Proportional figures: Onest's tabular digits are all as wide as «0» and stood apart like typewriter type (D-323),
 * in pings and byte counters too. Only the session timers, ticking every second, ask for `tnum` themselves.
 */
private fun airText(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) = TextStyle(
    fontFamily = Onest,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** Onest at 400 read thin and loose on the light cards; 450 sits between it and the 500 of interactive rows. */
private val AirBody = FontWeight(450)

// Onest is a wide face: text from 13 sp up is drawn slightly tighter, small labels keep their air.
internal val AirTypography = DuckerTypography.copy(
    displaySmall = airText(32, 38, FontWeight.Bold, -0.5f),
    // Page titles a touch under Bold (the owner, 30.11: «чуть-чуть менее жирными»); Home's wordmark keeps its own.
    headlineSmall = airText(24, 30, FontWeight(650), -0.5f),
    // Every sheet title and Home's connection status.
    titleLarge = airText(22, 26, FontWeight.SemiBold, -0.3f),
    titleMedium = airText(16, 22, FontWeight.SemiBold, -0.2f),
    titleSmall = airText(15, 20, FontWeight.Medium, -0.15f),
    bodyLarge = airText(16, 22, AirBody, -0.15f),
    bodyMedium = airText(14, 20, AirBody, -0.1f),
    bodySmall = airText(13, 18, AirBody, -0.05f),
    labelLarge = airText(14, 18, FontWeight.SemiBold, -0.1f),
    labelMedium = airText(12, 16, FontWeight.Medium),
    labelSmall = airText(11, 14, FontWeight.Medium),
)

internal val AirMetric = airText(13, 18, FontWeight.Medium)
