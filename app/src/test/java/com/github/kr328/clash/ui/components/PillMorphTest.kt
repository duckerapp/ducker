package com.github.kr328.clash.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** «Возможности» from Home's pill: exact fade windows on a plain run, no jump on a reversal. */
class PillMorphTest {
    private fun near(expected: Float, actual: Float) = assertEquals(expected, actual, 1e-4f)

    @Test
    fun `plain runs keep their windows`() = runBlocking {
        val morph = PillMorph(0f)
        morph.start(open = true, fresh = true)
        near(1f, morph.face(0f))
        near(0f, morph.face(0.24f))
        near(0f, morph.content(0.22f))
        near(1f, morph.content(0.72f))

        morph.progress.snapTo(1f)
        morph.contentShown = 1f
        morph.faceShown = 0f
        morph.start(open = false, fresh = false)
        near(1f, morph.content(1f))
        near(0f, morph.content(0.65f))
        near(0f, morph.face(0.28f))
        near(1f, morph.face(0f))
    }

    @Test
    fun `a reversal continues from what was shown`() = runBlocking {
        val morph = PillMorph(0.5f)
        // Closing at 0.5 shows neither the screen nor the label; the open windows alone would show the screen at 0.56.
        morph.contentShown = 0f
        morph.faceShown = 0f
        morph.start(open = true, fresh = false)
        near(0f, morph.content(0.5f))
        near(0f, morph.face(0.5f))
        near(1f, morph.content(1f))
    }

    @Test
    fun `the container runs from the pill to the layer`() {
        val morph = PillMorph(0f)
        morph.from = Rect(100f, 900f, 300f, 980f)
        morph.origin = Offset(0f, 20f)
        morph.area = Size(1080f, 2400f)
        assertEquals(Rect(100f, 880f, 300f, 960f), morph.rect(0f))
        assertEquals(Rect(0f, 0f, 1080f, 2400f), morph.rect(1f))
    }
}
