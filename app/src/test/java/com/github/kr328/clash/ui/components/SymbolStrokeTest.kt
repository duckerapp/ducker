package com.github.kr328.clash.ui.components

import kotlin.test.Test
import kotlin.test.assertTrue

/** Air symbols keep one stroke, [AirIconStroke], at their real sizes (D-611). */
class SymbolStrokeTest {
    @Test
    fun `every size draws the stroke within a tenth of a dp`() {
        val target = AirIconStroke.value
        for (size in listOf(12f, 14f, 15f, 16f, 18f, 20f, 22f, 24f)) {
            val (index, widen) = symbolStroke(target * 960f / size)
            val dp = (floatArrayOf(68.14f, 79.22f, 94f)[index] + widen) * size / 960f
            assertTrue(dp >= target - 1e-3f && dp <= target + 0.1f, "$size dp draws $dp dp")
        }
    }
}
