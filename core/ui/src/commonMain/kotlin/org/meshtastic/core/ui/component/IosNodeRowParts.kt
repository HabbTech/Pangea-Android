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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.meshtastic.core.model.NodeSecurityIndicator
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosColors
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.brandGreen
import org.meshtastic.core.ui.ios.brandOrange
import org.meshtastic.core.ui.ios.brandRed
import org.meshtastic.proto.Config

/** iOS's compact signal meter (a linear gauge): a bar running from red to green with a dot at [quality]. */
@Composable
internal fun IosSignalGauge(quality: Quality, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val stops = listOf(c.brandRed, c.brandOrange, c.systemYellow, c.brandGreen)
    val fraction = quality.ordinal / (Quality.entries.size - 1).toFloat()
    Canvas(modifier.height(GaugeDot)) {
        val bar = GaugeBar.toPx()
        val dot = size.height
        drawRoundRect(
            Brush.horizontalGradient(stops),
            topLeft = Offset(0f, (size.height - bar) / 2),
            size = Size(size.width, bar),
            cornerRadius = CornerRadius(bar / 2),
        )
        // The dot sits on the bar in the bar's colour there, ringed in the page's colour to stand off it.
        val centre = Offset(dot / 2 + (size.width - dot) * fraction, size.height / 2)
        drawCircle(c.background, radius = dot / 2 + GaugeRing.toPx(), center = centre)
        drawCircle(gradientColour(stops, fraction), radius = dot / 2, center = centre)
    }
}

/** The colour [fraction] of the way along evenly spaced [stops]. */
private fun gradientColour(stops: List<Color>, fraction: Float): Color {
    val scaled = fraction.coerceIn(0f, 1f) * (stops.size - 1)
    val index = scaled.toInt().coerceAtMost(stops.size - 2)
    return lerp(stops[index], stops[index + 1], scaled - index)
}

/** The iPhone's symbol and colour for each security state (`NodeSecurityIndicator.glyph`). */
internal fun NodeSecurityIndicator.iosGlyph(c: IosColors): Pair<ImageVector, Color> = when (this) {
    NodeSecurityIndicator.KEY_MISMATCH -> IosIcons.KeySlash to c.brandRed
    NodeSecurityIndicator.VERIFIED_CONTACT -> IosIcons.PersonShield to c.brandGreen
    NodeSecurityIndicator.SIGNED_NODE -> IosIcons.RadioShield to c.brandGreen
    NodeSecurityIndicator.PUBLIC_KEY -> IosIcons.LockFill to c.brandGreen
    NodeSecurityIndicator.NO_PUBLIC_KEY -> IosIcons.LockOpenFill to c.systemYellow
}

/** The iPhone's symbol for each role (`DeviceRoles.systemName`); a role it has none for gets its "figure". */
internal fun Config.DeviceConfig.Role.iosIcon(): ImageVector = when (this) {
    Config.DeviceConfig.Role.CLIENT -> IosIcons.AppsIphone

    Config.DeviceConfig.Role.CLIENT_MUTE -> IosIcons.SpeakerSlash

    Config.DeviceConfig.Role.ROUTER,
    Config.DeviceConfig.Role.ROUTER_LATE,
    Config.DeviceConfig.Role.REPEATER,
    -> IosIcons.WifiRouter

    Config.DeviceConfig.Role.TRACKER -> IosIcons.MapPinEllipseCircle

    Config.DeviceConfig.Role.SENSOR -> IosIcons.Sensor

    Config.DeviceConfig.Role.TAK -> IosIcons.ShieldCheckered

    Config.DeviceConfig.Role.TAK_TRACKER -> IosIcons.Dog

    Config.DeviceConfig.Role.CLIENT_HIDDEN -> IosIcons.EyeSlash

    Config.DeviceConfig.Role.LOST_AND_FOUND -> IosIcons.MapOutline

    Config.DeviceConfig.Role.CLIENT_BASE -> IosIcons.House

    else -> IosIcons.FigureWalk
}

private val GaugeBar = 5.dp
private val GaugeDot = 10.dp
private val GaugeRing = 2.dp
