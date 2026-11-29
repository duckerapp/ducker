package com.github.kr328.clash.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Air symbols keep one 1.9 dp stroke at their real sizes (D-611). */
class SymbolStrokeTest {
    /** The drawn stroke in dp of a [size] dp symbol. */
    private fun drawn(size: Float): Pair<Int, Float> {
        val (index, widen) = symbolStroke(1.9f * 960f / size)
        val stroke = floatArrayOf(68.14f, 79.22f, 94f)[index] + widen
        return index to stroke * size / 960f
    }

    @Test
    fun `every size draws at least the target and the nearest weight`() {
        // 24 dp takes 600 (1.98 dp), 20 dp takes 700 (1.96 dp); smaller ones take 700 widened to exactly 1.9 dp.
        assertEquals(1, drawn(24f).first)
        assertEquals(2, drawn(20f).first)
        for (size in listOf(12f, 14f, 15f, 16f, 18f, 20f, 22f, 24f)) {
            val (_, dp) = drawn(size)
            assertTrue(dp >= 1.9f - 1e-3f && dp <= 2.0f, "$size dp draws $dp dp")
        }
    }
}
