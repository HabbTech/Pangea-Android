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
package org.meshtastic.core.model.pangea

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Vectors from Pangea-Apple LinkTrustTests and UntrustedContentTests ("Names in add-contact confirmations"). */
class LinkNameTest {

    @Test
    fun lineBreaksCannotPushWhatFollowsOutOfView() {
        val shown = LinkName.oneLine("Alice\n\n\n\n\n\r\nTrusted\u2028Bank\tSupport")
        assertEquals("Alice Trusted Bank Support", shown)
        assertFalse(shown.any { it == '\n' || it == '\r' || it == '\u2028' || it == '\u2029' || it == '\t' })
    }

    @Test
    fun directionOverridesAreDropped() {
        assertEquals("AliceXM9F", LinkName.oneLine("Alice\u202EXM9F"))
        assertEquals("ab", LinkName.oneLine("a\u2066\u2069\u200F\u200E\u061Cb"))
    }

    @Test
    fun stackedAccentsAreTrimmed() {
        val heavy = "A" + "\u0301".repeat(100_000)
        val shown = LinkName.oneLine(heavy + heavy)
        assertEquals("A\u0301\u0301\u0301A\u0301\u0301\u0301", shown)
        // A joiner or a spacing mark between accents doesn't start the count again.
        val joined = LinkName.oneLine("A" + "\u0301\u200D".repeat(50))
        assertEquals(3, joined.count { it == '\u0301' })
    }

    @Test
    fun charactersDrawnOutsideTheLineAreDropped() {
        assertEquals("ab", LinkName.oneLine("a\uFDFD\uFDFA\uFDFBb"))
        assertEquals("ab", LinkName.oneLine("a\u2E3A\u2E3Bb"))
        // A cuneiform sign (U+12000) and an enclosing circle.
        assertEquals("ab", LinkName.oneLine("a\uD808\uDC00b"))
        assertEquals("ab", LinkName.oneLine("a\u20DDb"))
    }

    @Test
    fun realNamesAreLeftAlone() {
        for (name in listOf("Zoë 👩‍👩‍👧 Park", "Nguyễn Văn An", "山田 太郎", "محمد", "Sam 1️⃣", "O'Brien-Smith")) {
            assertEquals(name, LinkName.oneLine(name))
        }
    }

    @Test
    fun aLongNameIsCutWithAnEllipsis() {
        assertEquals("B".repeat(40) + "…", LinkName.oneLine("B".repeat(41)))
        assertEquals("B".repeat(40), LinkName.oneLine("B".repeat(40)))
        // Forty emoji are more than eighty UTF-16 units, so the second limit cuts first.
        val family = "👩‍👩‍👧"
        val shown = LinkName.oneLine(family.repeat(40))
        assertTrue(shown.endsWith("…"))
        assertTrue(shown.length <= LinkName.UTF16_UNITS + 1)
        assertEquals(0, (shown.length - 1) % family.length)
    }

    @Test
    fun nothingVisibleLeavesNothing() {
        assertEquals("", LinkName.oneLine(" \n\u202E "))
        assertEquals("", LinkName.oneLine(""))
    }

    @Test
    fun spacesAreCollapsedAndTrimmed() {
        assertEquals("Sam Rivera", LinkName.oneLine("  Sam \u00A0\u3000  Rivera  "))
    }
}
