package com.github.kr328.clash.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import com.github.kr328.clash.ui.theme.AirFloatingSheetShape
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FloatingSheetTest {
    private val scope = object : MeasureScope {
        override val density = 1f
        override val fontScale = 1f
        override val layoutDirection = LayoutDirection.Ltr
    }

    @Test
    fun `outline uses the same radius in compact, keyboard and expanded viewports`() {
        val density = Density(2.75f)
        val corner = CornerRadius(with(density) { 28.dp.toPx() })
        for (direction in LayoutDirection.entries) {
            for (size in listOf(Size(924f, 430f), Size(924f, 215f), Size(990f, 1430f))) {
                val outline = assertIs<Outline.Rounded>(AirFloatingSheetShape.createOutline(size, direction, density))
                val path = outline.roundRect
                assertEquals(corner, path.topLeftCornerRadius)
                assertEquals(corner, path.topRightCornerRadius)
                assertEquals(corner, path.bottomLeftCornerRadius)
                assertEquals(corner, path.bottomRightCornerRadius)
            }
        }
    }

    @Test
    fun `animated navigation padding can be measured inside a scroll body`() {
        val expansion = FloatingSheetExpansion().apply { fraction = 0.5f }
        val modifier = Modifier.floatingSheetBottomInset(expansion, WindowInsets(bottom = 24), WindowInsets(bottom = 0))
        for (height in listOf(Constraints.Infinity, 300)) {
            val result = modifier.measure(Constraints(maxWidth = 320, maxHeight = height)) { constraints ->
                assertEquals(if (height == Constraints.Infinity) height else height - 12, constraints.maxHeight)
                IntSize(320, 160)
            }
            assertEquals(172, result.height)
        }
    }

    @Test
    fun `content and keyboard height changes keep the compact frame floating`() {
        val bars = WindowInsets(bottom = 24)
        for (keyboard in listOf(0, 20, 100, 230, 300, 230, 100, 20, 0)) {
            val modifier = Modifier.floatingSheetFrame(bars, WindowInsets(bottom = keyboard), expansion = null)
            // The viewport has already consumed imePadding and the remaining navigation inset.
            val available = 520 - maxOf(24, keyboard)
            // D-670: the sheet stands max(keyboard + 12, bar) above the screen's edge.
            val gap = maxOf(keyboard + 12, 24) - maxOf(24, keyboard)
            for (preferredHeight in listOf(170, 215, 484, 580)) {
                val result = modifier.measure(Constraints(maxWidth = 360, maxHeight = available)) { constraints ->
                    assertEquals(336, constraints.maxWidth)
                    assertEquals(available - gap, constraints.maxHeight)
                    IntSize(constraints.maxWidth, constraints.constrainHeight(preferredHeight))
                }
                assertEquals(minOf(preferredHeight + gap, available), result.height)
            }
        }
    }

    @Test
    fun `explicit expansion can still attach the frame`() {
        val bars = WindowInsets(bottom = 24)
        val hidden = WindowInsets(bottom = 0)
        val expansion = FloatingSheetExpansion()
        val expandable = Modifier.floatingSheetFrame(bars, hidden, expansion)
        val window = Constraints(maxWidth = 360, maxHeight = 520)
        assertEquals(186, expandable.measure(window) { IntSize(it.maxWidth, 150) }.height)
        expansion.drag(-expansion.rangePx)
        val full = expandable.measure(window) {
            assertEquals(360, it.maxWidth)
            IntSize(360, it.maxHeight)
        }
        assertEquals(520, full.height)
    }

    private fun Modifier.measure(
        window: Constraints,
        content: (Constraints) -> IntSize,
    ): MeasureResult {
        val node = assertNotNull(foldIn<LayoutModifierNode?>(null) { found, element ->
            (element as? ModifierNodeElement<*>)?.create() as? LayoutModifierNode ?: found
        })
        val child = object : Measurable {
            override val parentData: Any? = null
            override fun minIntrinsicWidth(height: Int) = error("Unexpected intrinsic measurement")
            override fun maxIntrinsicWidth(height: Int) = error("Unexpected intrinsic measurement")
            override fun minIntrinsicHeight(width: Int) = error("Unexpected intrinsic measurement")
            override fun maxIntrinsicHeight(width: Int) = error("Unexpected intrinsic measurement")

            override fun measure(constraints: Constraints): Placeable {
                val size = content(constraints)
                return object : Placeable() {
                    init { measuredSize = size }

                    override fun get(alignmentLine: AlignmentLine) = AlignmentLine.Unspecified

                    override fun placeAt(position: IntOffset, zIndex: Float, layerBlock: (GraphicsLayerScope.() -> Unit)?) = Unit
                }
            }
        }
        return with(node) { scope.measure(child, window) }
    }
}
