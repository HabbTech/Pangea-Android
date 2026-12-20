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
package org.meshtastic.feature.settings.pangea

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PangeaHelpTest {

    private val mapGuide = standardGuides.single { it.path == "docs/map.md" }

    @Test
    fun theMapGuideFollowsMessagingAsOnTheIphone() {
        val paths = standardGuides.map { it.path }
        assertEquals(paths.indexOf("docs/messaging.md") + 1, paths.indexOf("docs/map.md"))
        assertTrue(expertGuides.any { it.path == "docs/expert/map.md" })
    }

    @Test
    fun everyGuideHasItsOwnPage() {
        val paths = (standardGuides + expertGuides).map { it.path }
        assertEquals(paths.size, paths.toSet().size)
        assertTrue(standardGuides.none { it.path.startsWith("docs/expert/") })
        assertTrue(expertGuides.all { it.path.startsWith("docs/expert/") })
    }

    @Test
    fun aGuideIsFoundByItsTitle() {
        assertTrue(helpGuideMatches(mapGuide, "Map", "ma"))
        assertTrue(helpGuideMatches(mapGuide, "Map", "MAP"))
        assertFalse(helpGuideMatches(mapGuide, "Map", "firmware"))
    }

    @Test
    fun aGuideIsFoundByAKeywordItsTitleDoesNotHold() {
        assertTrue(helpGuideMatches(mapGuide, "Map", "gps"))
        assertTrue(helpGuideMatches(mapGuide, "Karte", "location"))
        val troubleshooting = standardGuides.single { it.path == "docs/troubleshooting.md" }
        assertTrue(helpGuideMatches(troubleshooting, "Troubleshooting", "not delivered"))
    }

    @Test
    fun anEmptySearchShowsEveryGuide() {
        assertTrue((standardGuides + expertGuides).all { helpGuideMatches(it, "Any", "") })
        assertTrue((standardGuides + expertGuides).all { helpGuideMatches(it, "Any", "   ") })
    }

    @Test
    fun spacesAroundTheSearchAreIgnored() {
        assertTrue(helpGuideMatches(mapGuide, "Map", "  gps "))
    }
}
