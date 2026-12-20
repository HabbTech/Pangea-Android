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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.model.pangea.GroupInvite
import org.meshtastic.core.model.pangea.LinkName
import org.meshtastic.core.model.pangea.PangeaCode
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.cancel
import org.meshtastic.core.resources.pangea_code_looks_wrong
import org.meshtastic.core.resources.pangea_code_placeholder
import org.meshtastic.core.resources.pangea_contacts
import org.meshtastic.core.resources.pangea_contacts_empty
import org.meshtastic.core.resources.pangea_message_someone_title
import org.meshtastic.core.resources.pangea_new_message
import org.meshtastic.core.resources.pangea_remove_contact_question
import org.meshtastic.core.resources.pangea_remove_from_contacts
import org.meshtastic.core.resources.pangea_scan_not_pangea
import org.meshtastic.core.resources.pangea_scan_qr
import org.meshtastic.core.resources.pangea_start_chat
import org.meshtastic.core.ui.component.MeshtasticDialog
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosButton
import org.meshtastic.core.ui.ios.IosContextMenuOffset
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosInset
import org.meshtastic.core.ui.ios.IosMenu
import org.meshtastic.core.ui.ios.IosMenuItem
import org.meshtastic.core.ui.ios.IosRuleThickness
import org.meshtastic.core.ui.ios.IosSheet
import org.meshtastic.core.ui.ios.IosTextField
import org.meshtastic.core.ui.ios.iosPressable
import org.meshtastic.core.ui.ios.rule
import org.meshtastic.core.ui.util.LocalBarcodeScannerProvider
import org.meshtastic.core.ui.util.LocalBarcodeScannerSupported

/**
 * New Message, as on the Pangea iPhone app: "Message someone" with the @code field (scan a QR code from its button, or
 * paste a code or link into it) and **Start Chat**; a question before anyone a link named is added; how reaching them
 * is going; your saved contacts; then your own code with **Share** and **Show QR**, so it's one tap to give it to a
 * friend.
 */
@Suppress("ModifierMissing", "LongMethod")
@Composable
fun NewMessageSheet(viewModel: PangeaChatsViewModel, onOpenChat: (String) -> Unit, onDismiss: () -> Unit) {
    val resolve by viewModel.resolve.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val myCode by viewModel.myCode.collectAsStateWithLifecycle()
    val prefill by viewModel.prefill.collectAsStateWithLifecycle()

    val openChat by rememberUpdatedState(onOpenChat)
    LaunchedEffect(resolve) {
        (resolve as? ResolveState.Ready)?.let {
            viewModel.closeNewMessage()
            openChat(it.contactKey)
        }
    }
    val close = {
        viewModel.closeNewMessage()
        onDismiss()
    }

    var text by rememberSaveable { mutableStateOf("") }
    var scanError by rememberSaveable { mutableStateOf(false) }
    // Whoever the sheet was opened on, a scan or a tapped contact fills the field with their code.
    LaunchedEffect(prefill) { prefill?.let { text = it.code } }
    val parsed = prefill ?: remember(text) { PangeaCode.invite(text) }
    val busy = resolve is ResolveState.Reaching
    val start = { parsed?.let(viewModel::open) }

    IosSheet(
        title = stringResource(Res.string.pangea_new_message),
        cancelLabel = stringResource(Res.string.cancel),
        onDismissRequest = close,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = IosInset),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            CodeEntry(
                text = text,
                onTextChange = { typed ->
                    text = typed
                    scanError = false
                    // Typing replaces whatever a scan or link filled in.
                    if (prefill != null && typed != prefill?.code) viewModel.clearPrefill()
                },
                parsed = parsed,
                busy = busy,
                // Opened on nobody in particular, the field is ready to type in, as on iOS.
                focusOnOpen = prefill == null,
                scanError = scanError,
                onScan = { contents ->
                    when {
                        GroupInvite.fromLink(contents) != null -> {
                            close()
                            viewModel.offerLink(contents)
                        }

                        else -> {
                            val scanned = PangeaCode.scannedInvite(contents)
                            scanError = scanned == null
                            scanned?.let(viewModel::open)
                        }
                    }
                },
                onStart = { start() },
            )
            (resolve as? ResolveState.Confirming)?.let { confirming ->
                ConfirmCard(
                    invite = confirming.invite,
                    onAdd = viewModel::addLinkContact,
                    // Not added: what's left is just their code, which can still be tried as typed.
                    onCancel = viewModel::clearPrefill,
                )
            }
            ResolveStatus(resolve, onRetry = { start() })
            ContactsCard(
                contacts = contacts,
                enabled = !busy,
                contactKey = viewModel::dmContactKey,
                onOpen = { viewModel.open(PangeaCode.Invite(it.num)) },
                onRemove = { viewModel.setContact(it.num, saved = false, radioName = null) },
            )
            myCode?.let { (code, link) -> MyCodeCard(code, link) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun CodeEntry(
    text: String,
    onTextChange: (String) -> Unit,
    parsed: PangeaCode.Invite?,
    busy: Boolean,
    focusOnOpen: Boolean,
    scanError: Boolean,
    onScan: (String) -> Unit,
    onStart: () -> Unit,
) {
    val scanner = LocalBarcodeScannerProvider.current { contents -> contents?.let(onScan) }
    val canScan = LocalBarcodeScannerSupported.current
    val c = Ios.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // Once the sheet has had a frame to put the field on screen.
        if (focusOnOpen) {
            withFrameNanos {}
            runCatching { focus.requestFocus() }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.pangea_message_someone_title), style = Ios.type.headline, color = c.label)
        IosTextField(
            value = text,
            onValueChange = { if (!busy) onTextChange(it) },
            placeholder = stringResource(Res.string.pangea_code_placeholder),
            modifier = Modifier.height(CodeFieldHeight),
            // iOS's `.background.secondary`, the fill of a field or card on a sheet.
            containerColor = c.secondaryFill,
            focusRequester = focus,
            textStyle = Ios.type.body.copy(fontFamily = FontFamily.Monospace, fontSize = 19.sp),
            keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onStart() }),
            trailing =
            if (canScan) {
                {
                    Icon(
                        IosIcons.QrViewfinder,
                        contentDescription = stringResource(Res.string.pangea_scan_qr),
                        tint = c.tint,
                        modifier = Modifier.size(26.dp).iosPressable(enabled = !busy, onClick = scanner::startScan),
                    )
                }
            } else {
                null
            },
        )
        val name = parsed?.displayName?.let(LinkName::oneLine).orEmpty()
        when {
            // The name is whatever the link or QR code says, so nothing here vouches for it.
            name.isNotEmpty() -> EntryNote(IosIcons.PersonCropCircle, name, c.secondaryLabel, Ios.type.body)

            text.isNotEmpty() && parsed == null && PangeaCode.looksComplete(text) ->
                EntryNote(
                    IosIcons.ExclamationCircle,
                    stringResource(Res.string.pangea_code_looks_wrong),
                    c.systemOrange,
                    Ios.type.footnote,
                )
        }
        if (scanError) {
            EntryNote(
                IosIcons.ExclamationCircle,
                stringResource(Res.string.pangea_scan_not_pangea),
                c.systemOrange,
                Ios.type.footnote,
            )
        }
        IosButton(
            text = stringResource(Res.string.pangea_start_chat),
            onClick = onStart,
            enabled = parsed != null && !busy,
            large = true,
        )
    }
}

/** A line under the code field: a small symbol and what it says, as SwiftUI's `Label`. */
@Composable
private fun EntryNote(icon: ImageVector, text: String, color: Color, style: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(style.fontSize.value.dp + 3.dp))
        Text(text, style = style, color = color, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContactRow(
    person: PangeaPerson,
    contactKey: String,
    enabled: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = Ios.colors
    var menu by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .combinedClickable(enabled = enabled, onClick = onOpen, onLongClick = { menu = true })
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IosChatAvatar(
                contactKey = contactKey,
                shortName = person.shortName,
                longName = person.name,
                nodeColor = person.colorArgb?.let(::Color),
                size = ContactAvatarSize,
            )
            Text(
                person.name,
                style = Ios.type.body,
                color = c.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                IosIcons.ChevronRight,
                contentDescription = null,
                tint = c.tertiaryLabel,
                modifier = Modifier.size(13.dp),
            )
        }
        IosMenu(expanded = menu, onDismissRequest = { menu = false }, offset = IosContextMenuOffset) {
            IosMenuItem(
                text = stringResource(Res.string.pangea_remove_from_contacts),
                icon = IosIcons.MinusCircle,
                destructive = true,
                onClick = {
                    menu = false
                    onRemove()
                },
            )
        }
    }
}

internal val NewMessageCardShape = RoundedCornerShape(14.dp)
private val CodeFieldHeight = 57.dp
private val ContactAvatarSize = 36.dp

/**
 * "Contacts": the people saved from their profiles, each with their picture, name and an arrow. Tapping one reaches
 * them by code, as if it were typed: the chat opens at once when the phone has their key, and swaps keys first when it
 * doesn't, so nothing goes out on the public channel. Holding one offers Remove from Contacts.
 */
@Composable
internal fun ContactsCard(
    contacts: List<PangeaPerson>,
    enabled: Boolean,
    contactKey: (Long) -> String,
    onOpen: (PangeaPerson) -> Unit,
    onRemove: (PangeaPerson) -> Unit,
) {
    val c = Ios.colors
    var removing by remember { mutableStateOf<PangeaPerson?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.pangea_contacts), style = Ios.type.headline, color = c.label)
        if (contacts.isEmpty()) {
            Text(stringResource(Res.string.pangea_contacts_empty), style = Ios.type.footnote, color = c.secondaryLabel)
        } else {
            Column(Modifier.fillMaxWidth().clip(NewMessageCardShape).background(c.secondaryFill)) {
                contacts.forEachIndexed { index, person ->
                    if (index > 0) {
                        Box(
                            Modifier.padding(horizontal = 16.dp)
                                .fillMaxWidth()
                                .height(IosRuleThickness)
                                .background(c.rule),
                        )
                    }
                    ContactRow(
                        person = person,
                        contactKey = contactKey(person.num),
                        enabled = enabled,
                        onOpen = { onOpen(person) },
                        onRemove = { removing = person },
                    )
                }
            }
        }
    }
    removing?.let { person ->
        MeshtasticDialog(
            title = stringResource(Res.string.pangea_remove_contact_question, person.name),
            confirmText = stringResource(Res.string.pangea_remove_from_contacts),
            confirmDestructive = true,
            onConfirm = {
                onRemove(person)
                removing = null
            },
            dismissText = stringResource(Res.string.cancel),
            onDismiss = { removing = null },
        )
    }
}
