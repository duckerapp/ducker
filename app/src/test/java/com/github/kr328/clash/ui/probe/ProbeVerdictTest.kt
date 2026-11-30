package com.github.kr328.clash.ui.probe

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Air's probe verdict and spike marks (D-621), on the owner's two recorded runs. */
class ProbeVerdictTest {
    private fun stats(vararg rounds: Int?) = ProbeStats(
        total = rounds.size,
        delays = rounds.filterNotNull(),
        rounds = rounds.toList(),
    )

    @Test
    fun `an even run is stable`() {
        val run = stats(98, 104, 101, 110, 99, 105, 115, 75, 103, 108)
        assertEquals(ProbeVerdict.Stable, run.verdict())
    }

    @Test
    fun `a jumpy run with every answer is unstable`() {
        val run = stats(101, 110, 220, 120, 95, 250, 105, 307, 115, 240)
        assertEquals(ProbeVerdict.Unstable, run.verdict())
    }

    @Test
    fun `one lost round outweighs everything`() {
        assertEquals(ProbeVerdict.Loss, stats(100, null, 101, 99).verdict())
    }

    @Test
    fun `a spike is half as long again as the median and 30 ms over it`() {
        assertTrue(isSpike(220, median(listOf(100, 104, 220))))
        assertFalse(isSpike(140, 100))
        // Half again over a small median is not yet 30 ms.
        assertFalse(isSpike(40, 20))
        assertFalse(isSpike(500, 0))
    }
}
