package com.github.kr328.clash.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize
import com.github.kr328.clash.ui.components.motionScale
import kotlinx.coroutines.flow.collectLatest
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private fun <T> airTravelSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy) = spring<T>(
    dampingRatio = dampingRatio,
    stiffness = Spring.StiffnessMediumLow,
)

internal val AirTravelSpring = airTravelSpring<Float>()
internal val AirTravelColorSpring = airTravelSpring<Color>()
internal val AirSizeSpring = airTravelSpring<IntSize>()

private const val AirDockDamping = 0.80f

/**
 * A dock tap's page travel (D-629): straight, at one speed, no spring and no ease-in (the owner, 30.11: «тупо прямое
 * перелистывание … без замедлений, ускорений», «чуть длиннее»). The spring went two pages in about 190 ms and crept
 * the rest; an eased curve did not suit either. A dead stop at full speed felt like hitting a wall, so the last
 * stretch brakes to rest (D-632).
 */
internal fun airPageTravel(pages: Float) = tween<Float>(
    durationMillis = (AirPageMs + AirPageExtraMs * (pages - 1f).coerceIn(0f, 1f)).roundToInt(),
    easing = AirPageEasing,
)

private const val AirPageMs = 252
private const val AirPageExtraMs = 108

/** Share of the travel's time spent braking. */
private const val AirPageBrake = 0.45f

/**
 * One speed until the brake, then the speed falls along a half cosine: no jolt where braking starts and a gentle
 * landing at rest.
 */
private val AirPageEasing = Easing { t ->
    val speed = 1f / (1f - AirPageBrake / 2f)
    val cruise = 1f - AirPageBrake
    if (t <= cruise) {
        speed * t
    } else {
        val s = t - cruise
        speed * (cruise + s / 2f + AirPageBrake / (2f * PI.toFloat()) * sin(PI.toFloat() * s / AirPageBrake))
    }
}
internal val AirDockColorSpring = airTravelSpring<Color>(AirDockDamping)

private val AirPressSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMedium,
    visibilityThreshold = 0.001f,
)

@Composable
internal fun airPressScale(interaction: InteractionSource): State<Float> = animateFloatAsState(
    targetValue = if (interaction.collectIsPressedAsState().value) 0.97f else 1f,
    animationSpec = AirPressSpring,
    label = "Air control press",
)

@Composable
internal fun airDockStretch(position: () -> Float, scrolling: () -> Boolean): State<Float> {
    val page = rememberUpdatedState(position)
    val scroll = rememberUpdatedState(scrolling)
    val stretch = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        snapshotFlow { scroll.value() }.collectLatest { moving ->
            if (moving) {
                var previousPosition = page.value()
                var previousFrame = withFrameNanos { it }

                while (scroll.value()) {
                    val frame = withFrameNanos { it }
                    val current = page.value()
                    val elapsed = ((frame - previousFrame) / 1_000_000_000f).coerceAtLeast(0.001f)
                    val speed = abs(current - previousPosition) / elapsed
                    val target = (speed / 7f).coerceIn(0f, 1f)
                    // Sample only during pager motion. The indicator reads this state in its layer.
                    val weight = elapsed / (elapsed + 0.030f)
                    stretch.floatValue = if (coroutineContext.motionScale == 0f) 0f
                    else stretch.floatValue + (target - stretch.floatValue) * weight
                    previousFrame = frame
                    previousPosition = current
                }
            } else if (stretch.floatValue != 0f) {
                animate(stretch.floatValue, 0f, animationSpec = AirTravelSpring) { value, _ ->
                    stretch.floatValue = value
                }
            }
        }
    }

    return stretch
}
