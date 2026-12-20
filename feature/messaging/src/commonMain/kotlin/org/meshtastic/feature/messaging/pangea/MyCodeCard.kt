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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.pangea_copy_code
import org.meshtastic.core.resources.pangea_share
import org.meshtastic.core.resources.pangea_show_qr
import org.meshtastic.core.resources.pangea_your_code
import org.meshtastic.core.ui.component.QrDialog
import org.meshtastic.core.ui.icon.QrCode
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosButton
import org.meshtastic.core.ui.ios.IosButtonStyle
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.iosPressable
import org.meshtastic.core.ui.util.createClipEntry
import org.meshtastic.core.ui.util.rememberShareText

/**
 * "Your code": my @code in large monospaced type with a copy button, then **Share** (filled) and **Show QR** (soft).
 * The QR code carries my name and key, so scanning it connects at once.
 */
@Composable
fun MyCodeCard(code: String, link: String, modifier: Modifier = Modifier) {
    var showQr by remember { mutableStateOf(false) }
    val share = rememberShareText()
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val title = stringResource(Res.string.pangea_your_code)
    val c = Ios.colors
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.secondaryFill).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = Ios.type.subheadline, color = c.secondaryLabel)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                code,
                style = Ios.type.title1.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                color = c.label,
                modifier = Modifier.weight(1f),
            )
            Icon(
                IosIcons.DocOnDoc,
                contentDescription = stringResource(Res.string.pangea_copy_code),
                tint = c.tint,
                modifier =
                Modifier.size(24.dp).iosPressable {
                    scope.launch { clipboard.setClipEntry(createClipEntry(code, title)) }
                },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IosButton(
                text = stringResource(Res.string.pangea_share),
                onClick = { share("$code\n$link", title) },
                icon = IosIcons.ShareUp,
                modifier = Modifier.weight(1f).height(48.dp),
            )
            IosButton(
                text = stringResource(Res.string.pangea_show_qr),
                onClick = { showQr = true },
                style = IosButtonStyle.Tinted,
                icon = IosIcons.QrCode,
                modifier = Modifier.weight(1f).height(48.dp),
            )
        }
    }
    if (showQr) QrDialog(title = title, uriString = link, onDismiss = { showQr = false }, subtitle = code)
}
