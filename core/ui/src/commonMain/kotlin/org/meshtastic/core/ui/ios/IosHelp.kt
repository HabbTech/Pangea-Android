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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * A help sheet, as the iPhone app's (`ChannelsHelp`, `DirectMessagesHelp`): a large sheet with a grabber and its
 * [title] at the top, over grouped sections of [IosHelpItem]s that scroll.
 */
@Composable
fun IosHelpSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    IosSheet(title = title, onDismissRequest = onDismissRequest, modifier = modifier, grouped = true, grabber = true) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * One entry in a help sheet (iOS's `HelpItem`): the [symbol] being explained in a 40 pt square, its [title] and what it
 * means.
 */
@Composable
fun IosHelpItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    symbol: @Composable () -> Unit,
) {
    val c = Ios.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = IosInset, vertical = 11.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { symbol() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Ios.type.subheadline.copy(fontWeight = FontWeight.Medium), color = c.label)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = Ios.type.caption2,
                    color = c.secondaryLabel,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
