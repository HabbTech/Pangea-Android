/*
 * Copyright (c) 2026 Meshtastic LLC
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package org.meshtastic.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.meshtastic.core.ui.ios.DarkIosColors
import org.meshtastic.core.ui.ios.LightIosColors
import org.meshtastic.core.ui.ios.iosColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val AA = 4.5f
private const val CONTRAST_OFFSET = 0.05f

/**
 * Canary for the Pangea brand palette - an INTENTIONAL divergence from upstream Meshtastic green.
 *
 * If this test fails after an upstream merge or an AI-agent session, the Pangea palette was clobbered: restore the
 * values below, do NOT update the expectations. Authority: design/PANGEA-BRAND.md. The one reason to change them is the
 * iPhone app changing its own colours, which the brand document then records (v3 did, on 2026-12-19).
 */
class PangeaPaletteTest {

    @Test
    fun primaryRolesAreTheIphoneAppsTint() {
        // v3 (2026-12-19): the iPhone app's tint since its commit 6fdf8738, Ember in light mode and Fossil Light in
        // dark mode. v2 held both at Fossil #F05511, which is 3.5:1 against white.
        assertEquals(Color(0xFFC2410C), primaryLight, "light primary must be Ember, as on iOS")
        assertEquals(Color(0xFFF26A2E), primaryDark, "dark primary must be Fossil Light, as on iOS")
        assertEquals(Color(0xFFFFFFFF), onPrimaryLight)
        assertEquals(Color(0xFFFFFFFF), onPrimaryDark)
    }

    @Test
    fun iosTintAndFillMatchTheIphoneApp() {
        // `AccentColor` (words, symbols, controls) and `accentFill` (under white words) in Pangea-Apple.
        assertEquals(Color(0xFFC2410C), LightIosColors.tint)
        assertEquals(Color(0xFFF26A2E), DarkIosColors.tint)
        assertEquals(Color(0xFFC2410C), LightIosColors.tintFill, "fills are Ember in light mode")
        assertEquals(Color(0xFFC2410C), DarkIosColors.tintFill, "fills are Ember in dark mode too")
        assertEquals(Color.White, LightIosColors.onTint)
        assertEquals(Color.White, DarkIosColors.onTint)
    }

    @Test
    fun increasedContrastChangesOnlyTheTint() {
        assertEquals(Color(0xFFA8380A), iosColors(dark = false, increasedContrast = true).tint)
        assertEquals(Color(0xFFF58A5C), iosColors(dark = true, increasedContrast = true).tint)
        assertEquals(LightIosColors, iosColors(dark = false, increasedContrast = true).copy(tint = LightIosColors.tint))
        assertEquals(DarkIosColors, iosColors(dark = true, increasedContrast = true).copy(tint = DarkIosColors.tint))
        assertEquals(LightIosColors, iosColors(dark = false))
        assertEquals(DarkIosColors, iosColors(dark = true))
    }

    /** White on the fill, and the tint on the surfaces it sits on, at WCAG AA for body text (4.5:1). */
    @Test
    fun theOrangesReadAtAa() {
        val white = Color.White
        assertTrue(contrast(white, LightIosColors.tintFill) >= AA, "white on Ember")
        assertTrue(contrast(LightIosColors.tint, LightIosColors.groupedRow) >= AA, "Ember on a white card")
        assertTrue(contrast(DarkIosColors.tint, DarkIosColors.groupedRow) >= AA, "Fossil Light on a dark card")
        // What v2 gave up, kept here so the reason for v3 stays checkable.
        assertTrue(contrast(white, PangeaFossil) < AA, "white on Fossil is below AA")
    }

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + CONTRAST_OFFSET) / (minOf(la, lb) + CONTRAST_OFFSET)
    }

    @Test
    fun containerRolesAreFossilTones() {
        assertEquals(Color(0xFFFFDBCB), primaryContainerLight)
        assertEquals(Color(0xFF3B0900), onPrimaryContainerLight)
        assertEquals(Color(0xFF7A2E04), primaryContainerDark)
        assertEquals(Color(0xFFFFDBCB), onPrimaryContainerDark)
    }

    @Test
    fun brandMarkIsFossil() {
        assertEquals(Color(0xFFF05511), PangeaFossil, "brand mark is FOSSIL (F-0-5-5-1-1)")
    }
}
