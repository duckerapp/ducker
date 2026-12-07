package com.github.kr328.clash.service.clash.module

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Events that came during a load are answered by one load ([needsLoad]). */
class ConfigurationModuleTest {
    private val a = UUID.randomUUID()
    private val b = UUID.randomUUID()
    private val c = UUID.randomUUID()

    @Test
    fun `picks of B and C during a load are one load of C`() {
        assertTrue(needsLoad(current = c, loaded = a, changed = listOf(b, c)))
        // Once C is in, news of the others does not load it again.
        assertFalse(needsLoad(current = c, loaded = c, changed = listOf(b, a)))
    }

    @Test
    fun `an update or an edit of the loaded subscription among other events still reloads it`() {
        // Its update or its own config edit sends its own event.
        assertTrue(needsLoad(current = a, loaded = a, changed = listOf(b, a)))
        // A change of settings, rules or the edited config of the active one is an event without a subscription.
        assertTrue(needsLoad(current = a, loaded = a, changed = listOf(b, null)))
        assertTrue(needsLoad(current = a, loaded = a, changed = listOf(null)))
    }

    @Test
    fun `the first load and a refused switch load the selection`() {
        assertTrue(needsLoad(current = a, loaded = null, changed = listOf(b)))
        assertTrue(needsLoad(current = b, loaded = a, changed = listOf(c)))
    }
}
