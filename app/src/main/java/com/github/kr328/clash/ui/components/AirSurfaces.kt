package com.github.kr328.clash.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.github.kr328.clash.ui.theme.AirOledEdge
import com.github.kr328.clash.ui.theme.AirSegmentColors
import com.github.kr328.clash.ui.theme.LocalAirPalette
import com.github.kr328.clash.ui.theme.LocalThemeDark
import kotlin.math.ceil
import kotlin.math.roundToInt

internal val LocalAirTabCards = staticCompositionLocalOf { false }

internal enum class AirShadow(val offsetY: Dp, val blur: Dp, val alpha: Float) {
    Card(2.dp, 10.dp, 0.03f),
    Floating(3.dp, 14.dp, 0.05f),
}

@Composable
internal fun Modifier.duckerSoftShadow(shape: Shape, shadow: AirShadow = AirShadow.Card): Modifier {
    if (LocalAirPalette.current == null || LocalThemeDark.current) return this

    return drawWithCache {
        val (bounds, corner) = when (val outline = shape.createOutline(size, layoutDirection, this)) {
            is Outline.Rounded -> outline.bounds to outline.roundRect.topLeftCornerRadius.x
            is Outline.Rectangle -> outline.rect to 0f
            is Outline.Generic -> return@drawWithCache onDrawBehind {}
        }
        onDrawBehind { drawDuckerSoftShadow(bounds, corner, shadow) }
    }
}

private data class ShadowMaskKey(val corner: Int, val blur: Float)

private class ShadowMask(key: ShadowMaskKey) {
    val bleed = ceil(key.blur * 2).toInt()
    private val cap = bleed + key.corner
    private val side = 2 * cap + 1
    val edges = intArrayOf(0, cap, cap + 1, side)
    val image: ImageBitmap = createBitmap(side, side).also {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(key.blur, BlurMaskFilter.Blur.NORMAL)
        }
        val radius = key.corner.toFloat()
        Canvas(it).drawRoundRect(
            bleed.toFloat(), bleed.toFloat(), (side - bleed).toFloat(), (side - bleed).toFloat(),
            radius, radius, paint,
        )
    }.asImageBitmap()
}

private val shadowMasks = object : LruCache<ShadowMaskKey, ShadowMask>(24) {
    override fun create(key: ShadowMaskKey): ShadowMask = ShadowMask(key)
}

internal fun clearDuckerSoftShadows() = shadowMasks.evictAll()

/** Rounded corners stay cached while the straight edges stretch with the card's height. */
internal fun DrawScope.drawDuckerSoftShadow(bounds: Rect, corner: Float, shadow: AirShadow = AirShadow.Card) {
    val left = bounds.left.roundToInt()
    val right = bounds.right.roundToInt()
    val width = right - left
    val top = (bounds.top + shadow.offsetY.toPx()).roundToInt()
    val bottom = (bounds.bottom + shadow.offsetY.toPx()).roundToInt()
    val height = bottom - top
    if (width <= 0 || height <= 0) return

    val radius = corner.roundToInt().coerceIn(0, minOf(width, height) / 2)
    val mask = shadowMasks.get(ShadowMaskKey(radius, shadow.blur.toPx()))
    val x = intArrayOf(left - mask.bleed, left + radius, right - radius, right + mask.bleed)
    val y = intArrayOf(top - mask.bleed, top + radius, bottom - radius, bottom + mask.bleed)
    val source = mask.edges
    for (row in 0..2) {
        for (column in 0..2) {
            // The opaque card covers the center tile.
            if (row == 1 && column == 1) continue
            val tileWidth = x[column + 1] - x[column]
            val tileHeight = y[row + 1] - y[row]
            if (tileWidth <= 0 || tileHeight <= 0) continue
            drawImage(
                mask.image,
                srcOffset = IntOffset(source[column], source[row]),
                srcSize = IntSize(source[column + 1] - source[column], source[row + 1] - source[row]),
                dstOffset = IntOffset(x[column], y[row]),
                dstSize = IntSize(tileWidth, tileHeight),
                alpha = shadow.alpha,
            )
        }
    }
}

/**
 * A segmented control's round track; on OLED with the hairline edge that keeps it off the black page. [corner] — a
 * track of several lines of choices keeps one line's rounding.
 */
internal fun DrawScope.drawAirSegmentTrack(
    colors: AirSegmentColors, oled: Boolean, topLeft: Offset, size: Size, corner: Float = size.height / 2,
) {
    drawRoundRect(colors.track, topLeft, size, CornerRadius(corner))
    if (!oled) return
    val edge = 1.dp.toPx()
    drawRoundRect(
        AirOledEdge, topLeft + Offset(edge / 2, edge / 2), Size(size.width - edge, size.height - edge),
        CornerRadius(corner - edge / 2), style = Stroke(edge),
    )
}

/** The chosen segment's pill: white over a soft shadow in light, the raised gray in dark. */
internal fun DrawScope.drawAirSegmentPill(colors: AirSegmentColors, dark: Boolean, topLeft: Offset, size: Size) {
    if (!dark) drawDuckerSoftShadow(Rect(topLeft, size), size.height / 2)
    drawRoundRect(colors.pill, topLeft, size, CornerRadius(size.height / 2))
}
