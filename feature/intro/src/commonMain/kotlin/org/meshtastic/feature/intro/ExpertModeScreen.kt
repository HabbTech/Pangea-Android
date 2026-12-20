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
package org.meshtastic.feature.intro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.pangea_setup_mode_change_later
import org.meshtastic.core.resources.pangea_setup_mode_expert
import org.meshtastic.core.resources.pangea_setup_mode_expert_desc
import org.meshtastic.core.resources.pangea_setup_mode_standard
import org.meshtastic.core.resources.pangea_setup_mode_standard_desc
import org.meshtastic.core.resources.pangea_setup_mode_title
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.iosLastLine
import org.meshtastic.core.ui.ios.iosPressable
import org.meshtastic.core.ui.theme.AppTheme

/**
 * "How will you use Pangea?", the page after Welcome, as on the Pangea iPhone app (`expertModeView`): two choices,
 * Standard and Expert, each with a line on what it gives. Tapping one sets Expert Mode and moves on, so the page has no
 * Continue button; the rest of setup is the same for both.
 *
 * @param onChoose called with true for Expert and false for Standard.
 */
@Composable
internal fun ExpertModeScreen(onChoose: (expert: Boolean) -> Unit) {
    val c = Ios.colors
    IosSetupSheet {
        Text(
            text = stringResource(Res.string.pangea_setup_mode_title).iosLastLine(),
            style = Ios.type.largeTitle,
            color = c.label,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 22.dp),
        )
        Column(
            modifier = Modifier.widthIn(max = 500.dp).padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ModeChoice(
                icon = IosIcons.MessageOutline,
                title = stringResource(Res.string.pangea_setup_mode_standard),
                subtitle = stringResource(Res.string.pangea_setup_mode_standard_desc),
                onClick = { onChoose(false) },
            )
            ModeChoice(
                icon = IosIcons.WrenchScrewdriver,
                title = stringResource(Res.string.pangea_setup_mode_expert),
                subtitle = stringResource(Res.string.pangea_setup_mode_expert_desc),
                onClick = { onChoose(true) },
            )
            Text(
                text = stringResource(Res.string.pangea_setup_mode_change_later),
                style = Ios.type.footnote,
                color = c.secondaryLabel,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** One of the two choices: a card with its symbol in the tint, a headline, a line under it and a chevron. */
@Composable
private fun ModeChoice(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = Ios.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier =
        Modifier.fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(shape)
            // `secondarySystemGroupedBackground`, which on the sheet's dark background is the raised grey.
            .background(if (c.isDark) c.fieldFill else c.groupedRow)
            .border(HAIRLINE, c.separator, shape)
            .iosPressable(onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.tint, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = Ios.type.headline, color = c.label)
            Text(subtitle, style = Ios.type.subheadline, color = c.secondaryLabel)
        }
        Spacer(Modifier.width(8.dp))
        Icon(IosIcons.ChevronRight, contentDescription = null, tint = c.tertiaryLabel, modifier = Modifier.size(13.dp))
    }
}

private val HAIRLINE = 0.5.dp

@Suppress("PreviewPublic")
@PreviewLightDark
@Composable
fun ExpertModeScreenPreview() {
    AppTheme { Surface { ExpertModeScreen(onChoose = {}) } }
}
