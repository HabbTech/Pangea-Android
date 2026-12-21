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
package org.meshtastic.feature.messaging.pangea

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.NodeSecurityIndicator
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.location_sharing
import org.meshtastic.core.resources.pangea_channels_help_title
import org.meshtastic.core.resources.pangea_contacts
import org.meshtastic.core.resources.pangea_direct_help_title
import org.meshtastic.core.resources.pangea_favorites
import org.meshtastic.core.resources.pangea_help_channel_icons
import org.meshtastic.core.resources.pangea_help_channel_index
import org.meshtastic.core.resources.pangea_help_favorites_text
import org.meshtastic.core.resources.pangea_help_location_channel_text
import org.meshtastic.core.resources.pangea_help_long_press
import org.meshtastic.core.resources.pangea_help_long_press_text
import org.meshtastic.core.resources.pangea_help_primary_channel
import org.meshtastic.core.resources.pangea_help_primary_channel_text
import org.meshtastic.core.resources.pangea_show_help
import org.meshtastic.core.resources.security
import org.meshtastic.core.resources.security_icon_help_title
import org.meshtastic.core.ui.component.SecurityState
import org.meshtastic.core.ui.component.helpText
import org.meshtastic.core.ui.component.iosColor
import org.meshtastic.core.ui.component.iosGlyph
import org.meshtastic.core.ui.component.iosIcon
import org.meshtastic.core.ui.component.title
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosFloatingButtonAboveBar
import org.meshtastic.core.ui.ios.IosFloatingButtonEdge
import org.meshtastic.core.ui.ios.IosGlassIconButton
import org.meshtastic.core.ui.ios.IosHelpItem
import org.meshtastic.core.ui.ios.IosHelpSheet
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosSection
import org.meshtastic.core.ui.ios.LocalIosBottomInset
import org.meshtastic.core.ui.ios.brandGreen

/**
 * What the Channels list's marks mean, as the iPhone app's Channels Help: the number on a channel's circle, the mark on
 * the channel that carries positions, and the four locks.
 */
@Composable
internal fun ChannelsHelpSheet(onDismiss: () -> Unit) {
    val c = Ios.colors
    IosHelpSheet(title = stringResource(Res.string.pangea_channels_help_title), onDismissRequest = onDismiss) {
        IosSection(header = stringResource(Res.string.pangea_help_channel_index)) {
            IosHelpItem(
                title = stringResource(Res.string.pangea_help_primary_channel),
                subtitle = stringResource(Res.string.pangea_help_primary_channel_text),
            ) {
                ChannelNumberAvatar(index = 0, size = 40.dp)
            }
        }
        IosSection(header = stringResource(Res.string.pangea_help_channel_icons)) {
            IosHelpItem(
                title = stringResource(Res.string.location_sharing),
                subtitle = stringResource(Res.string.pangea_help_location_channel_text),
            ) {
                HelpSymbol(IosIcons.LocationFill, c.brandGreen)
            }
        }
        IosSection(header = stringResource(Res.string.security_icon_help_title)) {
            SecurityState.entries.forEach { state ->
                IosHelpItem(
                    title = stringResource(state.descriptionResId),
                    subtitle = stringResource(state.helpTextResId),
                ) {
                    HelpSymbol(state.iosIcon, state.iosColor())
                }
            }
        }
    }
}

/**
 * What the Contacts list's marks mean, as the iPhone app's Direct Messages Help: favourites, the long press, and the
 * five security states in the iPhone's order.
 */
@Composable
internal fun DirectMessagesHelpSheet(onDismiss: () -> Unit) {
    val c = Ios.colors
    IosHelpSheet(title = stringResource(Res.string.pangea_direct_help_title), onDismissRequest = onDismiss) {
        IosSection(header = stringResource(Res.string.pangea_contacts)) {
            IosHelpItem(
                title = stringResource(Res.string.pangea_favorites),
                subtitle = stringResource(Res.string.pangea_help_favorites_text),
            ) {
                HelpSymbol(IosIcons.StarFill, c.systemYellow)
            }
            IosHelpItem(
                title = stringResource(Res.string.pangea_help_long_press),
                subtitle = stringResource(Res.string.pangea_help_long_press_text),
            ) {
                HelpSymbol(IosIcons.HandTap, c.label)
            }
        }
        IosSection(header = stringResource(Res.string.security)) {
            SECURITY_ORDER.forEach { state ->
                val (icon, tint) = state.iosGlyph(c)
                IosHelpItem(title = stringResource(state.title), subtitle = stringResource(state.helpText)) {
                    HelpSymbol(icon, tint)
                }
            }
        }
    }
}

/** iOS's help button, floating at the foot of a list above the tab bar; a tap opens [sheet]. */
@Composable
internal fun FloatingHelp(sheet: @Composable (onDismiss: () -> Unit) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    IosGlassIconButton(
        icon = IosIcons.QuestionCircle,
        contentDescription = stringResource(Res.string.pangea_show_help),
        onClick = { open = true },
        tint = Ios.colors.tint,
        modifier =
        modifier.padding(
            start = IosFloatingButtonEdge,
            bottom = LocalIosBottomInset.current + IosFloatingButtonAboveBar,
        ),
    )
    if (open) sheet { open = false }
}

/** A help entry's symbol at iOS's title-3 size. */
@Composable
private fun HelpSymbol(icon: ImageVector, tint: Color) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
}

/** The iPhone's order in its lock legend: strongest trust first, the warning last. */
private val SECURITY_ORDER =
    listOf(
        NodeSecurityIndicator.VERIFIED_CONTACT,
        NodeSecurityIndicator.SIGNED_NODE,
        NodeSecurityIndicator.PUBLIC_KEY,
        NodeSecurityIndicator.NO_PUBLIC_KEY,
        NodeSecurityIndicator.KEY_MISMATCH,
    )
