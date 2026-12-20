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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.pangea.LinkName
import org.meshtastic.core.model.pangea.PangeaCode
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.add
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.pangea_add_contact_caution
import org.meshtastic.core.resources.pangea_add_contact_question
import org.meshtastic.core.resources.pangea_add_contact_question_code
import org.meshtastic.core.resources.pangea_error_not_connected
import org.meshtastic.core.resources.pangea_error_own_code
import org.meshtastic.core.resources.pangea_error_send_failed
import org.meshtastic.core.resources.pangea_reaching_body
import org.meshtastic.core.resources.pangea_reaching_title
import org.meshtastic.core.resources.pangea_try_again
import org.meshtastic.core.resources.pangea_unreachable_body
import org.meshtastic.core.resources.pangea_unreachable_title
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosActivityIndicator
import org.meshtastic.core.ui.ios.IosButton
import org.meshtastic.core.ui.ios.IosButtonStyle
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.iosPressable

/** A tinted panel under the code field: how reaching someone is going, or a question about them. */
@Composable
internal fun StatusCard(tint: Color, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(NewMessageCardShape).background(tint.copy(alpha = STATUS_TINT)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/**
 * Asked before a link can put someone's key on the radio. Anyone can make a link with any name and code in it, so the
 * user decides, not the link.
 */
@Composable
internal fun ConfirmCard(invite: PangeaCode.Invite, onAdd: () -> Unit, onCancel: () -> Unit) {
    val c = Ios.colors
    StatusCard(tint = c.systemOrange) {
        Text(confirmQuestion(invite), style = Ios.type.headline, color = c.label)
        Text(stringResource(Res.string.pangea_add_contact_caution), style = Ios.type.footnote, color = c.secondaryLabel)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val bold = Ios.type.subheadline.copy(fontWeight = FontWeight.Bold)
            IosButton(
                text = stringResource(Res.string.add),
                onClick = onAdd,
                textStyle = bold,
                fullWidth = false,
                modifier = Modifier.height(ConfirmButtonHeight),
            )
            IosButton(
                text = stringResource(Res.string.cancel),
                onClick = onCancel,
                style = IosButtonStyle.Tinted,
                textStyle = bold,
                fullWidth = false,
                modifier = Modifier.height(ConfirmButtonHeight),
            )
        }
    }
}

/**
 * "Add Alice (@4KQ2-F9MX) as a contact?" The name is the link's, so it's kept to one short line: it can't push the real
 * code out of view or reorder it.
 */
@Composable
internal fun confirmQuestion(invite: PangeaCode.Invite): String {
    val name = invite.displayName?.let(LinkName::oneLine).orEmpty()
    return if (name.isEmpty()) {
        stringResource(Res.string.pangea_add_contact_question_code, invite.code)
    } else {
        stringResource(Res.string.pangea_add_contact_question, name, invite.code)
    }
}

@Composable
internal fun ResolveStatus(resolve: ResolveState, onRetry: () -> Unit) {
    when (resolve) {
        is ResolveState.Reaching -> ReachingCard(resolve.code)

        is ResolveState.Unreachable -> UnreachableCard(resolve.code, onRetry)

        is ResolveState.Failed ->
            StatusCard(tint = Ios.colors.systemOrange) {
                StatusHeadline(IosIcons.WarningFill, stringResource(resolve.reason.message), Ios.type.subheadline)
            }

        ResolveState.Idle,
        is ResolveState.Confirming,
        is ResolveState.Ready,
        -> Unit
    }
}

@Composable
internal fun ReachingCard(code: String) {
    val c = Ios.colors
    StatusCard(tint = c.tint) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IosActivityIndicator(color = c.secondaryLabel, size = 20.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.pangea_reaching_title, code), style = Ios.type.headline, color = c.label)
                Text(
                    stringResource(Res.string.pangea_reaching_body),
                    style = Ios.type.footnote,
                    color = c.secondaryLabel,
                )
            }
        }
    }
}

@Composable
internal fun UnreachableCard(code: String, onRetry: () -> Unit) {
    val c = Ios.colors
    StatusCard(tint = c.systemOrange) {
        StatusHeadline(
            IosIcons.RadiowavesSlash,
            stringResource(Res.string.pangea_unreachable_title, code),
            Ios.type.headline,
        )
        Text(stringResource(Res.string.pangea_unreachable_body), style = Ios.type.footnote, color = c.secondaryLabel)
        Text(
            stringResource(Res.string.pangea_try_again),
            style = Ios.type.subheadline.copy(fontWeight = FontWeight.Bold),
            color = c.tint,
            modifier = Modifier.iosPressable(onClick = onRetry),
        )
    }
}

/** A status card's first line: a symbol and what happened. */
@Composable
internal fun StatusHeadline(icon: ImageVector, text: String, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = Ios.colors.label, modifier = Modifier.size(20.dp))
        Text(text, style = style, color = Ios.colors.label)
    }
}

internal val ResolveFailure.message: StringResource
    get() =
        when (this) {
            ResolveFailure.NOT_CONNECTED -> Res.string.pangea_error_not_connected
            ResolveFailure.OWN_CODE -> Res.string.pangea_error_own_code
            ResolveFailure.SEND_FAILED -> Res.string.pangea_error_send_failed
        }

private val ConfirmButtonHeight = 34.dp

private const val STATUS_TINT = 0.1f
