package com.github.kr328.clash.ui.logs

import com.github.kr328.clash.core.model.LogMessage
import com.github.kr328.clash.core.model.LogMessage.Level
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class LogsStateTest {
    private fun line(index: Int, level: Level = Level.Info) = LogMessage(level, "$index", Date(0L))

    @Test
    fun `the buffer caps the batch and indexes retained alerts`() {
        val batch = List(2002) { index ->
            line(index, if (index == 1 || index == 2) Level.Warning else if (index == 2001) Level.Error else Level.Info)
        }
        val state = LogsState(streaming = true).append(listOf(line(-1))).append(batch)

        assertEquals(batch.drop(2), state.lines)
        assertEquals(3L, state.first)
        assertArrayEquals(intArrayOf(0, 1999), state.alertIndices)

        val cleared = state.withoutLines().append(listOf(line(2002)))
        assertArrayEquals(intArrayOf(), cleared.alertIndices)
        assertEquals(2003L, cleared.lastRowKey(errorsOnly = false))
    }

    @Test
    fun `following errors keeps the same key as the buffer rolls past an earlier warning`() {
        val lines = List(2000) { index ->
            line(index, if (index == 0) Level.Warning else if (index == 1999) Level.Error else Level.Info)
        }
        val initial = LogsState().append(lines)
        val rolled = initial.append(listOf(line(2000)))

        assertArrayEquals(intArrayOf(1998), rolled.alertIndices)
        assertEquals(1999L, initial.lastRowKey(errorsOnly = true))
        assertEquals(1999L, rolled.lastRowKey(errorsOnly = true))
        assertEquals(2000L, rolled.lastRowKey(errorsOnly = false))
        assertEquals(2001L, rolled.append(listOf(line(2001, Level.Warning))).lastRowKey(errorsOnly = true))
        assertNull(rolled.withoutLines().lastRowKey(errorsOnly = true))
    }
}
