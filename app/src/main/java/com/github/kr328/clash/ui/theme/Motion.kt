package com.github.kr328.clash.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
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
import kotlin.math.abs
import kotlin.math.roundToInt

private fun <T> airTravelSpring(dampingRatio: Float = Spring.DampingRatioNoBouncy) = spring<T>(
    dampingRatio = dampingRatio,
    stiffness = Spring.StiffnessMediumLow,
)

internal val AirTravelSpring = airTravelSpring<Float>()
internal val AirTravelColorSpring = airTravelSpring<Color>()
internal val AirSizeSpring = airTravelSpring<IntSize>()

private const val AirDockDamping = 0.80f

/**
 * A dock tap's page travel (D-629, D-632): no spring, no ease-in. FlClash's slide, which the owner holds up (30.11:
 * «нравится как на flclash переезжают страницы»): Flutter's `Curves.easeOut` over `kTabScrollDuration`, 300 ms —
 * leaving at full speed and slowing the whole way, so it neither creeps off nor stops dead. Two pages a little longer.
 */
internal fun airPageTravel(pages: Float) = tween<Float>(
    durationMillis = (AirPageMs + AirPageExtraMs * (pages - 1f).coerceIn(0f, 1f)).roundToInt(),
    easing = AirPageEasing,
)

private const val AirPageMs = 300
private const val AirPageExtraMs = 80
private val AirPageEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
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
