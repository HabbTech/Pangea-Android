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

import okio.ByteString
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SenderTrustTest {
    private val me = 0x11111111L
    private val them = 0x22222222L

    private fun unconfirmed(
        from: Long = them,
        to: Long = me,
        pkiEncrypted: Boolean = false,
        holdsSenderKey: Boolean = true,
    ) = SenderTrust.isUnconfirmedDirectMessage(from, to, me, pkiEncrypted, holdsSenderKey)

    @Test
    fun aPlainDirectMessageFromSomeoneWhoseKeyWeHoldIsNotConfirmed() {
        assertTrue(unconfirmed())
    }

    @Test
    fun anEncryptedOneIsFine() {
        assertFalse(unconfirmed(pkiEncrypted = true))
    }

    @Test
    fun withoutTheirKeyThereIsNothingToExpect() {
        assertFalse(unconfirmed(holdsSenderKey = false))
    }

    @Test
    fun groupAndPublicMessagesAreNotDirect() {
        assertFalse(unconfirmed(to = 0xFFFFFFFFL))
        assertFalse(unconfirmed(to = 0x33333333L))
    }

    @Test
    fun myOwnMessagesAreMine() {
        assertFalse(unconfirmed(from = me))
    }

    private val key = ByteString.of(*ByteArray(32) { 0x2B })

    private fun adminReply(
        from: Long = them,
        to: Long = me,
        madeOnRadio: Boolean = false,
        viaMqtt: Boolean = false,
        pkiEncrypted: Boolean = true,
        packetKey: ByteString = key,
        storedKey: ByteString? = key,
    ) = SenderTrust.acceptsAdminReply(from, to, me, madeOnRadio, viaMqtt, pkiEncrypted, packetKey, storedKey)

    @Test
    fun aRemoteAdminReplySealedWithTheStoredKeyIsTaken() {
        assertTrue(adminReply())
    }

    @Test
    fun aRemoteAdminReplyThatIsNotSealedIsDropped() {
        // A channel packet, a different key, no key held, a short key, one for someone else, and one from MQTT.
        assertFalse(adminReply(pkiEncrypted = false))
        assertFalse(adminReply(packetKey = ByteString.of(*ByteArray(32) { 1 })))
        assertFalse(adminReply(storedKey = null))
        assertFalse(adminReply(packetKey = ByteString.EMPTY, storedKey = ByteString.EMPTY))
        assertFalse(adminReply(to = 0x33333333L))
        assertFalse(adminReply(viaMqtt = true))
    }

    @Test
    fun theConnectedRadiosOwnReplyMustHaveBeenMadeOnIt() {
        assertTrue(adminReply(from = me, madeOnRadio = true, pkiEncrypted = false, packetKey = ByteString.EMPTY))
        // Heard over LoRa or MQTT under our number: it only claims to be ours.
        assertFalse(adminReply(from = me, madeOnRadio = false))
        assertFalse(adminReply(from = me, madeOnRadio = true, viaMqtt = true))
    }
}
