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

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.feature.connections.PairingFailure
import org.meshtastic.feature.connections.PairingFailureEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * How Pair Your Radio's wait on a tapped radio ends. The page used to wait for a connection or its timeout and nothing
 * else, so a pairing Android had already given up on (a wrong code, a cancelled dialog) left it on "Connecting to your
 * radio…" for the whole 90 seconds.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PairRadioOutcomeTest {

    private val timeout = 90.seconds
    private val connection = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    private val failures = MutableStateFlow<PairingFailureEvent?>(null)

    /** Starts the wait and lets it see the starting values, as the page does before anything can change. */
    private fun TestScope.startWaiting(failuresBeforeTap: Int = 0) =
        async { awaitPairOutcome(connection, failures, failuresBeforeTap, timeout) }.also { runCurrent() }

    @Test
    fun `a radio that connects ends the wait as connected`() = runTest {
        val outcome = startWaiting()

        connection.value = ConnectionState.Connecting
        runCurrent()
        connection.value = ConnectionState.Connected

        assertEquals(PairOutcome.CONNECTED, outcome.await())
        assertEquals(0, currentTime)
    }

    @Test
    fun `a failed Bluetooth pairing ends the wait at once`() = runTest {
        val outcome = startWaiting()

        failures.value = PairingFailureEvent(attempt = 1, kind = PairingFailure.BLUETOOTH)

        assertEquals(PairOutcome.PAIRING_FAILED, outcome.await())
        assertEquals(0, currentTime, "the page must not sit out its connection timeout")
    }

    @Test
    fun `refused USB access ends the wait at once`() = runTest {
        val outcome = startWaiting()

        failures.value = PairingFailureEvent(attempt = 1, kind = PairingFailure.USB_PERMISSION)

        assertEquals(PairOutcome.USB_REFUSED, outcome.await())
        assertEquals(0, currentTime)
    }

    /** A pairing can fail before the tap handler returns, which is before the page starts to wait. */
    @Test
    fun `a failure that landed between the tap and the wait still ends it`() = runTest {
        failures.value = PairingFailureEvent(attempt = 1, kind = PairingFailure.BLUETOOTH)

        val outcome = startWaiting(failuresBeforeTap = 0)

        assertEquals(PairOutcome.PAIRING_FAILED, outcome.await())
        assertEquals(0, currentTime)
    }

    /** The view model keeps its last failure, so a second try must not be ended by the first try's. */
    @Test
    fun `a failure left from an earlier try is ignored`() = runTest {
        failures.value = PairingFailureEvent(attempt = 3, kind = PairingFailure.BLUETOOTH)

        val outcome = startWaiting(failuresBeforeTap = 3)
        assertFalse(outcome.isCompleted)

        assertEquals(PairOutcome.TIMED_OUT, outcome.await())
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `a new failure after an old one ends the wait`() = runTest {
        failures.value = PairingFailureEvent(attempt = 3, kind = PairingFailure.BLUETOOTH)
        val outcome = startWaiting(failuresBeforeTap = 3)

        failures.value = PairingFailureEvent(attempt = 4, kind = PairingFailure.BLUETOOTH)

        assertEquals(PairOutcome.PAIRING_FAILED, outcome.await())
        assertEquals(0, currentTime)
    }

    @Test
    fun `nothing happening ends the wait at the timeout`() = runTest {
        val outcome = startWaiting()

        assertEquals(PairOutcome.TIMED_OUT, outcome.await())
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    /** Pair a Radio in Settings opens while another radio is connected; that connection is not the tapped radio's. */
    @Test
    fun `a radio that was already connected does not count until it has dropped and come back`() = runTest {
        connection.value = ConnectionState.Connected
        val outcome = startWaiting()
        assertFalse(outcome.isCompleted)

        connection.value = ConnectionState.Disconnected
        runCurrent()
        assertFalse(outcome.isCompleted)

        connection.value = ConnectionState.Connected

        assertEquals(PairOutcome.CONNECTED, outcome.await())
    }

    @Test
    fun `each failure is explained in the card on the page`() {
        assertEquals(PairOutcome.TIMED_OUT, pairFailureToShow(PairOutcome.TIMED_OUT, permissionRefused = false))
        assertEquals(
            PairOutcome.PAIRING_FAILED,
            pairFailureToShow(PairOutcome.PAIRING_FAILED, permissionRefused = false),
        )
        assertEquals(PairOutcome.USB_REFUSED, pairFailureToShow(PairOutcome.USB_REFUSED, permissionRefused = true))
        assertNull(pairFailureToShow(null, permissionRefused = false))
    }

    /** The permission card carries the button that fixes it; "check the pairing code" beside it would mislead. */
    @Test
    fun `a pairing refused for want of a permission leaves the explaining to the permission card`() {
        assertNull(pairFailureToShow(PairOutcome.PAIRING_FAILED, permissionRefused = true))
    }
}
