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

import org.meshtastic.core.model.pangea.ChannelLinkWarnings.ForChannel
import org.meshtastic.core.model.pangea.ChannelLinkWarnings.ForRadio
import org.meshtastic.proto.ChannelSettings
import org.meshtastic.proto.Config
import org.meshtastic.proto.ModuleSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Vectors from Pangea-Apple LinkTrustTests ("Channel link disclosure") and UntrustedContentTests. */
class ChannelLinkWarningsTest {

    /** A radio as the app has it stored. */
    private val current: Config.LoRaConfig =
        Config.LoRaConfig.Builder()
            .also {
                it.tx_enabled = true
                it.region = Config.LoRaConfig.RegionCode.US
            }
            .build()

    private fun lora(change: (Config.LoRaConfig.Builder) -> Unit): Config.LoRaConfig =
        current.newBuilder().also(change).build()

    private fun channel(change: (ChannelSettings.Builder) -> Unit = {}): ChannelSettings =
        ChannelSettings.Builder().also { it.name = "Trail" }.also(change).build()

    private fun precision(bits: Int) = ModuleSettings.Builder().also { it.position_precision = bits }.build()

    @Test
    fun aPlainEncryptedChannelShowsNoWarnings() {
        assertTrue(ChannelLinkWarnings.forChannel(channel()).isEmpty())
    }

    @Test
    fun internetSharingBothWaysIsCalledOut() {
        val both = channel {
            it.uplink_enabled = true
            it.downlink_enabled = true
        }
        assertEquals(listOf(ForChannel.MQTT_UPLINK, ForChannel.MQTT_DOWNLINK), ChannelLinkWarnings.forChannel(both))
        assertEquals(
            listOf(ForChannel.MQTT_DOWNLINK),
            ChannelLinkWarnings.forChannel(channel { it.downlink_enabled = true }),
        )
    }

    @Test
    fun exactLocationIsCalledOutAndApproximateOrNoneIsNot() {
        assertEquals(
            listOf(ForChannel.EXACT_LOCATION),
            ChannelLinkWarnings.forChannel(channel { it.module_settings = precision(32) }),
        )
        assertEquals(
            listOf(ForChannel.EXACT_LOCATION),
            ChannelLinkWarnings.forChannel(channel { it.module_settings = precision(21) }),
        )
        assertTrue(ChannelLinkWarnings.forChannel(channel { it.module_settings = precision(20) }).isEmpty())
        assertTrue(ChannelLinkWarnings.forChannel(channel { it.module_settings = precision(13) }).isEmpty())
        assertTrue(ChannelLinkWarnings.forChannel(channel { it.module_settings = precision(0) }).isEmpty())
    }

    @Test
    fun theSameLoraSettingsRaiseNothing() {
        assertTrue(ChannelLinkWarnings.forRadio(current, current).isEmpty())
    }

    @Test
    fun transmitOffIsCalledOutIncludingWhenTheLinkJustLeavesItOut() {
        assertEquals(
            listOf<ForRadio>(ForRadio.TransmitOff),
            ChannelLinkWarnings.forRadio(current, lora { it.tx_enabled = false }),
        )
        // A link that says nothing about transmitting reads as off.
        assertEquals(
            listOf<ForRadio>(ForRadio.TransmitOff),
            ChannelLinkWarnings.forRadio(current, Config.LoRaConfig.Builder().build()),
        )
        // Already off: nothing changes.
        val off = lora { it.tx_enabled = false }
        assertTrue(ChannelLinkWarnings.forRadio(off, off).isEmpty())
    }

    @Test
    fun dutyCycleOverrideIgnoredNodesAndFrequencyOffsetAreCalledOut() {
        val incoming = lora {
            it.override_duty_cycle = true
            it.ignore_incoming = listOf(1, 2, 3)
            it.frequency_offset = 12.5f
        }
        assertEquals(
            listOf(ForRadio.DutyCycleOverridden, ForRadio.IgnoresNodes(3), ForRadio.FrequencyOffset(0f, 12.5f)),
            ChannelLinkWarnings.forRadio(current, incoming),
        )
        // The same ignore list as the radio already has is no change.
        val ignoring = lora { it.ignore_incoming = listOf(7) }
        assertTrue(ChannelLinkWarnings.forRadio(ignoring, ignoring).isEmpty())
    }

    @Test
    fun serialOnlyAndFanChangesAreShown() {
        assertEquals(
            listOf<ForRadio>(ForRadio.SerialOnly),
            ChannelLinkWarnings.forRadio(current, lora { it.serial_hal_only = true }),
        )
        assertEquals(
            listOf<ForRadio>(ForRadio.AmplifierFanOff),
            ChannelLinkWarnings.forRadio(current, lora { it.pa_fan_disabled = true }),
        )
    }

    @Test
    fun unchangedOrSaferValuesAreNotFlagged() {
        val fanOff = lora {
            it.pa_fan_disabled = true
            it.serial_hal_only = true
        }
        assertTrue(ChannelLinkWarnings.forRadio(fanOff, fanOff).isEmpty())
        // Turning the fan back on, or leaving serial-only mode, is no risk.
        assertTrue(ChannelLinkWarnings.forRadio(fanOff, current).isEmpty())
    }

    @Test
    fun anOrdinaryReplaceLinkSaysNothingAboutTheAmplifierAndKeepsTheRadiosMode() {
        val radio = lora { it.fem_lna_mode = Config.LoRaConfig.FEM_LNA_Mode.ENABLED }
        for (mode in Config.LoRaConfig.FEM_LNA_Mode.entries) {
            val link = lora { it.fem_lna_mode = mode }
            assertTrue(ChannelLinkWarnings.forRadio(current, link).isEmpty(), "$mode")
            assertEquals(radio.fem_lna_mode, ChannelLinkWarnings.keepingRadioAmplifier(link, radio).fem_lna_mode)
        }
        // With no radio settings to go by, the link's is left as it is.
        val link = lora { it.fem_lna_mode = Config.LoRaConfig.FEM_LNA_Mode.ENABLED }
        assertEquals(link, ChannelLinkWarnings.keepingRadioAmplifier(link, null))
    }
}
