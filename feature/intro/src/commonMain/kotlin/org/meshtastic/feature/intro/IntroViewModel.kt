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

import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.annotation.KoinViewModel
import org.meshtastic.core.repository.UiPrefs

/** ViewModel for the app introduction flow. */
@KoinViewModel
class IntroViewModel(private val uiPrefs: UiPrefs) : ViewModel() {

    /**
     * "Enable Location Sharing" on the Phone Location page: whether a radio paired from now on sends the phone's
     * location to the mesh. It can be changed for the paired radio later, in App Settings.
     */
    val shareLocation: StateFlow<Boolean> = uiPrefs.provideLocationByDefault

    fun setShareLocation(share: Boolean) {
        uiPrefs.setProvideLocationByDefault(share)
    }

    /** Standard or Expert, picked on the page after Welcome. Either can be changed later in App Settings. */
    fun chooseExpertMode(expert: Boolean) {
        uiPrefs.setExpertModeEnabled(expert)
    }

    /**
     * The next setup page, in the iPhone app's order: Welcome -> Standard or Expert -> Notifications -> Location ->
     * Bluetooth -> Pair Your Radio -> Your Name -> All Set. Android adds Critical Alerts after Notifications when
     * notifications are allowed (it has to open the alert channel's settings, which iOS asks for with the permission).
     *
     * [ExpertMode] comes straight after Welcome (the iPhone app moved it there in its commit `d1a21973`), so no later
     * shortcut can skip it; porting/notes/onboarding-routing.md in the project folder has why that matters.
     *
     * @param bluetoothRequiresLocation true below Android 12, where Bluetooth scanning is gated by ACCESS_FINE_LOCATION
     *   rather than the "Nearby devices" permissions. The Location page has just asked for it, so a Bluetooth page
     *   would ask for the same system permission twice in a row — and a user who declines both has spent both of
     *   Android's allowed denials, landing on USER_FIXED with no dialog available again. The Bluetooth page is skipped
     *   instead.
     * @param bluetoothSupported false on hardware with no Bluetooth LE, where the Bluetooth page is skipped.
     * @param canPairRadio true where the app supplies the Pair Your Radio page; then setup pairs a radio and asks for
     *   the user's name before "You're All Set", as on the iPhone app.
     */
    fun getNextKey(
        currentKey: NavKey,
        allPermissionsGranted: Boolean,
        bluetoothRequiresLocation: Boolean = false,
        bluetoothSupported: Boolean = true,
        canPairRadio: Boolean = false,
    ): NavKey? = when (currentKey) {
        is Welcome -> ExpertMode

        is ExpertMode -> Notifications

        is Notifications -> if (allPermissionsGranted) CriticalAlerts else Location

        is CriticalAlerts -> Location

        is Location ->
            if (bluetoothSupported && !bluetoothRequiresLocation) Bluetooth else afterPermissions(canPairRadio)

        is Bluetooth -> afterPermissions(canPairRadio)

        is PairRadio -> SetupProfile

        is SetupProfile -> AllSet

        is AllSet -> null

        else -> null
    }

    /** Where setup goes once the permission pages are done. */
    private fun afterPermissions(canPairRadio: Boolean): NavKey = if (canPairRadio) PairRadio else AllSet
}
