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
@file:Suppress("MagicNumber", "MatchingDeclarationName")

package org.meshtastic.core.ui.ios

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin

/** One tab of the floating tab bar. [icon] draws in [tint]; [badge] shows a red count when above zero. */
class IosTab(val key: Any, val label: String, val badge: Int = 0, val icon: @Composable (tint: Color) -> Unit)

/** The floating tab bar's height (without the margin under it). */
val IosTabBarHeight = 62.dp

/**
 * The iOS 26 floating tab bar: a glass capsule of tabs, the selected one on a grey pill and drawn in the tint. Tapping
 * the selected tab again calls [onSelect] too, so screens can pop to the top as on iOS. The pill is one shape that
 * glides from tab to tab on a soft spring, stretching a little on the way, as the iPhone's does.
 *
 * The geometry is the iPhone app's, measured on its screenshots: the bar is 360 pt wide with five tabs and 274 pt with
 * three, each tab's pill is as wide as its label needs (never under 73 pt, or 93 pt with three tabs), and the tabs'
 * centres are spread evenly from the first pill to the last, so neighbouring tabs overlap a little as they do there.
 */
@Composable
fun IosTabBar(tabs: List<IosTab>, selected: Any?, onSelect: (IosTab) -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    val minPill = if (tabs.size > 3) MIN_PILL_NARROW else MIN_PILL_WIDE
    val selectedIndex = tabs.indexOfFirst { it.key == selected }
    // Where the pill is, in tabs: 1.4 is two fifths of the way from the second tab to the third.
    val pillAt = remember { Animatable(selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex) { if (selectedIndex >= 0) pillAt.animateTo(selectedIndex.toFloat(), PillGlide) }
    // Each tab's left edge and width in the bar, written by the layout below and read when drawing the pill.
    var tabBounds by remember { mutableStateOf(emptyList<Pair<Float, Float>>()) }
    val pillColor = c.chromeSelected
    Layout(
        content = {
            tabs.forEach { tab ->
                val isSelected = tab.key == selected
                val tint by animateColorAsState(if (isSelected) c.tint else c.label, label = "iosTabTint")
                Box(
                    Modifier.clip(CircleShape)
                        .iosPressable(role = Role.Tab) { onSelect(tab) }
                        .semantics {
                            this.selected = isSelected
                            contentDescription = tab.label
                        }
                        .padding(horizontal = PILL_LABEL_INSET),
                ) {
                    // The symbol's centre sits 20 pt under the bar's top edge and the label's 44 pt under it.
                    Box(Modifier.align(Alignment.TopCenter).offset(y = (-1).dp)) {
                        Box(Modifier.size(TAB_ICON_BOX), contentAlignment = Alignment.Center) { tab.icon(tint) }
                        if (tab.badge > 0) IosBadge(tab.badge, Modifier.align(Alignment.TopEnd).offset(x = 11.dp))
                    }
                    Text(
                        tab.label,
                        style = Ios.type.caption2.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = tint,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = 33.5.dp),
                    )
                }
            }
        },
        modifier =
        modifier
            .height(IosTabBarHeight)
            .shadow(18.dp, CircleShape, ambientColor = c.chromeShadow, spotColor = c.chromeShadow)
            .clip(CircleShape)
            // Glass: the page behind shows through, blurred. Without a backdrop (over the map) the bar is a little
            // translucent instead, so the map still shows through it.
            .iosGlass(tint = c.chromeGlass, fallback = c.chrome.copy(alpha = MAP_BAR_ALPHA))
            .drawBehind {
                if (selectedIndex >= 0 && tabBounds.size == tabs.size) drawPill(pillAt.value, tabBounds, pillColor)
            },
    ) { measurables, constraints ->
        val pad = BAR_PADDING.roundToPx()
        val height = constraints.maxHeight
        val cell =
            Constraints(minWidth = minPill.roundToPx(), minHeight = height - 2 * pad, maxHeight = height - 2 * pad)
        val placeables = measurables.map { it.measure(cell) }
        val natural = 2 * pad + placeables.size * minPill.roundToPx() - PILL_OVERLAP.roundToPx()
        val width = natural.coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, height) {
            if (placeables.isEmpty()) return@layout
            val first = pad + placeables.first().width / 2f
            val last = width - pad - placeables.last().width / 2f
            val step = if (placeables.size > 1) (last - first) / (placeables.size - 1) else 0f
            val lefts = placeables.mapIndexed { i, p -> (first + step * i - p.width / 2f).toInt() }
            placeables.forEachIndexed { i, p -> p.placeRelative(lefts[i], pad) }
            // The pill is drawn in the bar's own coordinates, which run from the left edge in either direction.
            val bounds =
                placeables.mapIndexed { i, p ->
                    val left = if (layoutDirection == LayoutDirection.Rtl) width - lefts[i] - p.width else lefts[i]
                    left.toFloat() to p.width.toFloat()
                }
            if (bounds != tabBounds) tabBounds = bounds
        }
    }
}

/**
 * The selection pill at [at], counted in tabs: between two tabs it is part of the way from one's bounds to the other's,
 * and widest half way, as if it were being pulled across.
 */
private fun DrawScope.drawPill(at: Float, tabBounds: List<Pair<Float, Float>>, color: Color) {
    val position = at.coerceIn(0f, tabBounds.lastIndex.toFloat())
    val from = tabBounds[floor(position).toInt()]
    val to = tabBounds[ceil(position).toInt()]
    val part = position - floor(position)
    val stretch = sin(part * PI.toFloat()) * PILL_STRETCH.toPx()
    val left = from.first + (to.first - from.first) * part - stretch / 2
    val width = from.second + (to.second - from.second) * part + stretch
    val pad = BAR_PADDING.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(left, pad),
        size = Size(width, size.height - 2 * pad),
        cornerRadius = CornerRadius(size.height / 2),
    )
}

/** A soft spring with a touch of overshoot: the pill settles into its tab rather than stopping dead. */
private val PillGlide = spring<Float>(dampingRatio = 0.78f, stiffness = 320f)

/** How much wider the pill gets half way between two tabs. */
private val PILL_STRETCH = 14.dp

/** The gap between the bar's edge and the pills. */
private val BAR_PADDING = 4.dp

/** A pill is never narrower than this: with four or five tabs, and with three or fewer. */
private val MIN_PILL_NARROW = 73.dp
private val MIN_PILL_WIDE = 93.dp

/** Room each side of a tab's label inside its pill ("Messages" makes an 82 pt pill). */
private val PILL_LABEL_INSET = 15.dp

/** How much narrower the bar is than its pills side by side: they overlap by this in total. */
private val PILL_OVERLAP = 13.dp

/** The box a tab's symbol is centred in; the symbols themselves differ in size (see the shell's `TabIcon`). */
private val TAB_ICON_BOX = 34.dp

/**
 * How many on-screen destinations draw under the floating tab bar themselves (iOS-style screens built from
 * [IosLargeTitleScreen] / [IosPushedScreen]). While none do, the shell keeps content above the bar so older screens'
 * bottom controls stay reachable.
 */
@Suppress("CompositionLocalAllowlist")
val LocalIosUnderTabBar = staticCompositionLocalOf<MutableIntState> { mutableIntStateOf(0) }

/**
 * The background of the screen on show, for the shell to paint where a screen stops short of the screen's edge (behind
 * the floating tab bar, under the older screens that end above it). A screen's bar sets it; null outside the shell.
 */
@Suppress("CompositionLocalAllowlist")
val LocalIosBackdrop = staticCompositionLocalOf<MutableState<Color>?> { null }

/** Call from a screen that pads its own content by [LocalIosBottomInset] and can scroll under the tab bar. */
@Composable
fun IosDrawsUnderTabBar() {
    val counter = LocalIosUnderTabBar.current
    DisposableEffect(counter) {
        counter.intValue += 1
        onDispose { counter.intValue -= 1 }
    }
}

/** The bar's fill where there is no page to blur behind it (over the map): see-through enough to show the map. */
private const val MAP_BAR_ALPHA = 0.86f
