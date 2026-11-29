package com.github.kr328.clash.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.github.kr328.clash.ui.components.PillMorph.Track
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** «Возможности» from Home's pill: exact windows on a plain run, no jump on a reversal. */
class PillMorphTest {
    private fun near(expected: Float, actual: Float) = assertEquals(expected, actual, 1e-4f)

    @Test
    fun `plain runs keep their windows`() = runBlocking {
        val morph = PillMorph(0f)
        morph.start(open = true, fresh = false)
        near(1f, morph.value(Track.Face, 0f))
        near(0f, morph.value(Track.Face, 0.28f))
        near(0f, morph.value(Track.Alpha, 0.35f))
        near(1f, morph.value(Track.Alpha, 0.85f))

        morph.progress.snapTo(1f)
        morph.start(open = false, fresh = false)
        near(1f, morph.value(Track.Alpha, 1f))
        near(0f, morph.value(Track.Alpha, 0.50f))
        near(0f, morph.value(Track.Face, 0.40f))
        near(1f, morph.value(Track.Face, 0f))
    }

    @Test
    fun `a reversal continues from what was shown`() = runBlocking {
        val morph = PillMorph(1f)
        morph.start(open = false, fresh = false)
        // Closing at 0.6 shows the screen at 0.2; the open window alone would show it at 0.5.
        near(0.2f, morph.value(Track.Alpha, 0.6f))
        morph.progress.snapTo(0.6f)
        morph.start(open = true, fresh = false)
        near(0.2f, morph.value(Track.Alpha, 0.6f))
        near(1f, morph.value(Track.Alpha, 1f))
    }

    @Test
    fun `the container runs from the pill to the layer, lifted only in flight`() {
        val morph = PillMorph(0f)
        morph.from = Rect(100f, 900f, 300f, 980f)
        morph.origin = Offset(0f, 20f)
        morph.area = Size(1080f, 2400f)
        assertEquals(Rect(100f, 880f, 300f, 960f), morph.rect(0f))
        assertEquals(Rect(0f, 0f, 1080f, 2400f), morph.rect(1f))
        near(40f, morph.corner(0f, 90f))
        near(90f, morph.corner(1f, 90f))
        // Wider than tall early on: no thick square.
        val early = morph.rect(0.2f)
        assert((early.width - 200f) / 880f > (early.height - 80f) / 2320f)
        near(0f, PillMorph.lift(0f))
        near(1f, PillMorph.lift(0.5f))
        near(0f, PillMorph.lift(1f))
    }
}
