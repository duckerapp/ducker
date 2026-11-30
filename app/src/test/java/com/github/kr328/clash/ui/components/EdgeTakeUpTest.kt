package com.github.kr328.clash.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EdgeTakeUpTest {
    @Test
    fun takesTheFingersSlackInSmoothly() {
        assertEquals(0f, edgeTakeUp(0f))
        assertEquals(1f, edgeTakeUp(0.1f))
        assertEquals(1f, edgeTakeUp(0.6f))
        // The dead zone's 85 px leap while the progress is still ~0.02: a tenth of it, not all.
        assertTrue(edgeTakeUp(0.02f) < 0.15f)
        val steps = (0..20).map { edgeTakeUp(it / 200f) }
        assertTrue(steps.zipWithNext().all { (a, b) -> b >= a })
    }
}
