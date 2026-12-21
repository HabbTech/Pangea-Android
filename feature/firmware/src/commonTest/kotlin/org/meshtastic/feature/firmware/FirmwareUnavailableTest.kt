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
package org.meshtastic.feature.firmware

import org.meshtastic.core.resources.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class FirmwareUnavailableTest {

    private fun error(reason: FirmwareUpdateState.Error.Reason) =
        FirmwareUpdateState.Error(UiText.DynamicString("x"), reason)

    @Test
    fun noRadioAsksToConnectOne() {
        assertEquals(
            FirmwareUnavailable.NO_RADIO,
            firmwareUnavailableReason(error(FirmwareUpdateState.Error.Reason.NO_RADIO)),
        )
    }

    @Test
    fun aRadioThatHasNotAnsweredYetIsStillBeingChecked() {
        assertEquals(FirmwareUnavailable.CHECKING, firmwareUnavailableReason(FirmwareUpdateState.Idle))
        assertEquals(FirmwareUnavailable.CHECKING, firmwareUnavailableReason(FirmwareUpdateState.Checking))
        assertEquals(
            FirmwareUnavailable.CHECKING,
            firmwareUnavailableReason(error(FirmwareUpdateState.Error.Reason.RADIO_NOT_READ)),
        )
    }

    @Test
    fun anUnknownModelSaysSo() {
        assertEquals(
            FirmwareUnavailable.UNKNOWN_MODEL,
            firmwareUnavailableReason(error(FirmwareUpdateState.Error.Reason.UNKNOWN_MODEL)),
        )
    }

    @Test
    fun anyOtherFailureOffersToTryAgain() {
        assertEquals(
            FirmwareUnavailable.CHECK_FAILED,
            firmwareUnavailableReason(FirmwareUpdateState.Error(UiText.DynamicString("timeout"))),
        )
    }
}
