package com.github.kr328.clash.ui.home

import com.github.kr328.clash.ui.theme.overlay
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.withStyle
import com.github.kr328.clash.ui.components.LocalAirTabCards
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import com.github.kr328.clash.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.R
import com.github.kr328.clash.ui.components.AlertSeverity
import com.github.kr328.clash.ui.components.DuckerAlertCard
import com.github.kr328.clash.ui.components.FitLabel
import com.github.kr328.clash.ui.components.Symbols
import com.github.kr328.clash.ui.components.duckerSoftShadow
import com.github.kr328.clash.ui.components.labelWeights
import com.github.kr328.clash.ui.components.screenInsets
import com.github.kr328.clash.ui.settings.currentLanguageLabel
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import com.github.kr328.clash.ui.theme.Onest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The Air welcome's ways in (D-605). Each opens the add sheet; the chips start their action in it at once. */
class WelcomeActions(
    val onLanguage: () -> Unit,
    val onAdd: () -> Unit,
    val onPaste: () -> Unit,
    val onScan: () -> Unit,
    val onFile: () -> Unit,
)

/**
 * The Air phone's welcome while there is no subscription (D-605, replacing D-98's there): the brand as a headline, the
 * language, the duck on a slowly turning Cookie-7 and the ways to add a subscription. The dock is hidden meanwhile.
 */
@Composable
internal fun AirWelcome(
    onSettings: () -> Unit,
    onBird: (() -> Unit)?,
    headerUpdate: HeaderUpdate?,
    appCards: (@Composable () -> Unit)?,
    outOfSpace: Boolean,
    actions: WelcomeActions,
    contentPadding: PaddingValues,
    /** On screen, under no other page: the cookie turns only then. */
    shown: Boolean,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // The bar's height as the floating sheets read it: the scaffold has already consumed it for its own children, and
    // `navigationBarsPadding` then gave nothing, leaving the button 16 dp below a sheet's bottom edge. Measured from the
    // same bar, the button's 20 dp stays inside the sheets' 12 dp gap, so an open sheet covers the actions.
    val bar = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    Column(
        modifier.fillMaxSize()
            // The dock is hidden here, so only the status bar's room from the scaffold.
            .padding(top = contentPadding.calculateTopPadding(), bottom = bar)
            .screenInsets()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
    ) {
        // The graphite of the Air tabs' headers: quieter than the headline below them.
        CompositionLocalProvider(LocalAirTabCards provides true) {
            BrandHeader(null, onSettings, null, headerUpdate, leading = { LanguagePill(actions.onLanguage) })
        }

        WelcomeHeadline(Modifier.padding(start = 4.dp, top = 28.dp, end = 4.dp).then(birdTaps(onBird)))

        if (appCards != null) {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { appCards() }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Large text or a short window give the room to the actions; the duck shrinks, then leaves. Lifted to the
            // optical centre, so it does not sink towards the add button; the room above keeps the lift clear.
            val size = min(COOKIE_SIZE, maxHeight - COOKIE_LIFT * 2 - 24.dp)
            if (size >= 72.dp) WelcomeCookie(size, shown, Modifier.offset(y = -COOKIE_LIFT))
        }

        if (outOfSpace) {
            DuckerAlertCard(
                AlertSeverity.Error, stringResource(R.string.no_space_title), stringResource(R.string.no_space_hint),
                Modifier.padding(bottom = 12.dp),
            )
        }

        Column {
            Text(
                stringResource(R.string.welcome_air_hint),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            WelcomeChips(actions, Modifier.padding(top = 12.dp))
            AddButton(actions.onAdd, Modifier.padding(top = 16.dp))
        }
    }
}

/** «Добро пожаловать в» and the brand on a line of its own, wherever the language puts it. */
@Composable
private fun WelcomeHeadline(modifier: Modifier) {
    val full = stringResource(R.string.welcome_air_title, BRAND)
    val at = full.indexOf(BRAND)
    val text = buildAnnotatedString {
        if (at < 0) {
            append(full)
            return@buildAnnotatedString
        }
        val before = full.take(at).trim()
        val after = full.substring(at + BRAND.length).trim()
        // Each part a paragraph of its own, so the brand keeps its taller line.
        if (before.isNotEmpty()) withStyle(ParagraphStyle(lineHeight = 38.sp)) { append(before) }
        withStyle(ParagraphStyle(lineHeight = 40.sp)) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 36.sp)) { append(BRAND) }
        }
        if (after.isNotEmpty()) withStyle(ParagraphStyle(lineHeight = 38.sp)) { append(after) }
    }

    // Tight tracking suits Latin and Cyrillic; it would pull the joined letters of Arabic and Persian apart.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Text(
        text,
        // The width that sets «Добро / пожаловать в» over the brand, as in the owner's concept.
        modifier.widthIn(max = 270.dp),
        style = if (rtl) HeadlineStyle.copy(letterSpacing = 0.sp) else HeadlineStyle,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun LanguagePill(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.height(36.dp).duckerSoftShadow(CircleShape).clip(CircleShape).background(welcomeControlFill())
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.language), onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Symbols.Language, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Text(currentLanguageLabel(), style = MaterialTheme.typography.labelMedium, color = scheme.onSurface)
    }
}

/** The duck stays upright on a Cookie-7 that turns once in 18 s; the turn follows the system's animation scale. */
@Composable
private fun WelcomeCookie(size: Dp, shown: Boolean, modifier: Modifier = Modifier) {
    val air = LocalAirPalette.current
    val scheme = MaterialTheme.colorScheme
    // Light keeps the white cookie and its shadow; on the dark pages a lighter fill and a faint edge carry the lobes.
    val (fill, edge) = when {
        air == null || !LocalThemeDark.current -> scheme.surfaceContainer to null
        air.oled -> scheme.surfaceContainer to air.overlay(true, 0.12f)
        else -> scheme.surfaceContainerHigh to air.overlay(true, 0.08f)
    }
    // Under Settings or another page it waits where it was, as Home's wave does: no frames for a hidden turn.
    val angle = connectionRotation(COOKIE_PERIOD_MS.takeIf { shown })
    val duck = themedDuck(size * DUCK_SHARE)

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        // The soft shadow as the cookie's mean circle: Android before 11 casts no shadow for a concave outline, and
        // at this depth the difference does not show.
        Box(Modifier.padding(size * COOKIE_DEPTH).fillMaxSize().duckerSoftShadow(CircleShape))
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { rotationZ = angle.value }
                .drawWithCache {
                    val stroke = 1.dp.toPx()
                    // Inset by half the edge, so the stroke stays inside the cookie's bounds.
                    val path = cookiePath(Offset(this.size.width / 2, this.size.height / 2), this.size.minDimension / 2 - stroke / 2)
                    onDrawBehind {
                        drawPath(path, fill)
                        if (edge != null) drawPath(path, edge, style = Stroke(stroke))
                    }
                },
        )
        // Its canvas is wider than the cookie; only the transparent margin passes the cookie's bounds.
        Image(duck, contentDescription = null, modifier = Modifier.requiredSize(size * DUCK_SHARE))
    }
}

/** Seven soft lobes, the shape of Home's power button (D-600). */
private fun cookiePath(center: Offset, radius: Float) = Path().apply {
    for (index in 0 until COOKIE_POINTS) {
        val angle = 2 * PI * index / COOKIE_POINTS
        val r = radius * (1f + COOKIE_DEPTH * cos(7 * angle).toFloat()) / (1f + COOKIE_DEPTH)
        val x = center.x + r * cos(angle).toFloat()
        val y = center.y + r * sin(angle).toFloat()
        if (index == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * The splash duck without its backing, in the variant of the app's theme rather than the system's night mode (as the
 * TV splash, D-484), halved down to its size so the edges stay smooth.
 */
@Composable
private fun themedDuck(size: Dp): ImageBitmap {
    val context = LocalContext.current
    val base = LocalConfiguration.current
    val dark = LocalThemeDark.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    return remember(context, base, dark, px) {
        val config = Configuration(base).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        var bitmap = BitmapFactory.decodeResource(context.createConfigurationContext(config).resources, R.drawable.splash_duck)
        while (bitmap.width >= px * 2) bitmap = Bitmap.createScaledBitmap(bitmap, bitmap.width / 2, bitmap.height / 2, true)
        Bitmap.createScaledBitmap(bitmap, px, px, true).asImageBitmap()
    }
}

@Composable
private fun WelcomeChips(actions: WelcomeActions, modifier: Modifier) {
    val chips = listOf(
        Triple(Symbols.ContentPaste, stringResource(R.string.welcome_air_paste), actions.onPaste),
        Triple(Symbols.QrCodeScanner, stringResource(R.string.welcome_air_qr), actions.onScan),
        Triple(Symbols.FileOpen, stringResource(R.string.add_from_file), actions.onFile),
    )
    val style = MaterialTheme.typography.labelMedium
    // Shares by each label's width with its icon, so a long word in one language does not crowd the others.
    val widths = labelWeights(chips.map { it.second }, style, CHIP_EDGE + 10.dp)

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEachIndexed { index, (icon, label, onClick) ->
            WelcomeChip(icon, label, onClick, Modifier.weight(widths[index]))
        }
    }
}

@Composable
private fun WelcomeChip(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.heightIn(min = 40.dp)
            .duckerSoftShadow(CircleShape)
            .clip(CircleShape)
            .background(welcomeControlFill())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = CHIP_EDGE),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(15.dp))
        FitLabel(label, MaterialTheme.typography.labelMedium, color = scheme.onSurface)
    }
}

/** The language pill and the chips: white with the soft shadow in Light, a raised grey on the dark pages. */
@Composable
private fun welcomeControlFill(): Color =
    if (LocalThemeDark.current) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier) {
    val air = LocalAirPalette.current ?: return
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).clip(CircleShape).background(air.proxySelectionBadge)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.add_subscription),
            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
            color = air.onProxySelectionBadge, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val BRAND = "DUCKER"
private val COOKIE_SIZE = 180.dp
private val COOKIE_LIFT = 12.dp
private const val COOKIE_DEPTH = 0.055f
private const val COOKIE_POINTS = 96
private const val COOKIE_PERIOD_MS = 18_000

/** The splash duck fills 43 % of its canvas; at this share it is 82 dp wide on the 180 dp cookie. */
private const val DUCK_SHARE = 82f / 180f / 0.43f
private val CHIP_EDGE = 12.dp

private val HeadlineStyle = TextStyle(
    fontFamily = Onest,
    fontWeight = FontWeight.Normal,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.8).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)
