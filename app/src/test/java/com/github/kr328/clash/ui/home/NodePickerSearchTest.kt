package com.github.kr328.clash.ui.home

import com.github.kr328.clash.ui.proxy.NodeState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertSame
import org.junit.Test

class NodePickerSearchTest {
    private val byName = NodeState("Vless Tokyo", "Shadowsocks", 80)
    private val byType = NodeState("Oslo", "Vless", 90)
    private val other = NodeState("Paris", "Trojan", 100)

    @Test
    fun `delay updates reuse the match positions and expose the new rows`() {
        val search = NodePickerSearch("vless")
        val positions = search.matchingPositions(listOf(byName, other, byType))
        assertArrayEquals(intArrayOf(0, 2), positions)

        val later = listOf(byName.copy(delay = 120), other.copy(delay = 40), byType)
        val updated = search.matchingPositions(later)
        assertSame(positions, updated)
        assertSame(later[0], later[updated.first()])
    }

    @Test
    fun `changes to order or searchable data recalculate the matches`() {
        val search = NodePickerSearch("vless")
        search.matchingPositions(listOf(byName, other, byType))

        assertArrayEquals(intArrayOf(0, 1), search.matchingPositions(listOf(byType, byName, other)))
        assertArrayEquals(intArrayOf(1), search.matchingPositions(listOf(byType.copy(type = "Trojan"), byName, other)))
    }
}
