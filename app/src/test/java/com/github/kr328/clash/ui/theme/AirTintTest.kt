package com.github.kr328.clash.ui.theme

import androidx.compose.ui.graphics.Color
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
        assertEquals(Color.White, sage(Color.White))
        assertEquals(AirPositive, sage(AirPositive))
        assertEquals(Color(0xFF9B3934), sage(Color(0xFF9B3934)))
        assertEquals(Color.White.copy(alpha = 0.08f), sage(Color.White.copy(alpha = 0.08f)))
    }

    @Test
    fun `tinting twice changes nothing more`() {
        val once = sage(Color(0xFF262626))
        assertEquals(once, sage(once))
    }

    @Test
    fun `neutral has no tint and keeps the accepted grays`() {
        assertNull(airTint(SettingsStore.PALETTE_NEUTRAL))
        assertEquals(airPalette(false, oled = false, wallpaper = null), airPalette(false, oled = false, wallpaper = null, tint = null))
    }

    @Test
    fun `Chocolate takes Sand's place in the row, at a chocolate hue`() {
        assertEquals(SettingsStore.PALETTE_CHOCOLATE, SettingsStore.PALETTES[1])
        assertEquals(50f, checkNotNull(airTint(SettingsStore.PALETTE_CHOCOLATE)).hue)
    }

    @Test
    fun `system colors take the wallpaper's hue, and a gray wallpaper none`() {
        val green = checkNotNull(wallpaperAirTint(0xFF2E7D32.toInt()))
        assertTrue(abs(green.hue - hue(Color(0xFF2E7D32))) < 1, "hue ${green.hue}")
        assertNull(wallpaperAirTint(0xFF808080.toInt()))
        // The wallpaper wins over a chosen palette (ColorScheme has no equals of its own: compare what it holds).
        val system = airPalette(true, oled = false, wallpaper = 0xFF2E7D32.toInt(), tint = sage)
        val direct = airPalette(true, oled = false, wallpaper = null, tint = green)
        assertEquals(direct.tint, system.tint)
        assertEquals(direct.scheme.surfaceContainer, system.scheme.surfaceContainer)
    }

    @Test
    fun `a tinted palette keeps OLED black and its green`() {
        val oled = airPalette(dark = true, oled = true, wallpaper = null, tint = sage)
        assertEquals(Color.Black, oled.scheme.background)
        assertEquals(AirPositive, oled.positive)
        assertTrue(chroma(oled.scheme.surfaceContainer) > 0.002f)
    }
}
