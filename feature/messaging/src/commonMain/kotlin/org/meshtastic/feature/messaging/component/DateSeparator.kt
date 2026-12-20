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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.meshtastic.core.common.util.DateFormatter
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.theme.AppTheme

/**
 * The date and time between messages that are far apart ("Dec 7, 2026, 1:09 PM"), so scrolling back through a
 * conversation shows when each stretch of it happened.
 */
@Composable
internal fun DateSeparator(timestampMillis: Long, modifier: Modifier = Modifier) {
    // Pangea: the iPhone app's line, the date and time in small grey type, centred.
    Box(modifier = modifier.fillMaxWidth().padding(top = 24.dp, bottom = 5.dp), contentAlignment = Alignment.Center) {
        Text(
            text = DateFormatter.formatDateTimeAbbreviated(timestampMillis),
            style = Ios.type.caption1,
            color = Ios.colors.systemGray,
        )
    }
}

/**
 * Whether the time is shown above a message, as the iPhone app decides it (`displayTimestamp(aboveMessage:)`): when it
 * came more than an hour after the one before it. The first message of a conversation has none.
 */
internal fun showsTimeAbove(previousMillis: Long?, thisMillis: Long): Boolean =
    previousMillis != null && thisMillis - previousMillis > TIME_HEADER_GAP_MILLIS

private const val TIME_HEADER_GAP_MILLIS = 60 * 60 * 1000L

@PreviewLightDark
@Composable
private fun DateSeparatorPreview() {
    AppTheme { DateSeparator(timestampMillis = 0L) }
}
