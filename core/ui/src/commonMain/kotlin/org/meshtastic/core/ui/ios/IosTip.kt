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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.meshtastic.core.repository.UiPrefs
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.close

private val TipArrowWidth = 16.dp
private val TipArrowHeight = 7.dp

/** A link at the end of a tip's message (TipKit's Markdown link): its words and where it goes. */
data class IosTipLink(val text: String, val url: String)

/**
 * A tip, as the iPhone app shows them (TipKit): a grey card with a small arrow at the middle of one edge pointing at
 * what it is about (the top edge, or the bottom with [arrowBelow]), the [icon] in the tint, a semibold [title] and the
 * [message] under it in grey, with an optional [link] after it. [onClose] adds TipKit's close button; a tip in the
 * app's `PersistentTipStyle` has none, and the screen decides how often to show it.
 */
@Composable
fun IosTipCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    arrowBelow: Boolean = false,
    link: IosTipLink? = null,
    onClose: (() -> Unit)? = null,
) {
    val c = Ios.colors
    val fill = c.secondaryFill
    val closeLabel = stringResource(Res.string.close)
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!arrowBelow) TipArrow(fill, pointsDown = false)
        Row(
            Modifier.fillMaxWidth()
                .clip(IosCardShape)
                .background(fill)
                .padding(
                    start = 18.5.dp,
                    end = if (onClose != null) 12.dp else 18.5.dp,
                    top = 17.5.dp,
                    bottom = 16.5.dp,
                ),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon, contentDescription = null, tint = c.tint, modifier = Modifier.size(34.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = Ios.type.subheadline.copy(fontWeight = FontWeight.SemiBold), color = c.label)
                val tint = c.tint
                val text =
                    remember(message, link, tint) {
                        buildAnnotatedString {
                            append(message)
                            if (link != null) {
                                append(" ")
                                withLink(LinkAnnotation.Url(link.url, TextLinkStyles(SpanStyle(color = tint)))) {
                                    append(link.text)
                                }
                            }
                        }
                    }
                Text(text, style = Ios.type.subheadline, color = c.secondaryInRow)
            }
            if (onClose != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(24.dp)
                        .clip(CircleShape)
                        .background(c.systemGray.copy(alpha = CLOSE_FILL_ALPHA))
                        .iosPressable(role = Role.Button, onClick = onClose)
                        .semantics { contentDescription = closeLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        IosIcons.Xmark,
                        contentDescription = null,
                        tint = c.secondaryLabel,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        if (arrowBelow) TipArrow(fill, pointsDown = true)
    }
}

/** The tip's small arrow, a triangle standing on the card's edge. */
@Composable
private fun TipArrow(fill: Color, pointsDown: Boolean) {
    Spacer(
        Modifier.size(width = TipArrowWidth, height = TipArrowHeight).drawBehind {
            val base = if (pointsDown) 0f else size.height
            val tip = if (pointsDown) size.height else 0f
            val arrow =
                Path().apply {
                    moveTo(0f, base)
                    lineTo(size.width / 2f, tip)
                    lineTo(size.width, base)
                    close()
                }
            drawPath(arrow, fill)
        },
    )
}

/** Whether a counted tip shows on this visit, and how to retire it. */
@Stable class IosTipState(val visible: Boolean, val dismiss: () -> Unit)

/**
 * One of the iPhone app's counted tips (TipKit's `MaxDisplayCount`): it shows on the first [maxShowings] visits to its
 * screen and then never again, and closing it retires it at once. The count is kept per [id] in the app's settings.
 */
@Composable
fun rememberIosTip(id: String, maxShowings: Int = IOS_TIP_SHOWINGS): IosTipState {
    val prefs = koinInject<UiPrefs>()
    // Settled once per visit, so counting this showing doesn't take the tip away again.
    var visible by rememberSaveable(id) { mutableStateOf((prefs.tipShowings.value[id] ?: 0) < maxShowings) }
    LaunchedEffect(id) { if (visible) prefs.setTipShowings(id, (prefs.tipShowings.value[id] ?: 0) + 1) }
    return remember(visible, id) {
        IosTipState(visible) {
            visible = false
            prefs.setTipShowings(id, maxShowings)
        }
    }
}

/** How many times the iPhone app shows a counted tip. */
const val IOS_TIP_SHOWINGS = 3
private const val CLOSE_FILL_ALPHA = 0.18f
