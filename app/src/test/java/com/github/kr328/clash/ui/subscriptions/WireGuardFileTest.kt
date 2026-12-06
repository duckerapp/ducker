package com.github.kr328.clash.ui.subscriptions

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WireGuardFileTest {
    @Test
    fun `native section headers decide file format`() {
        assertTrue(isWireGuardFile("# comment\r\n\r\n [iNtErFaCe] # note\r\nPrivateKey = synthetic"))
        assertTrue(isWireGuardFile("[Peer]\nPublicKey = synthetic"))
        assertFalse(isWireGuardFile("note: |\n  [Interface]\nproxies: []\n"))
        assertFalse(isWireGuardFile("# [Interface]\nss://synthetic"))
        assertFalse(isWireGuardFile("[Interface, Peer]\n"))
    }
}
