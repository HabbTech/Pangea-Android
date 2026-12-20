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
package org.meshtastic.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.common.util.DateFormatter
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeSecurityIndicator
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.mqtt
import org.meshtastic.core.resources.pangea_channel
import org.meshtastic.core.resources.pangea_hops_away
import org.meshtastic.core.resources.pangea_logs_label
import org.meshtastic.core.resources.pangea_radio_connected
import org.meshtastic.core.resources.pangea_role_value
import org.meshtastic.core.resources.pangea_signal_value
import org.meshtastic.core.resources.pangea_unheard_current_lora
import org.meshtastic.core.resources.pangea_unmonitored
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.brandGreen
import org.meshtastic.core.ui.ios.brandOrange
import org.meshtastic.core.ui.ios.brandPrimary
import org.meshtastic.core.ui.ios.brandSecondary
import org.meshtastic.core.ui.util.LocalModemPreset

/**
 * The lines beside a radio's picture in Expert Mode's Nodes list, in the iPhone app's order (`NodeListItem`): the name
 * with its security symbol and a favourite's star, its status, "Connected" for ours, when it was last heard, a radio
 * not heard on the current LoRa settings, its role, an unmonitored radio, how far and which way it is, its channel and
 * MQTT, which logs it has, and how many hops away it is or, for a direct neighbour, how strong its signal is.
 *
 * Two of iOS's lines are not here: Store & Forward routers, and the detection-sensor and trace-route marks on the Logs
 * line. This list has no record of any of the three to read them from.
 *
 * @param distance How far [node] is from our radio, already in the user's units; null for our own or unknown.
 * @param bearing The compass bearing to [node] from our radio, with [distance].
 */
@Suppress("CyclomaticComplexMethod")
@Composable
internal fun ColumnScope.IosNodeLines(
    node: Node,
    name: String,
    roleLabel: String,
    isThisNode: Boolean,
    isConnected: Boolean,
    distance: String?,
    bearing: Int?,
) {
    val c = Ios.colors
    NameLine(node, name, isThisNode)
    node.nodeStatus?.takeIf { it.isNotBlank() }?.let { StatusLine(it) }
    if (isThisNode && isConnected) {
        Line(IosIcons.AntennaCircleTwoTone, c.brandGreen, stringResource(Res.string.pangea_radio_connected))
    }
    if (node.lastHeard > 0) {
        Line(
            icon = if (node.isOnline) IosIcons.CheckCircleTwoTone else IosIcons.MoonCircleTwoTone,
            tint = if (node.isOnline) c.brandGreen else c.brandOrange,
            text = DateFormatter.formatDateTimeNumericFullYear(node.lastHeard * MILLIS),
        )
    }
    if (!isThisNode && node.isUnheardOnCurrentLora) {
        Line(IosIcons.RadiowavesSlash, c.brandSecondary, stringResource(Res.string.pangea_unheard_current_lora))
    }
    Line(node.user.role.iosIcon(), c.label, stringResource(Res.string.pangea_role_value, roleLabel))
    if (node.user.is_unmessagable == true) {
        Line(IosIcons.PhoneSlash, c.label, stringResource(Res.string.pangea_unmonitored))
    }
    if (!isThisNode && distance != null) DistanceLine(distance, bearing)
    val showMqtt = node.viaMqtt && !isThisNode
    if (node.channel > 0 || showMqtt) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (node.channel > 0) ChannelLine(node.channel)
            if (showMqtt) Line(IosIcons.DotRadiowavesUpForward, c.label, stringResource(Res.string.mqtt))
        }
    }
    // iOS shows the line for a radio with positions or environment readings on file; device metrics alone add a mark.
    val hasPosition = node.validPosition != null
    val hasLogs = hasPosition || node.hasEnvironmentMetrics
    if (hasLogs) LogsLine(node.batteryLevel != null, hasPosition, node.hasEnvironmentMetrics)
    val snr = node.snrOrNull?.takeIf { it != 0f }
    when {
        node.hopsAway > 0 -> HopsLine(node.hopsAway)
        snr != null && !node.viaMqtt -> SignalLine(node, snr, Modifier.padding(top = if (hasLogs) 0.dp else 15.dp))
    }
}

/**
 * The name in the iPhone app's `Color.primary`, after the radio's security symbol, with a favourite's star at the end.
 */
@Composable
private fun NameLine(node: Node, name: String, isThisNode: Boolean) {
    val c = Ios.colors
    val (icon, tint) = NodeSecurityIndicator.of(node, isOwnNode = isThisNode).iosGlyph(c)
    Row(verticalAlignment = Alignment.CenterVertically) {
        LineIcon(icon, tint)
        Text(
            name,
            style = Ios.type.callout,
            color = c.brandPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (node.isFavorite) {
            Icon(IosIcons.StarFill, contentDescription = null, tint = c.systemYellow, modifier = Modifier.size(22.dp))
        }
    }
}

/** What the radio's owner wrote as its status: up to two lines under the name, in the name's colour. */
@Composable
private fun StatusLine(status: String) {
    val c = Ios.colors
    Row(verticalAlignment = Alignment.Top) {
        LineIcon(IosIcons.DocText, c.brandSecondary)
        Text(status, style = Ios.type.callout, color = c.brandPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** How far the radio is and which way: the distance, then an arrow turned to the bearing and the bearing in degrees. */
@Composable
private fun DistanceLine(distance: String, bearing: Int?) {
    val c = Ios.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Line(IosIcons.Measurement, c.label, distance)
        if (bearing != null) {
            Icon(
                IosIcons.LocationNorth,
                contentDescription = null,
                tint = c.label,
                modifier = Modifier.size(17.dp).rotate(bearing.toFloat()),
            )
            Text("$bearing°", style = Ios.type.callout, color = c.systemGray, maxLines = 1)
        }
    }
}

/** iOS's numbered `circle.fill` symbol and the word Channel: the channel the radio was heard on, when not the first. */
@Composable
private fun ChannelLine(channel: Int) {
    val c = Ios.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 8.dp).width(30.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(c.label), contentAlignment = Alignment.Center) {
                Text(
                    channel.toString(),
                    style = Ios.type.caption1.copy(fontWeight = FontWeight.SemiBold),
                    color = c.background,
                    maxLines = 1,
                )
            }
        }
        Text(stringResource(Res.string.pangea_channel), style = Ios.type.callout, color = c.systemGray, maxLines = 1)
    }
}

/** "Logs:" and a mark for each kind the radio has: device metrics, positions, environment readings. */
@Composable
private fun LogsLine(deviceMetrics: Boolean, positions: Boolean, environment: Boolean) {
    val c = Ios.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Line(IosIcons.Scroll, c.label, stringResource(Res.string.pangea_logs_label))
        if (deviceMetrics) LogMark(IosIcons.FlipPhone)
        if (positions) LogMark(IosIcons.MapPinEllipse)
        if (environment) LogMark(IosIcons.CloudSunRain)
    }
}

@Composable
private fun LogMark(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = Ios.colors.label, modifier = Modifier.size(19.dp))
}

/** "Hops Away:" and iOS's numbered square symbol, a size up from the line's text. */
@Composable
private fun HopsLine(hops: Int) {
    val c = Ios.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Line(IosIcons.Hare, c.label, stringResource(Res.string.pangea_hops_away))
        Box(
            Modifier.size(HopsSquare).border(1.7.dp, c.label, RoundedCornerShape(4.5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                hops.toString(),
                style = Ios.type.subheadline.copy(fontWeight = FontWeight.Medium),
                color = c.label,
                maxLines = 1,
            )
        }
    }
}

/** A direct neighbour's signal, as iOS's compact meter: the rating in words, then the gauge. */
@Composable
private fun SignalLine(node: Node, snr: Float, modifier: Modifier = Modifier) {
    val quality = determineSignalQuality(snr, LocalModemPreset.current, node.rssiOrNull)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Line(
            IosIcons.RadiowavesLeftRight,
            Ios.colors.label,
            stringResource(Res.string.pangea_signal_value, stringResource(quality.nameRes)),
        )
        Spacer(Modifier.width(8.dp))
        IosSignalGauge(quality, Modifier.weight(1f))
    }
}

/** One line: a symbol in iOS's 30 pt column, then the words in grey. */
@Composable
private fun Line(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LineIcon(icon, tint)
        Text(
            text,
            style = Ios.type.callout,
            color = Ios.colors.systemGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LineIcon(icon: ImageVector, tint: Color) {
    // iOS centres each symbol in a 30 pt column and starts the words 8 pt after it.
    Box(Modifier.padding(end = 8.dp).width(30.dp), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

private const val MILLIS = 1000L
private val HopsSquare = 21.dp
