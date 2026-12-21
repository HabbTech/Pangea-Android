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
package org.meshtastic.core.ui.ios

import kotlin.test.Test
import kotlin.test.assertEquals

class IosTextTest {

    @Test
    fun `a short last word stays with the word before it`() {
        assertEquals("What should people call\u00A0you?", "What should people call you?".iosLastLine())
        assertEquals(
            "Turn on your radio and keep it close to your\u00A0phone.",
            "Turn on your radio and keep it close to your phone.".iosLastLine(),
        )
    }

    @Test
    fun `a long last word may stand alone`() {
        val text = "You can update your location permissions at any time from settings."
        assertEquals(text, text.iosLastLine())
    }

    @Test
    fun `one or two words are left alone`() {
        assertEquals("Welcome", "Welcome".iosLastLine())
        assertEquals("Phone Location", "Phone Location".iosLastLine())
        assertEquals("", "".iosLastLine())
    }

    @Test
    fun `only the last space changes`() {
        assertEquals("Pair Your\u00A0Radio", "Pair Your Radio".iosLastLine())
    }
}
