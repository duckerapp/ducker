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

    @Test
    fun `decide probes mux only when current stays the same and transitions validated false to true`() {
        // Same network handle: false -> true triggers forced probe.
        val recovered = decide(
            networks = mapOf("w" to wifi.copy(validated = true)),
            current = "w",
            dnsFor = "w",
            published = wifiDns,
            now = 10_000,
            settling = false,
            currentValidated = false,
        )
        assertEquals(Move.Stay, recovered.move)
        assertTrue(recovered.probeMux)

        // true -> true, null -> true, true -> false, false -> false: no forced probe.
        assertFalse(
            decide(mapOf("w" to wifi.copy(validated = true)), "w", "w", wifiDns, 10_000, false, currentValidated = true).probeMux
        )
        assertFalse(
            decide(mapOf("w" to wifi.copy(validated = true)), "w", "w", wifiDns, 10_000, false, currentValidated = null).probeMux
        )
        assertFalse(
            decide(mapOf("w" to wifi.copy(validated = false)), "w", "w", wifiDns, 10_000, false, currentValidated = true).probeMux
        )
        assertFalse(
            decide(mapOf("w" to wifi.copy(validated = false)), "w", "w", wifiDns, 10_000, false, currentValidated = false).probeMux
        )

        // Switching to a different network resets mux instead of probing.
        val switched = decide(
            networks = mapOf("m" to mobile.copy(validated = false), "w" to wifi.copy(validated = true)),
            current = "m",
            dnsFor = "m",
            published = mobileDns,
            now = 10_000,
            settling = false,
            currentValidated = false,
        )
        assertEquals(Move.Switch, switched.move)
        assertEquals("w", switched.current)
        assertFalse(switched.probeMux)

        // First network or no network never triggers probeMux.
        assertFalse(
            decide(mapOf("w" to wifi.copy(validated = true)), null, null, emptyList(), 10_000, false, currentValidated = false).probeMux
        )
        assertFalse(
            decide(emptyMap<String, NetSeen>(), null, null, emptyList(), 10_000, false, currentValidated = false).probeMux
        )
    }

    @Test
    fun `queue state probes mux on multi-burst current false to true recovery and ignores true to true`() {
        val state = NetworkQueueState<String>(singleBestNetwork = false)
        var published = emptyList<String>()

        fun step(now: Long, settling: Boolean = false): Decision<String> {
            val d = state.reconcile(published, now, settling)
            d.dnsNow?.let { published = it }
            return d
        }

        // Initial Wi-Fi appears validated: Move.First, no probe.
        state.onAvailable("w")
        state.onCaps("w", rank = 0, validated = true)
        state.onLink("w", wifiDns)
        val first = step(2_000)
        assertEquals(Move.First, first.move)
        assertFalse(first.probeMux)

        // Repeated validated=true callback (e.g. signal/bandwidth update): no probe.
        state.onCaps("w", rank = 0, validated = true)
        val sameTrue = step(3_000)
        assertEquals(Move.Stay, sameTrue.move)
        assertFalse(sameTrue.probeMux)

        // Wi-Fi loses validation: no probe.
        state.onCaps("w", rank = 0, validated = false)
        val lostVal = step(4_000)
        assertEquals(Move.Stay, lostVal.move)
        assertFalse(lostVal.probeMux)

        // DNS update while still unvalidated: no probe, remembers current is still unvalidated.
        state.onLink("w", listOf("192.168.1.2:53"))
        val dnsWhileUnval = step(5_000)
        assertEquals(Move.Stay, dnsWhileUnval.move)
        assertFalse(dnsWhileUnval.probeMux)

        // Wi-Fi recovers validation false -> true on same handle: forced probe fires once.
        state.onCaps("w", rank = 0, validated = true)
        val recovered = step(6_000)
        assertEquals(Move.Stay, recovered.move)
        assertEquals("w", recovered.current)
        assertTrue(recovered.probeMux)

        // Next true -> true callback does not re-probe.
        state.onCaps("w", rank = 0, validated = true)
        assertFalse(step(7_000).probeMux)
    }

    @Test
    fun `queue state detects single-burst validated flap only when burst ends validated`() {
        val state = NetworkQueueState<String>(singleBestNetwork = true)

        state.onAvailable("w")
        state.onCaps("w", rank = 0, validated = true)
        assertFalse(state.reconcile(emptyList(), now = 2_000, settling = false).probeMux)

        // Within one drained burst: true -> false -> true on current triggers probeMux.
        state.onCaps("w", rank = 0, validated = false)
        state.onCaps("w", rank = 0, validated = true)
        val flapRecovered = state.reconcile(emptyList(), now = 3_000, settling = false)
        assertEquals(Move.Stay, flapRecovered.move)
        assertTrue(flapRecovered.probeMux)

        // Within one drained burst: true -> false -> true -> false ends unvalidated, so no probe.
        state.onCaps("w", rank = 0, validated = false)
        state.onCaps("w", rank = 0, validated = true)
        state.onCaps("w", rank = 0, validated = false)
        assertFalse(state.reconcile(emptyList(), now = 4_000, settling = false).probeMux)

        // Next burst recovering to true still fires probeMux.
        state.onCaps("w", rank = 0, validated = true)
        assertTrue(state.reconcile(emptyList(), now = 5_000, settling = false).probeMux)
    }

    @Test
    fun `queue state ignores non-current validation recovery and Android 12+ null to true discovery`() {
        // Multi-network (API < 31): non-current mobile recovering false -> true while Wi-Fi is current.
        val multi = NetworkQueueState<String>(singleBestNetwork = false)
        multi.onAvailable("w")
        multi.onCaps("w", rank = 0, validated = true)
        multi.onAvailable("m")
        multi.onCaps("m", rank = 4, validated = false)
        assertFalse(multi.reconcile(emptyList(), now = 2_000, settling = false).probeMux)

        multi.onCaps("m", rank = 4, validated = true)
        val nonCurrentRecovered = multi.reconcile(emptyList(), now = 3_000, settling = false)
        assertEquals(Move.Stay, nonCurrentRecovered.move)
        assertEquals("w", nonCurrentRecovered.current)
        assertFalse(nonCurrentRecovered.probeMux)

        // Multi-network: better waiting Wi-Fi recovers false -> true -> switches (resetMux, not probeMux).
        val waitSwitch = NetworkQueueState<String>(singleBestNetwork = false)
        waitSwitch.onAvailable("m")
        waitSwitch.onCaps("m", rank = 4, validated = true)
        waitSwitch.reconcile(emptyList(), now = 2_000, settling = false)
        waitSwitch.onAvailable("w")
        waitSwitch.onCaps("w", rank = 0, validated = false)
        assertEquals(Move.Wait, waitSwitch.reconcile(emptyList(), now = 3_000, settling = false).move)
        waitSwitch.onCaps("w", rank = 0, validated = true)
        val switched = waitSwitch.reconcile(emptyList(), now = 4_000, settling = false)
        assertEquals(Move.Switch, switched.move)
        assertEquals("w", switched.current)
        assertFalse(switched.probeMux)

        // Android 12+ (singleBestNetwork = true): onAvailable before Caps leaves validated=null;
        // initial null -> true must NOT probe, whereas null -> false -> true MUST probe.
        val s12 = NetworkQueueState<String>(singleBestNetwork = true)
        s12.onAvailable("m")
        s12.onCaps("m", rank = 4, validated = true)
        s12.reconcile(emptyList(), now = 2_000, settling = false)

        // Switch to w1 before Caps arrives (validated = null), then Caps(true): null -> true = no probe.
        s12.onAvailable("w1")
        assertEquals(Move.Switch, s12.reconcile(emptyList(), now = 3_000, settling = false).move)
        s12.onCaps("w1", rank = 0, validated = true)
        val nullToTrue = s12.reconcile(emptyList(), now = 3_100, settling = false)
        assertEquals(Move.Stay, nullToTrue.move)
        assertFalse(nullToTrue.probeMux)

        // Switch to w2 before Caps arrives (validated = null), then Caps(false), then Caps(true): probes.
        s12.onAvailable("w2")
        assertEquals(Move.Switch, s12.reconcile(emptyList(), now = 4_000, settling = false).move)
        s12.onCaps("w2", rank = 0, validated = false)
        assertFalse(s12.reconcile(emptyList(), now = 4_100, settling = false).probeMux)
        s12.onCaps("w2", rank = 0, validated = true)
        assertTrue(s12.reconcile(emptyList(), now = 4_200, settling = false).probeMux)

        // Losing an unvalidated current network and getting a new validated network does not probe.
        s12.onCaps("w2", rank = 0, validated = false)
        s12.reconcile(emptyList(), now = 5_000, settling = false)
        s12.onLost("w2")
        val lost = s12.reconcile(emptyList(), now = 6_000, settling = false)
        assertEquals(Move.Switch, lost.move)
        assertNull(lost.current)
        assertFalse(lost.probeMux)
        s12.onAvailable("m2")
        s12.onCaps("m2", rank = 4, validated = true)
        val reborn = s12.reconcile(emptyList(), now = 7_000, settling = false)
        assertEquals(Move.First, reborn.move)
        assertFalse(reborn.probeMux)
    }
}
