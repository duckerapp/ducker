package com.github.kr328.clash.ui.subscriptions

import com.github.kr328.clash.service.remote.NativeFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NativeFileTest {
    @Test
    fun `native section headers decide file format`() {
        assertTrue(isWireGuardFile("# comment\r\n\r\n [iNtErFaCe] # note\r\nPrivateKey = synthetic"))
        assertTrue(isWireGuardFile("[Peer]\nPublicKey = synthetic"))
        assertFalse(isWireGuardFile("note: |\n  [Interface]\nproxies: []\n"))
        assertFalse(isWireGuardFile("# [Interface]\nss://synthetic"))
        assertFalse(isWireGuardFile("[Interface, Peer]\n"))
    }

    @Test
    fun `OpenVPN files are told from YAML and links`() {
        assertEquals(NativeFile.WireGuard, nativeFile("[Interface]\nPrivateKey = synthetic"))
        assertEquals(NativeFile.OpenVPN, nativeFile("# generated\r\nclient\r\ndev tun\r\nremote vpn.invalid 1194\r\n"))
        assertEquals(NativeFile.OpenVPN, nativeFile("; comment\ndev tun\nremote vpn.invalid 1194\n"))
        assertEquals(NativeFile.OpenVPN, nativeFile("tls-client\npull\ndev tun\n"))
        // A server file goes to the converter, which says what it is.
        assertEquals(NativeFile.OpenVPN, nativeFile("port 1194\ndev tun\nserver 10.8.0.0 255.255.255.0\n"))
        assertNull(nativeFile("proxies:\n  - name: a\n    type: openvpn\n    dev: tun\nclient-fingerprint: chrome\n"))
        assertNull(nativeFile("proxy-providers: {}\nnote: |\n  client\n  remote vpn.invalid 1194\n"))
        assertNull(nativeFile("vless://synthetic@vpn.invalid:443\ntrojan://synthetic@vpn.invalid:443\n"))
        assertNull(nativeFile("dmxlc3M6Ly9zeW50aGV0aWM="))
        assertNull(nativeFile("device: tun\n"))
    }
}
