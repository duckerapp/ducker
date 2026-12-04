package com.github.kr328.clash.ui.proxy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ProxySearchTest {
    private val byName = NodeState("Vless Tokyo", "Shadowsocks", 80)
    private val byType = NodeState("Oslo", "Vless", 90)
    private val other = NodeState("Paris", "Trojan", 100)
    private val main = ProxyGroupState("Main", byName.name, "", listOf(byName, other, byType))
    private val video = ProxyGroupState("Video", byType.name, "", listOf(byType))

    @Test
    fun `live delays retain unaffected matches and resolve changed rows from the new snapshot`() {
        val search = ProxySearch("vless")
        val groups = listOf(main, video)
        val before = search.matchingGroups(groups)
        assertEquals(listOf(byName, byType), before.first().proxies)

        val hiddenChange = overlay(groups, mapOf(other.name to 120))
        assertSame(before, search.matchingGroups(hiddenChange))

        val visibleChange = overlay(hiddenChange, mapOf(byName.name to 110))
        val after = search.matchingGroups(visibleChange)
        assertSame(visibleChange.first().proxies.first(), after.first().proxies.first())
        assertEquals(110, after.first().proxies.first().delay)
        assertSame(before.first().proxies.last(), after.first().proxies.last())
        assertSame(before.last(), after.last())
    }

    @Test
    fun `changed groups and queries use the current membership and order`() {
        val search = ProxySearch("vless")
        search.matchingGroups(listOf(main, video))

        val revised = main.copy(now = byType.name, proxies = listOf(byType, byName, other))
        val extra = ProxyGroupState("Extra", other.name, "", listOf(other))
        val groups = listOf(extra, revised)

        val matches = search.matchingGroups(groups)
        assertEquals(listOf("Main"), matches.map { it.name })
        assertEquals(listOf(byType, byName), matches.single().proxies)
        assertEquals(byType.name, matches.single().now)

        val paris = ProxySearch(" Paris ").matchingGroups(groups)
        assertEquals(listOf("Extra", "Main"), paris.map { it.name })
        assertEquals(listOf(listOf(other), listOf(other)), paris.map { it.proxies })
    }

    @Test
    fun `blank search returns the original groups and includes empty groups`() {
        val groups = listOf(main, video.copy(proxies = emptyList()))

        assertSame(groups, ProxySearch(" \t ").matchingGroups(groups))
    }
}
