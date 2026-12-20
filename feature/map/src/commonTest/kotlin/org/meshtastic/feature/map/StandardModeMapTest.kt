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
package org.meshtastic.feature.map

import org.meshtastic.feature.map.BaseMapViewModel.MapFilterState
import org.meshtastic.feature.map.component.whosHere
import org.meshtastic.proto.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Standard mode's plain map, as on the Pangea iPhone app (its `StandardMapTests`): which radios a tapped stack lists,
 * and that Expert Mode's map filters don't reach it.
 */
class StandardModeMapTest {

    /** Every filter Expert Mode's sheet can set, all narrowing at once. */
    private val everythingFiltered =
        MapFilterState(
            onlyFavorites = true,
            showWaypoints = true,
            showPrecisionCircle = false,
            lastHeardFilter = LastHeardFilter.OneHour,
            lastHeardTrackFilter = LastHeardFilter.OneDay,
            excludedRoles = setOf(Config.DeviceConfig.Role.ROUTER),
            onlyOnline = true,
            onlyDirect = true,
            onlySigned = true,
            onlyEncrypted = true,
            excludeMqtt = true,
            showIgnored = true,
            includeUnknown = false,
        )

    // iOS: pickerLeavesOutMyRadio.
    @Test
    fun thePickerLeavesOutMyRadio() {
        assertEquals(listOf(1, 3), whosHere(listOf(1, 2, 3), myNodeNum = 2))
        assertEquals(listOf(1, 2, 3), whosHere(listOf(1, 2, 3), myNodeNum = null))
    }

    @Test
    fun aRadioInTheStackTwiceIsListedOnce() {
        assertEquals(listOf(7, 9), whosHere(listOf(7, 9, 7), myNodeNum = null))
    }

    /** With one person left there is nothing to choose between; the map opens their profile directly. */
    @Test
    fun myRadioAndOneOtherLeavesOnePerson() {
        assertEquals(listOf(5), whosHere(listOf(2, 5), myNodeNum = 2))
        assertEquals(emptyList(), whosHere(listOf(2), myNodeNum = 2))
    }

    @Test
    fun standardModeShowsEveryRadioWhateverTheFiltersSay() {
        val standard = everythingFiltered.forStandardMode()
        assertFalse(standard.isNarrowing, "standard mode has no filter button, so nothing may be hidden by one")
        assertFalse(standard.onlyFavorites)
        assertTrue(standard.includeUnknown)
        assertEquals(LastHeardFilter.Any, standard.lastHeardFilter)
        assertEquals(emptySet(), standard.excludedRoles)
    }

    @Test
    fun standardModeShowsNoWaypoints() {
        assertFalse(everythingFiltered.forStandardMode().showWaypoints)
    }

    @Test
    fun standardModeDrawsAccuracyCirclesAndKeepsIgnoredRadiosHidden() {
        val standard = everythingFiltered.forStandardMode()
        assertTrue(standard.showPrecisionCircle)
        assertFalse(standard.showIgnored, "ignoring someone is not a map filter, so it still applies")
    }

    @Test
    fun theTrackFilterIsLeftAlone() {
        // It belongs to a node's own track map, which standard mode doesn't open.
        assertEquals(LastHeardFilter.OneDay, everythingFiltered.forStandardMode().lastHeardTrackFilter)
    }
}
