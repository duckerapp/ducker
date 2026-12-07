package com.github.kr328.clash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.util.lerp
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.AirFloatingSheetShape
import com.github.kr328.clash.ui.theme.AirOledEdge
import kotlin.math.roundToInt

internal val LocalFloatingSheet = staticCompositionLocalOf { false }
internal val LocalFloatingSheetCount = staticCompositionLocalOf<MutableIntState?> { null }

@Composable
internal fun DuckerFloatingSheet(
    open: Boolean,
    title: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    hint: String? = null,
    start: FocusRequester? = null,
    titleAction: (@Composable () -> Unit)? = null,
    expandable: Boolean = false,
    centerTitle: Boolean = false,
    onAsk: (() -> Unit)? = null,
    scrollable: Boolean = true,
    compact: Boolean = false,
    titleStyle: TextStyle? = null,
    softShadow: Boolean = false,
    /** See [DuckerSheet]'s `hintBesideAction`. */
    hintBesideAction: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val floating = LocalAirPalette.current != null
    // The caller retains the dialog through its exit animation.
    if (floating) FloatingSheetShown(true)
    DuckerSheet(
        open = open,
        title = title,
        busy = busy,
        hint = hint,
        start = start,
        onDismiss = onDismiss,
        onClosed = onClosed,
        onAsk = onAsk,
        scrollable = scrollable,
        compact = floating && compact,
        titleStyle = titleStyle,
        titleAction = titleAction,
        centerTitle = floating && centerTitle,
        floating = floating,
        floatingShadow = softShadow,
        expandable = expandable,
        hintBesideAction = hintBesideAction,
        content = content,
    )
}

internal class FloatingSheetExpansion {
    var fraction by mutableFloatStateOf(0f)
    var rangePx = 0f
    var compactHeight = 0

    fun drag(delta: Float): Float {
        if (rangePx <= 0f) return 0f

        val before = fraction
        fraction = (before - delta / rangePx).coerceIn(0f, 1f)
        return (before - fraction) * rangePx
    }
}

private val FloatingSheetGap = 12.dp

/**
 * A compact sheet's gap under it, above its box, whose bottom is max(keyboard, bar): the sheet stands max(keyboard + 12 dp,
 * bar) above the screen's edge, so a gesture bar's strip counts toward the gap and the frame is even on every side (D-670).
 */
internal fun Density.compactBottomGap(keyboard: Int, bar: Int) =
    maxOf(keyboard + FloatingSheetGap.roundToPx(), bar) - maxOf(keyboard, bar)

internal fun Density.safeBottom(bars: WindowInsets, ime: WindowInsets) =
    (bars.getBottom(this) - ime.getBottom(this)).coerceAtLeast(0)

internal fun Modifier.floatingSheetSurface(
    fill: Color,
    oled: Boolean,
): Modifier = graphicsLayer {
    shape = AirFloatingSheetShape
    clip = true
}.background(fill).then(
    if (oled) Modifier.drawWithCache {
        val outline = AirFloatingSheetShape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(2.dp.toPx())
        onDrawWithContent {
            drawContent()
            // The layer clips the outside half of the stroke.
            drawOutline(outline, color = AirOledEdge, style = stroke)
        }
    } else Modifier,
)

internal fun Modifier.floatingSheetFrame(
    bars: WindowInsets,
    ime: WindowInsets,
    expansion: FloatingSheetExpansion?,
): Modifier = layout { measurable, constraints ->
    val fraction = expansion?.fraction ?: 0f
    // The compact viewport already consumes its IME and navigation insets.
    val nav = if (expansion == null) 0 else safeBottom(bars, ime)
    val outside = nav - (fraction * nav).roundToInt()
    val gap = (FloatingSheetGap.toPx() * (1f - fraction)).roundToInt()
    val bottom = (if (expansion == null) compactBottomGap(ime.getBottom(this), bars.getBottom(this)) else gap + outside)
        .coerceAtMost(constraints.maxHeight)
    val width = (lerp(minOf(constraints.maxWidth, ReadableWidth.roundToPx()), constraints.maxWidth, fraction) - 2 * gap)
        .coerceAtLeast(0)
    val fullHeight = constraints.maxHeight - bottom
    val compactLimit = (constraints.maxHeight * 0.60f).roundToInt().coerceAtMost(fullHeight)
    val minHeight = if (expansion != null && fraction > 0f) {
        lerp(expansion.compactHeight, constraints.maxHeight, fraction).minus(bottom).coerceIn(0, fullHeight)
    } else 0
    val maxHeight = when {
        expansion == null -> fullHeight
        fraction == 0f -> compactLimit
        else -> minHeight
    }
    val placeable = measurable.measure(constraints.copy(
        minWidth = width,
        maxWidth = width,
        minHeight = minHeight,
        maxHeight = maxHeight,
    ))
    val height = placeable.height + bottom
    if (expansion != null && fraction == 0f) {
        expansion.compactHeight = height
        expansion.rangePx = (constraints.maxHeight - height).toFloat()
    }

    layout(constraints.maxWidth, height) {
        placeable.placeRelative((constraints.maxWidth - width) / 2, 0)
    }
}

/** Keep controls above the bar when the surface extends behind it. */
internal fun Modifier.floatingSheetBottomInset(expansion: FloatingSheetExpansion, bars: WindowInsets, ime: WindowInsets): Modifier =
    layout { measurable, constraints ->
        val bottom = (safeBottom(bars, ime) * expansion.fraction).roundToInt().coerceAtMost(constraints.maxHeight)
        // The scroll container measures its content with Constraints.Infinity.
        val placeable = measurable.measure(constraints.offset(vertical = -bottom))
        layout(placeable.width, placeable.height + bottom) { placeable.placeRelative(0, 0) }
    }

/**
 * Counts an Air floating sheet in [LocalFloatingSheetCount] while [shown], so the dock steps away under it. A sheet kept
 * composed while closed passes whether it is open or still leaving.
 */
@Composable
internal fun FloatingSheetShown(shown: Boolean) {
    val sheets = LocalFloatingSheetCount.current ?: return
    DisposableEffect(sheets, shown) {
        if (shown) sheets.intValue++
        onDispose { if (shown) sheets.intValue-- }
    }
}
