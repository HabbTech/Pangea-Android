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

import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config

/**
 * What a channel link would change that its list of channels doesn't show (Pangea-Apple `SaveChannelQRCode`). Saving a
 * link writes these as they are, so the user sees them first.
 */
object ChannelLinkWarnings {

    /** Something a link turns on for one of its channels. */
    enum class ForChannel {
        /** Messages on it go out to the internet whenever MQTT is on. */
        MQTT_UPLINK,

        /** Messages from the internet come in on it whenever MQTT is on. */
        MQTT_DOWNLINK,

        /** Location is shared on it to within about ten metres or closer, as good as exact for finding someone. */
        EXACT_LOCATION,
    }

    /** A LoRa setting a Replace also writes that can stop the radio sending or hearing others, or break local rules. */
    sealed interface ForRadio {
        data object TransmitOff : ForRadio

        data object DutyCycleOverridden : ForRadio

        data class IgnoresNodes(val count: Int) : ForRadio

        data class FrequencyOffset(val from: Float, val to: Float) : ForRadio

        data object SerialOnly : ForRadio

        data object AmplifierFanOff : ForRadio
    }

    /** Position precision from which a location counts as exact. */
    private const val EXACT_PRECISION_BITS = 21

    fun forChannel(channel: ChannelSettings): List<ForChannel> = buildList {
        if (channel.uplink_enabled) add(ForChannel.MQTT_UPLINK)
        if (channel.downlink_enabled) add(ForChannel.MQTT_DOWNLINK)
        // Without module settings the radio is told not to share location at all.
        val precision = channel.module_settings?.position_precision ?: 0
        if (precision >= EXACT_PRECISION_BITS) add(ForChannel.EXACT_LOCATION)
    }

    /**
     * Only what differs from [current], the radio's settings as far as the app knows them, and only in the direction
     * that carries a risk: turning the fan back on, or leaving serial-only mode, is not listed. Nothing is said about
     * the receive amplifier, because a Replace keeps the radio's own mode ([keepingRadioAmplifier]).
     */
    fun forRadio(current: Config.LoRaConfig, incoming: Config.LoRaConfig): List<ForRadio> = buildList {
        if (current.tx_enabled && !incoming.tx_enabled) add(ForRadio.TransmitOff)
        if (!current.override_duty_cycle && incoming.override_duty_cycle) add(ForRadio.DutyCycleOverridden)
        if (incoming.ignore_incoming.isNotEmpty() && incoming.ignore_incoming != current.ignore_incoming) {
            add(ForRadio.IgnoresNodes(incoming.ignore_incoming.size))
        }
        if (current.frequency_offset != incoming.frequency_offset) {
            add(ForRadio.FrequencyOffset(current.frequency_offset, incoming.frequency_offset))
        }
        if (!current.serial_hal_only && incoming.serial_hal_only) add(ForRadio.SerialOnly)
        if (!current.pa_fan_disabled && incoming.pa_fan_disabled) add(ForRadio.AmplifierFanOff)
    }

    /**
     * [incoming] with the radio's own receive amplifier (FEM LNA) mode. No screen offers that setting and most links
     * carry its default, Off, so writing a link's value would turn a fitted amplifier off.
     */
    fun keepingRadioAmplifier(incoming: Config.LoRaConfig, radio: Config.LoRaConfig?): Config.LoRaConfig =
        if (radio == null || radio.fem_lna_mode == incoming.fem_lna_mode) {
            incoming
        } else {
            incoming.newBuilder().also { it.fem_lna_mode = radio.fem_lna_mode }.build()
        }
}
