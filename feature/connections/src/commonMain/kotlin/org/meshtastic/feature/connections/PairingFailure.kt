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
package org.meshtastic.feature.connections

/** Pangea: why a radio tapped in a device list stopped before it could start connecting. */
enum class PairingFailure {
    /** Android's Bluetooth pairing ended without a bond: a wrong code, or a dialog that was cancelled or timed out. */
    BLUETOOTH,

    /** Android's dialog asking to let the app use the USB device was declined. */
    USB_PERMISSION,
}

/**
 * One failed attempt. [attempt] counts up from 1, so two failures of the same [kind] are different values to a
 * collector, and a screen can tell a failure that followed its tap from one left over from an earlier try.
 */
data class PairingFailureEvent(val attempt: Int, val kind: PairingFailure)
