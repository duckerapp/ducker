package com.github.kr328.clash.service.clash.module

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The network queue's decision (D-676 «Wave 2 plan», 2c, variant А). */
class NetworkObserveModuleTest {
    private val wifiDns = listOf("192.168.1.1:53")
    private val mobileDns = listOf("10.0.0.1:53")
    private val mobile = NetSeen(rank = 4, validated = true, dns = mobileDns)
    private val wifi = NetSeen(rank = 0, validated = false, dns = wifiDns)

    private fun pick(
        networks: Map<String, NetSeen>,
        current: String?,
        dnsFor: String? = current,
        published: List<String> = mobileDns,
        now: Long = 10_000,
        settling: Boolean = false,
    ): Decision<String> = decide(networks, current, dnsFor, published, now, settling)

    @Test
    fun `a better network waits for validation while the current one is validated, with its DNS only stored`() {
        val waiting = pick(mapOf("m" to mobile, "w" to wifi), "m")
        assertEquals(Move.Wait, waiting.move)
        assertEquals("m", waiting.current)
        assertEquals("w", waiting.best)
        assertNull(waiting.dnsNow)
        assertFalse(waiting.coalesceDns)

        val validated = pick(mapOf("m" to mobile, "w" to wifi.copy(validated = true)), "m")
        assertEquals(Move.Switch, validated.move)
        assertEquals("w", validated.current)
        assertEquals(wifiDns, validated.dnsNow)
    }

    @Test
    fun `a lost, unvalidated or lingering current network gives way at once`() {
        val lost = pick(mapOf("w" to wifi), "m")
        assertEquals(Move.Switch, lost.move)
        assertEquals("w", lost.current)
        assertEquals(wifiDns, lost.dnsNow)

        assertEquals(Move.Switch, pick(mapOf("m" to mobile.copy(validated = false), "w" to wifi), "m").move)
        assertEquals(Move.Switch, pick(mapOf("m" to mobile.copy(validated = null), "w" to wifi), "m").move)

        // Android already routes through another network; the penalty ends with the linger.
        val lingering = mapOf("w" to wifi.copy(validated = true, losingUntil = 20_000), "m" to mobile)
        assertEquals("m", pick(lingering, "w", published = wifiDns).current)
        assertEquals(Move.Stay, pick(lingering, "w", published = wifiDns, now = 30_000).move)
    }

    @Test
    fun `the first network after none is taken at once, quietly while settling`() {
        val first = pick(mapOf("m" to mobile), null, published = emptyList())
        assertEquals(Move.First, first.move)
        assertEquals(mobileDns, first.dnsNow)

        assertEquals(Move.Settle, pick(mapOf("m" to mobile), null, settling = true).move)
        // The gate holds while settling too: Android routes over the validated network.
        assertEquals(Move.Wait, pick(mapOf("m" to mobile, "w" to wifi), "m", settling = true).move)
    }

    @Test
    fun `losing every network publishes an empty list`() {
        val none = pick(emptyMap(), "m")
        assertEquals(Move.Switch, none.move)
        assertNull(none.current)
        assertEquals(emptyList(), none.dnsNow)
        assertEquals(Move.Stay, pick(emptyMap<String, NetSeen>(), null, published = emptyList()).move)
    }

    @Test
    fun `a DNS-only change of the current network is coalesced, a late first list goes out at once`() {
        val changed = pick(mapOf("m" to mobile.copy(dns = listOf("10.0.0.2:53"))), "m")
        assertEquals(Move.Stay, changed.move)
        assertNull(changed.dnsNow)
        assertTrue(changed.coalesceDns)
        assertFalse(pick(mapOf("m" to mobile), "m").coalesceDns)

        // Switched before the link properties came: the old list stays until the new one is known.
        val unknown = pick(mapOf("w" to wifi.copy(validated = true, dns = null)), "m")
        assertEquals(Move.Switch, unknown.move)
        assertNull(unknown.dnsNow)
        val late = pick(mapOf("w" to wifi.copy(validated = true)), "w", dnsFor = "m")
        assertEquals(Move.Stay, late.move)
        assertEquals(wifiDns, late.dnsNow)
        // A confirmed empty list is this network's (D-648).
        assertEquals(emptyList(), pick(mapOf("w" to wifi.copy(validated = true, dns = emptyList())), "w", dnsFor = "m").dnsNow)
    }

    @Test
    fun `Android's own choice is taken at once, its first DNS list in a later burst too`() {
        // Android 12+: only the chosen network is left, often before its validation and its link properties.
        val chosen = pick(mapOf("w" to wifi.copy(dns = null)), "m")
        assertEquals(Move.Switch, chosen.move)
        assertEquals("w", chosen.current)
        assertNull(chosen.dnsNow)
        val firstDns = pick(mapOf("w" to wifi), "w", dnsFor = "m")
        assertEquals(wifiDns, firstDns.dnsNow)
        assertFalse(firstDns.coalesceDns)
    }

    @Test
    fun `a tie keeps the current network`() {
        val other = mobile.copy(dns = listOf("10.0.0.9:53"))
        assertEquals(Move.Stay, pick(mapOf("a" to other, "m" to mobile), "m").move)
    }
}
