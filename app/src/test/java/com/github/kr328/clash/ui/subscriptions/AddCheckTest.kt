package com.github.kr328.clash.ui.subscriptions

import com.github.kr328.clash.service.model.Profile
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddCheckTest {
    @Test
    fun `a config without nodes is told from link lists`() {
        assertTrue(isConfigWithoutNodes("mixed-port: 7890\nrules:\n  - MATCH,DIRECT\n"))
        assertTrue(isConfigWithoutNodes("# comment\r\nmode: rule\r\n"))
        assertTrue(isConfigWithoutNodes("dns:\n  enable: true\n"))
        assertFalse(isConfigWithoutNodes("proxies:\n  - name: a\n"))
        assertFalse(isConfigWithoutNodes("vless://synthetic@vpn.invalid:443\nhysteria2://synthetic@vpn.invalid:443\n"))
        assertFalse(isConfigWithoutNodes("dmxlc3M6Ly9zeW50aGV0aWM="))
        assertFalse(isConfigWithoutNodes("  indented: value\n"))
    }

    @Test
    fun `the same link finds the downloaded subscription`() {
        val a = profile(Profile.Type.Url, "https://example.com/sub/a")
        val draft = profile(Profile.Type.Url, "https://example.com/sub/b", imported = false)
        val file = profile(Profile.Type.File, "https://example.com/sub/c")
        val all = listOf(draft, file, a)

        assertEquals(a, all.sameLink("https://example.com/sub/a"))
        assertNull(all.sameLink("https://example.com/sub/b"))
        assertNull(all.sameLink("https://example.com/sub/c"))
        assertNull(all.sameLink("https://example.com/sub/a?x=1"))
    }

    private fun profile(type: Profile.Type, source: String, imported: Boolean = true) = Profile(
        uuid = UUID.randomUUID(), name = "synthetic", type = type, source = source,
        active = false, interval = 0, upload = 0, download = 0, total = 0, expire = 0, updatedAt = 0,
        imported = imported, pending = false,
    )
}
