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
package org.meshtastic.feature.connections.pangea

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * What Pair Your Radio says while it has no radio to list: the reason it can't look, that it is looking, or neither.
 */
class PairRadioSearchTest {

    private fun blocker(
        bluetoothSupported: Boolean = true,
        permissionGranted: Boolean = true,
        bluetoothOff: Boolean = false,
        locationServicesOff: Boolean = false,
    ) = pairBluetoothBlocker(bluetoothSupported, permissionGranted, bluetoothOff, locationServicesOff)

    @Test
    fun `nothing blocks a search when the permission is held and Bluetooth is on`() {
        assertNull(blocker())
    }

    @Test
    fun `a missing permission blocks the search`() {
        assertEquals(PairBluetoothBlocker.PERMISSION, blocker(permissionGranted = false))
    }

    @Test
    fun `Bluetooth switched off blocks the search`() {
        assertEquals(PairBluetoothBlocker.BLUETOOTH_OFF, blocker(bluetoothOff = true))
    }

    @Test
    fun `Location switched off blocks the search where Android needs it for scanning`() {
        assertEquals(PairBluetoothBlocker.LOCATION_OFF, blocker(locationServicesOff = true))
    }

    /** One card at a time, for the thing to fix first: nothing else helps while the permission is missing. */
    @Test
    fun `the permission is named first then Bluetooth being off then Location`() {
        assertEquals(
            PairBluetoothBlocker.PERMISSION,
            blocker(permissionGranted = false, bluetoothOff = true, locationServicesOff = true),
        )
        assertEquals(PairBluetoothBlocker.BLUETOOTH_OFF, blocker(bluetoothOff = true, locationServicesOff = true))
    }

    /** A phone or computer with no Bluetooth pairs over USB or the network; there is nothing to ask it to switch on. */
    @Test
    fun `hardware without Bluetooth is never blocked`() {
        assertNull(blocker(bluetoothSupported = false, permissionGranted = false, bluetoothOff = true))
    }

    @Test
    fun `an empty page shows the spinner only while a search is running`() {
        assertEquals(PairEmptyState.LOOKING, pairEmptyState(blocked = false, scanning = true))
        assertEquals(PairEmptyState.STOPPED, pairEmptyState(blocked = false, scanning = false))
    }

    /** The network may still be searched while Bluetooth is blocked; the card is what the user has to act on. */
    @Test
    fun `a blocked search shows no spinner even while another search runs`() {
        assertEquals(PairEmptyState.BLOCKED, pairEmptyState(blocked = true, scanning = true))
        assertEquals(PairEmptyState.BLOCKED, pairEmptyState(blocked = true, scanning = false))
    }
}
