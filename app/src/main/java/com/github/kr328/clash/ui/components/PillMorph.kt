package com.github.kr328.clash.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Air's «Возможности» growing out of Home's pill and back into it (container transform). One [progress], 0 closed
 * and 1 open, eased by its tween; everything reads it only in layout-free phases (layers, drawing, touches), so the
 * transform recomposes and measures nothing per frame. The screen is measured once at full size and clipped.
 */
@Stable
class PillMorph(open: Float) {
    val progress = Animatable(open)

    /**
     * The system's Back (a gesture or a press) leaves as every screen does, by its card: Home stands as under any
     * screen at once ([held] to 0), and the pill shows under the card.
     */
    var gesture by mutableStateOf(false)
    val held = Animatable(1f)

    /** How far Home has stepped back and dimmed. */
    fun depth(): Float = progress.value * held.value

    /** The pill in the root, taken while Home stands still (progress 0): Home is scaled under the open screen. */
    var from = Rect.Zero

    /** The screen's layer in the root and its size, from its placement. */
    var origin = Offset.Zero
    var area = Size.Zero

    /** The direction of the current run, for its windows. */
    var opening = true

    /** What the last frame showed per [Track], so a reversal continues from it instead of jumping to the other run's windows. */
    private val shown = FloatArray(Track.entries.size) { window(Track.entries[it], true, open) }
    private val begun = shown.copyOf()
    private var startAt = open

    /** The pill's own tap: a tap on the shrinking container reopens it as one on the pill would. */
    var onPill: () -> Unit = {}

    /** Starts a run from where the last one stopped; [fresh] drops what a gesture's flight left (its card was away). */
    fun start(open: Boolean, fresh: Boolean) {
        opening = open
        startAt = progress.value
        for (track in Track.entries) {
            begun[track.ordinal] = if (fresh) window(track, open, startAt) else shown[track.ordinal]
        }
    }

    /** The [track]'s value at [p] in this run; also kept as what was shown. */
    fun value(track: Track, p: Float): Float {
        val i = track.ordinal
        val target = if (opening) 1f else 0f
        val way = target - startAt
        val left = if (way == 0f) 0f else 1f - ((p - startAt) / way).coerceIn(0f, 1f)
        // The window, offset at the run's start to what was shown, the offset gone by the run's end: without a reversal
        // the offset is zero and the windows are exact.
        val v = window(track, opening, p) + (begun[i] - window(track, opening, startAt)) * left
        shown[i] = v
        return v
    }

    /**
     * The container in the screen's layer at [p]: the pill at 0, the whole layer at 1. It widens ahead of growing tall,
     * so it never passes through a thick square on its way out of the pill.
     */
    fun rect(p: Float): Rect {
        val f = from.translate(-origin)
        val w = WidthEasing.transform((p * 1.15f).coerceAtMost(1f))
        val h = HeightEasing.transform(p)
        return Rect(lerp(f.left, 0f, w), lerp(f.top, 0f, h), lerp(f.right, area.width, w), lerp(f.bottom, area.height, h))
    }

    /** The corners: the pill's round ends kept until late, then the display's own ([end]). */
    fun corner(p: Float, end: Float): Float = lerp(end, from.height / 2f, 1f - p * p)

    /** The screen rides the container's top, scaled to its width, so neither its header nor its sides are cut. */
    fun contentScale(r: Rect): Float = if (area.width > 0f) (r.width / area.width).coerceIn(0.82f, 1f) else 1f

    /** What the transform moves besides the container. */
    enum class Track { Alpha, Face }

    companion object {
        /**
         * Opening, the screen fades in once the container is nearly as wide as the screen; closing, it fades over half
         * the way, so the shrinking container is never an empty plate. The pill's label goes and comes at the small end.
         */
        fun window(track: Track, open: Boolean, p: Float): Float = when (track) {
            Track.Alpha -> if (open) ramp(p, 0.35f, 0.85f) else ramp(p, 0.50f, 1f)
            Track.Face -> 1f - if (open) ramp(p, 0f, 0.28f) else ramp(p, 0f, 0.40f)
        }

        /** The flying container's shadow, 0 to 1: highest halfway, none at either end. */
        fun lift(p: Float) = 4f * p * (1f - p)

        /** How far the dock has gone, 0 to 1: it leaves by 0.55 of the way. */
        fun dockAway(p: Float) = ramp(p, 0f, 0.55f)

        fun ramp(p: Float, from: Float, to: Float) = ((p - from) / (to - from)).coerceIn(0f, 1f)
    }
}

/** The container's outline at a rect inside its layer; a new one per frame, since a layer compares shapes by value. */
internal data class MorphShape(val rect: Rect, val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}

internal val LocalPillMorph = staticCompositionLocalOf<PillMorph?> { null }

private val MorphEasing = CubicBezierEasing(0.18f, 0.95f, 0.26f, 1f)
// The specification's alternative: FastOutSlowInEasing over 1.15 × progress lags the height until 0.3 of the way.
private val WidthEasing = CubicBezierEasing(0.15f, 0.95f, 0.25f, 1f)
private val HeightEasing = CubicBezierEasing(0.32f, 0f, 0.15f, 1f)
/** Half as long again as the specification's 380 and 330 ms (the owner, 29.11). */
internal val MorphOpen = tween<Float>(570, easing = MorphEasing)
internal val MorphClose = tween<Float>(495, easing = MorphEasing)
/** Home coming back to stand as under any screen when the system's Back takes over. */
internal val MorphHandOff = tween<Float>(200)

/** The screen scales about its top centre, which rides the container's top. */
internal val MorphContentOrigin = TransformOrigin(0.5f, 0f)
/** The flying container's highest shadow. */
internal val MorphLift = 16.dp
/** The dock's drop while it fades. */
internal val MorphDockDrop = 80.dp
/** Home's shrink under the open screen. */
internal const val MorphHomeShrink = 0.08f
internal const val MorphScrimLight = 0.16f
internal const val MorphScrimDark = 0.40f
/** The container's colour goes from the pill's to the screen's by this part of the way. */
internal const val MorphColorBy = 0.55f
