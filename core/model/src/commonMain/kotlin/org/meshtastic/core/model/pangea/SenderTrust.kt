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

/** Rules about who a received message can be taken to be from (Pangea-Apple `MeshPackets`). */
object SenderTrust {
    private const val BROADCAST = 0xFFFFFFFFL

    /**
     * A direct message to this radio that arrived without encryption from someone whose key the phone holds. Their
     * radio would have encrypted it, so who sent it can't be confirmed. The message is kept (their radio may have lost
     * our key) but marked: it isn't previewed or notified under their name, and its reactions aren't shown.
     */
    fun isUnconfirmedDirectMessage(
        from: Long,
        to: Long,
        myNodeNum: Long,
        pkiEncrypted: Boolean,
        holdsSenderKey: Boolean,
    ): Boolean = to != BROADCAST && to == myNodeNum && from != myNodeNum && !pkiEncrypted && holdsSenderKey

    private const val KEY_BYTES = 32

    /**
     * Whether an admin reply may be acted on (Pangea-Apple `acceptsAdminResponse`). Anyone on a shared channel can send
     * an admin reply under any node number, so:
     * - one under the connected radio's own number must have been made on the radio. Its own packets are; one its
     *   firmware marks as heard over LoRa or MQTT only claims our number.
     * - one from another node must be addressed to us and sealed with the public key the phone holds for that node. The
     *   firmware marks a packet as key-encrypted, and gives the sender's key, only when it was sealed to us with that
     *   key; a channel packet has neither. A packet from MQTT is not taken: there the fields are only as good as
     *   whoever published it. Replies over the legacy admin channel are not sealed and are dropped; every supported
     *   firmware answers remote admin with the node's key.
     */
    @Suppress("LongParameterList")
    fun acceptsAdminReply(
        from: Long,
        to: Long,
        myNodeNum: Long,
        madeOnRadio: Boolean,
        viaMqtt: Boolean,
        pkiEncrypted: Boolean,
        packetKey: ByteString,
        storedKey: ByteString?,
    ): Boolean = if (from == myNodeNum) {
        madeOnRadio && !viaMqtt
    } else {
        to == myNodeNum &&
            pkiEncrypted &&
            !viaMqtt &&
            storedKey != null &&
            storedKey.size == KEY_BYTES &&
            packetKey == storedKey
    }
}
