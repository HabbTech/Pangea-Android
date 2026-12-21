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
package org.meshtastic.core.network.repository

/** The largest broker message worth reading (Pangea-Apple `MqttForwardFilter.maxPayloadBytes`). */
internal const val MAX_MQTT_PAYLOAD_BYTES = 16 * 1024

/** Whether a broker message is small enough to be decoded at all. */
internal fun isWithinMqttSizeLimit(byteCount: Int): Boolean = byteCount <= MAX_MQTT_PAYLOAD_BYTES
