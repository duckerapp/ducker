package com.github.kr328.clash.service

import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.core.model.ProxyGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Whether Global mode may stay on the core's built-in `DIRECT` (D-136, D-674). */
class GlobalOffDirectTest {
    private fun node(name: String, type: String) = Proxy(name, name, "", type, 0, false)

    private fun global(now: String) = ProxyGroup(
        "Selector", listOf(node("DIRECT", "Direct"), node("REJECT", "Reject"), node("NL-1", "Vless")), now,
    )

    @Test
    fun `no stored pick moves GLOBAL off DIRECT`() {
        assertEquals("NL-1", globalOffDirectPick(null, global("DIRECT")))
    }

    @Test
    fun `a stored pick of a vanished node does not keep DIRECT`() {
        assertEquals("NL-1", globalOffDirectPick("DE-1", global("DIRECT")))
    }

    @Test
    fun `the person's own DIRECT pick stays`() {
        assertNull(globalOffDirectPick("DIRECT", global("DIRECT")))
    }

    @Test
    fun `a real node is left as it is`() {
        assertNull(globalOffDirectPick(null, global("NL-1")))
        assertNull(globalOffDirectPick("DE-1", global("NL-1")))
    }

    @Test
    fun `without a real node nothing is set`() {
        val bare = ProxyGroup("Selector", listOf(node("DIRECT", "Direct"), node("REJECT", "Reject")), "DIRECT")
        assertNull(globalOffDirectPick(null, bare))
    }
}
