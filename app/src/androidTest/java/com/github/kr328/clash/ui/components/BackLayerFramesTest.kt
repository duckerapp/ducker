package com.github.kr328.clash.ui.components

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The sliding page's motion without a video: Compose's clock is stepped one frame (16 ms) at a time and each frame's
 * position is logged as a row (`adb logcat -s BackLayerFrames`). Draw-phase effects (the scrim) are not in the rows.
 */
class BackLayerFramesTest {
    @get:Rule
    val rule = createComposeRule()

    private var visible by mutableStateOf(false)

    @Test
    fun slideStepsFrameByFrame() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    BackLayer(
                        visible = visible,
                        onBack = { visible = false },
                        frameContent = false,
                        slide = true,
                        backdrop = null,
                        backdropTone = null,
                    ) { Box(Modifier.fillMaxSize().testTag(PAGE)) }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val width = rule.onRoot().fetchSemanticsNode().size.width.toFloat()

        visible = true
        val opening = rows("open", width) { it == 0f }
        assertTrue("starts aside: $opening", opening.filterNotNull().first() > 0f)
        assertMonotonic(opening, rising = false)
        assertEquals(0f, opening.last())

        visible = false
        val closing = rows("close", width) { it == null }
        assertMonotonic(closing.filterNotNull(), rising = true)
    }

    /** Steps frames until [done] holds for the page's left edge (null once the page is gone); returns every frame's. */
    private fun rows(phase: String, width: Float, done: (Float?) -> Boolean): List<Float?> {
        val start = rule.mainClock.currentTime
        val lefts = mutableListOf<Float?>()
        while (true) {
            rule.mainClock.advanceTimeByFrame()
            val left = rule.onAllNodesWithTag(PAGE, useUnmergedTree = true).fetchSemanticsNodes()
                .firstOrNull()?.boundsInRoot?.left
            lefts += left
            val ms = rule.mainClock.currentTime - start
            Log.i(TAG, "$phase frame=${lefts.size} t=${ms}ms left=${left?.let { "%.1f".format(it) }} " +
                "shown=${left?.let { "%.3f".format(1f - it / width) }}")
            if (done(left)) return lefts
            assertTrue("$phase not settled in ${ms} ms", ms <= LIMIT_MS)
        }
    }

    private fun assertMonotonic(lefts: List<Float?>, rising: Boolean) {
        lefts.filterNotNull().zipWithNext().forEach { (a, b) ->
            assertTrue("not monotonic: $lefts", if (rising) b >= a else b <= a)
        }
    }

    private companion object {
        const val TAG = "BackLayerFrames"
        const val PAGE = "page"

        // The 240 ms slide plus a few frames of start-up and removal.
        const val LIMIT_MS = 400L
    }
}
