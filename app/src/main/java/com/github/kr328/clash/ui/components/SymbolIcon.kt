package com.github.kr328.clash.ui.components

import android.graphics.Paint
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.kr328.clash.ui.theme.LocalAirPalette
import kotlin.math.abs

/**
 * The stroke of every Air symbol from [AirIconFullSize] up (D-611): the owner chose 1.8 dp after trying 1.9. At one
 * weight a symbol's stroke grows with its size, 1.1 dp at 16 dp and 1.7 dp at 24 dp.
 */
internal val AirIconStroke = 1.8.dp

/**
 * Below this size a symbol keeps the proportions it has here, its stroke shrinking with it: at 1.8 dp a 16 dp symbol
 * beside a label read too heavy (the owner, 30.11: Home's «Обновить», «Поддержка» and the favourite star).
 */
internal val AirIconFullSize = 20.dp

/** Settings keep their lighter symbols at weight 500 (D-611); the screen provides `true`. */
val LocalPlainIcons = staticCompositionLocalOf { false }

/**
 * Material's [androidx.compose.material3.Icon] for this app's code: in Air a [Symbols] icon is drawn by [SymbolPainter]
 * at [AirIconStroke]; any other vector, Glass, TV and Settings draw as before.
 */
@Composable
fun Icon(imageVector: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    val heavier = if (LocalAirPalette.current != null && !LocalPlainIcons.current) heavierSymbol(imageVector.name) else null
    if (heavier == null) {
        androidx.compose.material3.Icon(imageVector, contentDescription, modifier, tint)
    } else {
        val painter = remember(imageVector) { SymbolPainter(imageVector, heavier) }
        androidx.compose.material3.Icon(painter, contentDescription, modifier, tint)
    }
}

@Composable
fun Icon(painter: Painter, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) =
    androidx.compose.material3.Icon(painter, contentDescription, modifier, tint)

/** Stroke widths on the 960 grid, measured on `remove` at weights 500, 600 and 700. */
private val Strokes = floatArrayOf(68.14f, 79.22f, 94f)

/**
 * For a [target] stroke on the 960 grid: the weight to draw (index into 500, 600, 700) and how much to widen its
 * outline, when even 700 is thinner than the target.
 */
internal fun symbolStroke(target: Float): Pair<Int, Float> {
    val index = Strokes.indices.minBy { abs(Strokes[it] - target) }
    return index to (target - Strokes[index]).coerceAtLeast(0f)
}

/**
 * Draws the weight whose stroke is nearest [AirIconStroke] at the drawn size (scaled down below [AirIconFullSize]);
 * below it the outline is widened to the stroke. One fill-and-stroke pass, so a translucent tint does not
 * darken where the two overlap.
 */
private class SymbolPainter(vector: ImageVector, heavier: Array<String>) : Painter() {
    private val paths: List<Path> = listOf(
        ((vector.root[0] as VectorGroup)[0] as VectorPath).pathData.toPath(),
        PathParser().parsePathString(heavier[0]).toPath(),
        PathParser().parsePathString(heavier[1]).toPath(),
    )
    private val mirrored = vector.autoMirror
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    override val intrinsicSize: Size get() = Size.Unspecified

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        paint.colorFilter = colorFilter?.asAndroidColorFilter()
        return true
    }

    override fun DrawScope.onDraw() {
        if (size.minDimension <= 0f) return
        val target = AirIconStroke.toPx() * GRID / maxOf(size.minDimension, AirIconFullSize.toPx())
        val (index, widen) = symbolStroke(target)
        paint.style = if (widen > 0f) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
        paint.strokeWidth = widen
        val mirror = mirrored && layoutDirection == LayoutDirection.Rtl
        withTransform({
            if (mirror) scale(-1f, 1f)
            scale(size.width / GRID, size.height / GRID, Offset.Zero)
            translate(0f, GRID)
        }) {
            drawIntoCanvas { it.nativeCanvas.drawPath(paths[index].asAndroidPath(), paint) }
        }
    }

    private companion object {
        const val GRID = 960f
    }
}
