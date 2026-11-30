package com.github.kr328.clash.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.github.kr328.clash.ui.settings.SettingsStore
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Air's palettes (D-634): grays take the hue, everything with a hue of its own keeps it. */
class AirTintTest {
    private val sage = checkNotNull(airTint(SettingsStore.PALETTE_SAGE))

    private fun chroma(color: Color) = color.convert(ColorSpaces.Oklab).let { hypot(it.green, it.blue) }
    private fun hue(color: Color) = color.convert(ColorSpaces.Oklab).let {
        (Math.toDegrees(atan2(it.blue, it.green).toDouble()) + 360) % 360
    }

    @Test
    fun `a mid gray takes the palette's hue at about its chroma and keeps its lightness`() {
        val gray = Color(0xFF6B6B6B)
        val tinted = sage(gray)
        assertTrue(abs(chroma(tinted) - sage.chroma) < 0.003f, "chroma ${chroma(tinted)}")
        assertTrue(abs(hue(tinted) - sage.hue) < 12, "hue ${hue(tinted)}")
        val l = { c: Color -> c.convert(ColorSpaces.Oklab).red }
        assertTrue(abs(l(tinted) - l(gray)) < 0.005f)
    }

    @Test
    fun `black, white, the running green and the failure red stay as they are`() {
        assertEquals(Color.Black, sage(Color.Black))
        assertEquals(AirPositive, sage(AirPositive))
        assertEquals(Color(0xFF9B3934), sage(Color(0xFF9B3934)))
    }

    @Test
    fun `white takes a faint hue, just under white`() {
        val white = sage(Color.White)
        assertTrue(white != Color.White)
        assertTrue(chroma(white) in 0.002f..0.006f, "chroma ${chroma(white)}")
        assertTrue(white.convert(ColorSpaces.Oklab).red > 0.99f)
    }

    @Test
    fun `every tinted palette has one strength`() {
        val strengths = SettingsStore.PALETTES.mapNotNull { airTint(it)?.chroma }.toSet()
        assertEquals(setOf(0.012f), strengths)
    }

    @Test
    fun `tinting twice changes nothing more`() {
        val once = sage(Color(0xFF262626))
        assertEquals(once, sage(once))
    }

    @Test
    fun `neutral has no tint and keeps the accepted grays`() {
        assertNull(airTint(SettingsStore.PALETTE_NEUTRAL))
        assertEquals(airPalette(false, oled = false), airPalette(false, oled = false, tint = null))
    }

    @Test
    fun `Chocolate takes Sand's place in the row, at a chocolate hue`() {
        assertEquals(SettingsStore.PALETTE_CHOCOLATE, SettingsStore.PALETTES[1])
        assertEquals(50f, checkNotNull(airTint(SettingsStore.PALETTE_CHOCOLATE)).hue)
    }

    @Test
    fun `text takes the palette's hue too, faintly`() {
        val chocolate = checkNotNull(airTint(SettingsStore.PALETTE_CHOCOLATE))
        for (dark in listOf(false, true)) {
            val scheme = airPalette(dark, oled = false, tint = chocolate).scheme
            for (ink in listOf(scheme.onSurface, scheme.onBackground, scheme.onSurfaceVariant)) {
                val c = chroma(ink)
                println("dark=$dark ink=${Integer.toHexString(ink.toArgb())} chroma=$c hue=${hue(ink)}")
                assertTrue(c > 0.003f, "dark=$dark ink chroma $c")
            }
        }
    }

    @Test
    fun `a tinted palette keeps OLED black and its green`() {
        val oled = airPalette(dark = true, oled = true, tint = sage)
        assertEquals(Color.Black, oled.scheme.background)
        assertEquals(AirPositive, oled.positive)
        assertTrue(chroma(oled.scheme.surfaceContainer) > 0.002f)
    }
}
