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
package org.meshtastic.feature.intro

import androidx.navigation3.runtime.NavKey
import org.meshtastic.core.testing.FakeUiPrefs
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The order of the setup pages, which follows the Pangea iPhone app (`DeviceOnboarding.nextStep` and its
 * `OnboardingNavigationTests`): Standard or Expert straight after Welcome, then the permission pages, then pairing.
 */
class IntroViewModelTest {

    private lateinit var uiPrefs: FakeUiPrefs
    private lateinit var viewModel: IntroViewModel

    @BeforeTest
    fun setUp() {
        uiPrefs = FakeUiPrefs()
        viewModel = IntroViewModel(uiPrefs)
    }

    /** The pages setup visits from Welcome to the end. */
    private fun walk(granted: Boolean, canPairRadio: Boolean = false): List<NavKey> {
        val seen = mutableListOf<NavKey>()
        var key: NavKey? = Welcome
        while (key != null) {
            seen += key
            key = viewModel.getNextKey(key, allPermissionsGranted = granted, canPairRadio = canPairRadio)
        }
        return seen
    }

    @Test
    fun testWelcomeAsksStandardOrExpertFirst() {
        // iOS: welcomeAsksStandardOrExpertFirst, whatever the notification permission's state.
        for (granted in listOf(true, false)) {
            assertEquals(ExpertMode, viewModel.getNextKey(Welcome, allPermissionsGranted = granted))
        }
    }

    @Test
    fun testTheModeChoiceLeadsToNotifications() {
        assertEquals(Notifications, viewModel.getNextKey(ExpertMode, allPermissionsGranted = false))
    }

    @Test
    fun testChoosingExpertTurnsExpertModeOn() {
        viewModel.chooseExpertMode(true)
        assertEquals(true, uiPrefs.expertModeEnabled.value)
    }

    @Test
    fun testChoosingStandardTurnsExpertModeOff() {
        // Someone who went back and changed their mind, or who is running setup again.
        uiPrefs.setExpertModeEnabled(true)
        viewModel.chooseExpertMode(false)
        assertEquals(false, uiPrefs.expertModeEnabled.value)
    }

    @Test
    fun testNotificationsWithPermissionNavigatesToCriticalAlerts() {
        val next = viewModel.getNextKey(Notifications, allPermissionsGranted = true)
        assertEquals(CriticalAlerts, next)
    }

    @Test
    fun testNotificationsWithoutPermissionNavigatesToLocation() {
        assertEquals(Location, viewModel.getNextKey(Notifications, allPermissionsGranted = false))
    }

    @Test
    fun testCriticalAlertsNavigatesToLocation() {
        assertEquals(Location, viewModel.getNextKey(CriticalAlerts, allPermissionsGranted = true))
    }

    @Test
    fun testLocationNavigatesToBluetooth() {
        assertEquals(Bluetooth, viewModel.getNextKey(Location, allPermissionsGranted = false))
    }

    /**
     * Below Android 12 Bluetooth scanning is gated by ACCESS_FINE_LOCATION, which the Location page has just asked for.
     * A Bluetooth page would ask for the same system permission twice in a row — and a user who declines both is
     * USER_FIXED before reaching the app, with no dialog available again.
     */
    @Test
    fun testLocationSkipsBluetoothWhenItAlreadyAskedForIt() {
        val next = viewModel.getNextKey(Location, allPermissionsGranted = false, bluetoothRequiresLocation = true)
        assertEquals(AllSet, next)
        val pairing =
            viewModel.getNextKey(
                Location,
                allPermissionsGranted = false,
                bluetoothRequiresLocation = true,
                canPairRadio = true,
            )
        assertEquals(PairRadio, pairing)
    }

    @Test
    fun testLocationSkipsBluetoothOnHardwareWithoutIt() {
        val next = viewModel.getNextKey(Location, allPermissionsGranted = false, bluetoothSupported = false)
        assertEquals(AllSet, next)
    }

    @Test
    fun testBluetoothIsTheLastPermissionPage() {
        assertEquals(AllSet, viewModel.getNextKey(Bluetooth, allPermissionsGranted = false))
        assertEquals(PairRadio, viewModel.getNextKey(Bluetooth, allPermissionsGranted = false, canPairRadio = true))
        assertNull(viewModel.getNextKey(AllSet, allPermissionsGranted = true), "All Set is the final step")
    }

    @Test
    fun testNoPathBypassesTheModeChoice() {
        // It is the second page on every path, so skipping a permission later can't skip it.
        for (granted in listOf(true, false)) {
            for (pairing in listOf(true, false)) {
                val seen = walk(granted, canPairRadio = pairing)
                assertEquals(
                    ExpertMode,
                    seen[1],
                    "the mode choice follows Welcome (granted=$granted, pairing=$pairing)",
                )
                assertEquals(AllSet, seen.last(), "setup ends on All Set (granted=$granted, pairing=$pairing)")
            }
        }
    }

    @Test
    fun testTheWholeFlowInOrder() {
        assertEquals(
            listOf(
                Welcome,
                ExpertMode,
                Notifications,
                CriticalAlerts,
                Location,
                Bluetooth,
                PairRadio,
                SetupProfile,
                AllSet,
            ),
            walk(granted = true, canPairRadio = true),
        )
        assertEquals(
            listOf(Welcome, ExpertMode, Notifications, Location, Bluetooth, AllSet),
            walk(granted = false, canPairRadio = false),
        )
    }

    @Test
    fun testWithPairingSetupPairsThenAsksForTheName() {
        assertEquals(SetupProfile, viewModel.getNextKey(PairRadio, allPermissionsGranted = true, canPairRadio = true))
        assertEquals(AllSet, viewModel.getNextKey(SetupProfile, allPermissionsGranted = true, canPairRadio = true))
    }
}
