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
package org.meshtastic.feature.messaging.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.pangea.MessageLinkPolicy
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.pangea_open_link_action
import org.meshtastic.core.resources.pangea_open_link_goes_to
import org.meshtastic.core.resources.pangea_open_link_title
import org.meshtastic.core.ui.component.MeshtasticDialog
import org.meshtastic.core.ui.util.LocalAppLinkHandler

/**
 * Decides what a tap on a link inside [content]'s messages does, by [MessageLinkPolicy]: Pangea's own links are acted
 * on inside the app, a web link asks "Open this link?" naming the host it really goes to, phone numbers and e-mail
 * addresses go to the system, and anything else isn't opened.
 */
@Composable
fun MessageLinks(content: @Composable () -> Unit) {
    val system = LocalUriHandler.current
    val openInApp by rememberUpdatedState(LocalAppLinkHandler.current)
    var pendingWeb by remember { mutableStateOf<MessageLinkPolicy.Action.ConfirmWeb?>(null) }
    val handler =
        remember(system) {
            object : UriHandler {
                override fun openUri(uri: String) {
                    if (MessageLinkPolicy.isPangeaLink(uri)) {
                        openInApp(MessageLinkPolicy.fromMessage(uri))
                        return
                    }
                    when (val action = MessageLinkPolicy.action(uri)) {
                        is MessageLinkPolicy.Action.ConfirmWeb -> pendingWeb = action

                        MessageLinkPolicy.Action.Call,
                        MessageLinkPolicy.Action.Mail,
                        -> runCatching { system.openUri(uri) }

                        MessageLinkPolicy.Action.Refuse -> Unit
                    }
                }
            }
        }
    CompositionLocalProvider(LocalUriHandler provides handler, content = content)

    pendingWeb?.let { web ->
        MeshtasticDialog(
            title = stringResource(Res.string.pangea_open_link_title),
            message = stringResource(Res.string.pangea_open_link_goes_to, web.host),
            confirmText = stringResource(Res.string.pangea_open_link_action),
            onConfirm = {
                pendingWeb = null
                runCatching { system.openUri(web.url) }
            },
            dismissText = stringResource(Res.string.cancel),
            onDismiss = { pendingWeb = null },
        )
    }
}
