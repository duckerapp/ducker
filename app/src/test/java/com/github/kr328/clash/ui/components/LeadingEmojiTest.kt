package com.github.kr328.clash.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LeadingEmojiTest {
    @Test
    fun splitsTheEmojiFromTheName() {
        assertEquals("🦆" to "Утка в инвизе", leadingEmoji("🦆 Утка в инвизе"))
        assertEquals("🦆" to "Утка", leadingEmoji("  🦆Утка"))
    }

    @Test
    fun keepsWholeClusters() {
        assertEquals("🇩🇪" to "Germany", leadingEmoji("🇩🇪 Germany"))
        assertEquals("👍🏽" to "ok", leadingEmoji("👍🏽 ok"))
        assertEquals("❤️" to "love", leadingEmoji("❤️ love"))
        assertEquals("👨‍👩‍👧" to "family", leadingEmoji("👨‍👩‍👧 family"))
        assertEquals("🏳️‍🌈" to "pride", leadingEmoji("🏳️‍🌈 pride"))
    }

    @Test
    fun leavesOtherNamesAlone() {
        assertNull(leadingEmoji("Утка"))
        assertNull(leadingEmoji("1 Утка"))
        assertNull(leadingEmoji("[VLESS] Germany"))
        assertNull(leadingEmoji("🦆"))
        assertNull(leadingEmoji(""))
    }
}
