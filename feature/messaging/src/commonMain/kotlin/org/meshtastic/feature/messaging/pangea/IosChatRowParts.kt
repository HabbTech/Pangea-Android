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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.Contact
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.pangea_encrypted
import org.meshtastic.core.resources.pangea_no_public_key
import org.meshtastic.core.resources.pangea_public_key_mismatch
import org.meshtastic.core.ui.icon.KeyOff
import org.meshtastic.core.ui.icon.Lock
import org.meshtastic.core.ui.icon.LockOpen
import org.meshtastic.core.ui.icon.MeshtasticIcons
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.brandGreen
import org.meshtastic.core.ui.ios.brandRed
import org.meshtastic.core.ui.ios.brightened

/**
 * Before a contact's name in Expert Mode, as on the iPhone app: a green lock when the other radio has a key, a red
 * crossed key when that key has changed, a yellow open lock when it has none.
 */
@Composable
internal fun RowScope.ContactKeyIcon(contact: Contact) {
    val hasKey = contact.hasPublicKey ?: return
    val c = Ios.colors
    val (icon, tint, label) =
        when {
            contact.keyMismatch -> Triple(MeshtasticIcons.KeyOff, c.brandRed, Res.string.pangea_public_key_mismatch)
            hasKey -> Triple(MeshtasticIcons.Lock, c.brandGreen, Res.string.pangea_encrypted)
            else -> Triple(MeshtasticIcons.LockOpen, c.systemYellow, Res.string.pangea_no_public_key)
        }
    Icon(icon, contentDescription = stringResource(label), tint = tint, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(11.dp))
}

/** A channel in Expert Mode: its slot number on an orange circle, as on the iPhone app. */
@Composable
internal fun ChannelNumberAvatar(index: Int, size: Dp = AvatarSize, brighten: Boolean = true) {
    // iOS: the accent fill, with `.brightness(0.2)` in the list but not at the top of the chat, and the number as
    // large as the circle allows.
    val fill = Ios.colors.tintFill.let { if (brighten) it.brightened(IOS_BRIGHTEN) else it }
    Box(Modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        val digit = NUMBER_SIZE_SP * (size / AvatarSize)
        Text(index.toString(), style = Ios.type.title1.copy(fontSize = digit.sp), color = Color.White)
    }
}

/** The number's size in the list's 46 dp circle. */
private const val NUMBER_SIZE_SP = 31f
