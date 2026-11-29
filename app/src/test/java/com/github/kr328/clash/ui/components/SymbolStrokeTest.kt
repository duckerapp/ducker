package com.github.kr328.clash.ui.components

import kotlin.test.Test
import kotlin.test.assertTrue

/** Air symbols: [AirIconStroke] from [AirIconFullSize] up, the same proportions below it (D-611). */
class SymbolStrokeTest {
    @Test
    fun `every size draws its stroke within a tenth of a dp`() {
        val full = AirIconFullSize.value
        for (size in listOf(12f, 14f, 15f, 16f, 18f, 20f, 22f, 24f)) {
            val target = AirIconStroke.value * minOf(1f, size / full)
            val (index, widen) = symbolStroke(AirIconStroke.value * 960f / maxOf(size, full))
            val dp = (floatArrayOf(68.14f, 79.22f, 94f)[index] + widen) * size / 960f
            assertTrue(dp >= target - 1e-3f && dp <= target + 0.1f, "$size dp draws $dp dp, not $target")
        }
    }
}
