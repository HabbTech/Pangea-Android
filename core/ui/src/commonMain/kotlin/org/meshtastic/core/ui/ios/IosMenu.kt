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

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * An iOS 26 menu: the rounded panel a toolbar button's pull-down or a long press opens, its items a row each with the
 * symbol on the leading side. Fill it with [IosMenuItem]s and [IosMenuDivider]s.
 *
 * It behaves as the iPhone's does. A button's menu grows out of the button, covering it, and shrinks back into it when
 * dismissed; it opens toward the middle of the screen, so a button at the trailing edge gets a menu hanging from its
 * trailing corner and one near the bottom gets a menu that opens upward. A long-press menu on a full-width row passes
 * [IosContextMenuOffset] and sits under the row instead, in from the screen's edge.
 */
@Composable
fun IosMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    // Under the anchor rather than over it: a context menu for a row, which stays readable above its menu.
    belowAnchor: Boolean = offset != DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    // Kept composed while the closing animation runs, then removed.
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    if (!visible.currentState && !visible.targetState) return

    val density = LocalDensity.current
    var origin by remember { mutableStateOf(MenuTopCentre) }
    val positions =
        remember(density, offset, belowAnchor) {
            IosMenuPositionProvider(
                offsetX = with(density) { offset.x.roundToPx() },
                offsetY = with(density) { offset.y.roundToPx() },
                room = with(density) { MENU_SHADOW_ROOM.roundToPx() },
                margin = with(density) { MENU_SCREEN_MARGIN.roundToPx() },
                belowAnchor = belowAnchor,
                onOrigin = { origin = it },
            )
        }
    Popup(
        popupPositionProvider = positions,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        val transition = rememberTransition(visible, label = "iosMenu")
        val scale by
            transition.animateFloat(
                transitionSpec = {
                    if (targetState) MenuOpen else tween(MENU_CLOSE_MILLIS, easing = FastOutLinearInEasing)
                },
                label = "iosMenuScale",
            ) { open ->
                if (open) 1f else MENU_CLOSED_SCALE
            }
        val alpha by
            transition.animateFloat(
                transitionSpec = {
                    tween(if (targetState) MENU_FADE_IN_MILLIS else MENU_CLOSE_MILLIS, easing = LinearEasing)
                },
                label = "iosMenuAlpha",
            ) { open ->
                if (open) 1f else 0f
            }
        val shape = RoundedCornerShape(MENU_CORNER)
        val c = Ios.colors
        Box(
            // Room around the panel for its shadow, and for the spring to carry it a hair past full size.
            modifier.padding(MENU_SHADOW_ROOM).graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                transformOrigin = origin
            },
        ) {
            Column(
                Modifier.shadow(MENU_SHADOW, shape, ambientColor = c.chromeShadow, spotColor = c.chromeShadow)
                    .clip(shape)
                    // Opaque: a translucent panel lets its own shadow show through as a grey box. In Dark Mode iOS
                    // lifts a menu to the elevated grey, lighter than the page under it.
                    .background(if (c.isDark) DARK_MENU else c.chrome.copy(alpha = 1f))
                    .width(IntrinsicSize.Max)
                    .widthIn(min = MENU_MIN_WIDTH, max = MENU_MAX_WIDTH)
                    .heightIn(max = MENU_MAX_HEIGHT)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = MENU_PADDING),
                content = content,
            )
        }
    }
}

/**
 * Places a menu against its anchor and reports where in the menu the anchor's centre falls, which is the point the menu
 * grows from. [room] is the transparent border the menu's popup carries for its shadow.
 */
internal class IosMenuPositionProvider(
    private val offsetX: Int,
    private val offsetY: Int,
    private val room: Int,
    private val margin: Int,
    private val belowAnchor: Boolean,
    private val onOrigin: (TransformOrigin) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val width = popupContentSize.width - 2 * room
        val height = popupContentSize.height - 2 * room
        val placed = place(anchorBounds, windowSize, IntSize(width, height), layoutDirection == LayoutDirection.Rtl)
        val anchorX = anchorBounds.left + anchorBounds.width / 2f
        val anchorY = anchorBounds.top + anchorBounds.height / 2f
        onOrigin(
            TransformOrigin(
                pivotFractionX = if (width > 0) ((anchorX - placed.x) / width).coerceIn(0f, 1f) else 0.5f,
                pivotFractionY = if (height > 0) ((anchorY - placed.y) / height).coerceIn(0f, 1f) else 0f,
            ),
        )
        return IntOffset(placed.x - room, placed.y - room)
    }

    /** The panel's top-left corner in the window. */
    internal fun place(anchor: IntRect, window: IntSize, panel: IntSize, rtl: Boolean): IntOffset {
        // Hang from the anchor's edge that is nearer the screen's edge, so the menu opens toward the middle. A
        // full-width row (a context menu) counts as leading.
        val anchorCentre = anchor.left + anchor.width / 2
        val hangsFromRight = if (anchorCentre == window.width / 2) rtl else anchorCentre > window.width / 2
        val wantedX = if (hangsFromRight) anchor.right - panel.width - offsetX else anchor.left + offsetX
        val x = wantedX.coerceIn(margin, maxOf(margin, window.width - panel.width - margin))

        val down = if (belowAnchor) anchor.bottom + offsetY else anchor.top
        val up = if (belowAnchor) anchor.top - offsetY - panel.height else anchor.bottom - panel.height
        val lowest = window.height - panel.height - margin
        val y =
            when {
                down <= lowest -> down
                up >= margin -> up
                else -> lowest.coerceAtLeast(margin)
            }
        return IntOffset(x, y)
    }
}

/**
 * One choice in an [IosMenu]. [checked] puts iOS's checkmark in the symbol's place, and [checkable] keeps that column
 * when unchecked, so a picker's labels line up; [destructive] draws it in red, as `Button(role: .destructive)` does.
 */
@Composable
fun IosMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    checked: Boolean = false,
    checkable: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
) {
    val color = if (destructive) Ios.colors.systemRed else Ios.colors.label
    // A row under the finger turns grey, as iOS highlights it; there is no ripple.
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .background(if (pressed) Ios.colors.label.copy(alpha = PRESSED_ALPHA) else Color.Transparent)
            .clickable(interactionSource = interactions, indication = null, enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val symbol = if (checked) IosIcons.Checkmark else icon
        if (symbol != null || checkable) {
            Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                if (symbol != null) {
                    Icon(symbol, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
        }
        Text(text = text, style = Ios.type.body, color = color, modifier = Modifier.padding(vertical = 11.dp))
    }
}

/** The hairline between groups of an [IosMenu]'s items. */
@Composable
fun IosMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 4.dp)
            .height(0.5.dp)
            .background(Ios.colors.separator),
    )
}

/** Where a row's long-press menu opens: in from the leading edge, as iOS's context menus are. */
val IosContextMenuOffset = DpOffset(16.dp, 0.dp)

private val MENU_MIN_WIDTH = 220.dp
private val MENU_MAX_WIDTH = 300.dp
private val MENU_MAX_HEIGHT = 520.dp
private val MENU_PADDING = 6.dp
private val MENU_SHADOW = 16.dp
private val MENU_SHADOW_ROOM = 20.dp
private val MENU_SCREEN_MARGIN = 8.dp
private val DARK_MENU = Color(0xFF2C2C2E)
private val MENU_CORNER = 24.dp
private const val DISABLED_ALPHA = 0.4f
private const val PRESSED_ALPHA = 0.1f

/** Where the menu grows from until its place against the anchor is known. */
private val MenuTopCentre = TransformOrigin(0.5f, 0f)

/** The menu pops out on a quick spring with a little overshoot, and is gone again in a fifth of a second. */
private val MenuOpen = spring<Float>(dampingRatio = 0.74f, stiffness = 520f)
private const val MENU_CLOSED_SCALE = 0.3f
private const val MENU_FADE_IN_MILLIS = 110
private const val MENU_CLOSE_MILLIS = 190
