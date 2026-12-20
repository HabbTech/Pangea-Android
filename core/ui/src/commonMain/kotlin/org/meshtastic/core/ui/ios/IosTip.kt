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
package org.meshtastic.core.ui.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val TipArrowWidth = 16.dp
private val TipArrowHeight = 7.dp

/**
 * A tip, as the iPhone app shows them (TipKit with its `PersistentTipStyle`): a grey card with a small arrow at the
 * middle of its top edge pointing at what it is about, the [icon] in the tint, a semibold [title] and the [message]
 * under it in grey. It has no close button; the screen decides how often to show it.
 */
@Composable
fun IosTipCard(icon: ImageVector, title: String, message: String, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val fill = c.secondaryFill
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(
            Modifier.size(width = TipArrowWidth, height = TipArrowHeight).drawBehind {
                val arrow =
                    Path().apply {
                        moveTo(0f, size.height)
                        lineTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        close()
                    }
                drawPath(arrow, fill)
            },
        )
        Row(
            Modifier.fillMaxWidth()
                .clip(IosCardShape)
                .background(fill)
                .padding(start = 18.5.dp, end = 18.5.dp, top = 17.5.dp, bottom = 16.5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon, contentDescription = null, tint = c.tint, modifier = Modifier.size(34.dp))
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = Ios.type.subheadline.copy(fontWeight = FontWeight.SemiBold), color = c.label)
                Text(message, style = Ios.type.subheadline, color = c.secondaryInRow)
            }
        }
    }
}
