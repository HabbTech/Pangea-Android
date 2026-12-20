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
@file:Suppress("MagicNumber")

package org.meshtastic.core.ui.ios

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.navigate_back

/**
 * Room the floating tab bar (and the status pill above it) takes at the bottom of the screen. Scrolling screens pad
 * their last item by this, so it can scroll clear of the bar as on iOS, where content runs underneath.
 */
@Suppress("CompositionLocalAllowlist")
val LocalIosBottomInset = compositionLocalOf { 0.dp }

/**
 * Where the iPhone app floats a list's glass buttons (help at the start, filters at the end): 6 dp in from the screen's
 * edge, and this far above the floating tab bar's room.
 */
val IosFloatingButtonEdge = 6.dp
val IosFloatingButtonAboveBar = 10.dp

/** Height of the top bar row that holds the glass buttons (below the status bar). */
private val TopBarHeight = 60.dp

/**
 * Padding above a top bar's buttons, inside the bar's height. With it the buttons stand 12.3 dp under the status bar
 * and 3.7 dp above the bar's lower edge, which is where the iPhone's stand against its large title.
 */
val IosTopBarDrop = 8.7.dp

/**
 * A screen with an iOS large title, like Chats and Settings: glass buttons at the top ([leading], [trailing]), the 34
 * dp bold [title] under them, and a list. Scrolling the title away fades a 17 dp inline title into the top bar.
 * [header] sits under the large title and scrolls with it (a search field, a "Configuration for:" card).
 */
@Composable
fun IosLargeTitleScreen(
    title: String,
    modifier: Modifier = Modifier,
    grouped: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: LazyListScope.() -> Unit,
) {
    val c = Ios.colors
    val background = if (grouped) c.groupedBackground else c.background
    val collapsed by
        remember(listState) {
            derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90 }
        }
    IosDrawsUnderTabBar()
    val bottom = LocalIosBottomInset.current
    val glass = rememberIosGlassBackdrop()
    Box(modifier.fillMaxSize().background(background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().iosGlassSource(glass),
            contentPadding =
            PaddingValues(
                top = contentPadding.calculateTopPadding(),
                bottom = bottom + contentPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "ios-large-title") {
                Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Spacer(Modifier.height(TopBarHeight))
                    Text(
                        title,
                        style = Ios.type.largeTitle,
                        color = c.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                        Modifier.padding(
                            start = IosInset,
                            end = IosInset,
                            top = LargeTitleTop,
                            bottom = LargeTitleBottom,
                        )
                            .iosLargeTitleFade(collapsed),
                    )
                }
            }
            content()
        }
        // A tab's root has no radio chip on iOS (Messages, Settings); Nodes, which has one, uses MainAppBar.
        CompositionLocalProvider(LocalIosGlassBackdrop provides glass) {
            IosTopBar(
                title = title,
                showTitle = collapsed,
                background = background,
                leading = leading,
                trailing = trailing,
                showRadioChip = false,
            )
        }
    }
}

/**
 * A pushed screen: a glass back button, an inline [title] (or [titleContent], such as a chat's avatar and name), and
 * optional [trailing] glass buttons; [largeTitle] adds the large title under the bar as iOS settings pages do.
 */
@Composable
fun IosPushedScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    largeTitle: Boolean = false,
    grouped: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    titleContent: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    backLabel: String = stringResource(Res.string.navigate_back),
    // False for the pages iOS draws without the radio chip in Expert Mode (the Route List).
    showRadioChip: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    val c = Ios.colors
    val background = if (grouped) c.groupedBackground else c.background
    val collapsed by
        remember(listState, largeTitle) {
            derivedStateOf {
                !largeTitle || listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90
            }
        }
    IosDrawsUnderTabBar()
    val bottom = LocalIosBottomInset.current
    val glass = rememberIosGlassBackdrop()
    Box(modifier.fillMaxSize().background(background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().iosGlassSource(glass),
            contentPadding = PaddingValues(bottom = bottom + 24.dp),
        ) {
            item(key = "ios-pushed-top") {
                Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Spacer(Modifier.height(TopBarHeight))
                    if (largeTitle) {
                        Text(
                            title,
                            style = Ios.type.largeTitle,
                            color = c.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                            Modifier.padding(
                                start = IosInset,
                                end = IosInset,
                                top = LargeTitleTop,
                                bottom = LargeTitleBottom,
                            )
                                .iosLargeTitleFade(collapsed),
                        )
                    }
                }
            }
            content()
        }
        CompositionLocalProvider(LocalIosGlassBackdrop provides glass) {
            IosTopBar(
                title = title,
                showTitle = collapsed,
                background = background,
                titleContent = titleContent,
                leading = {
                    IosGlassIconButton(IosIcons.ChevronLeft, contentDescription = backLabel, onClick = onBack)
                },
                trailing = trailing,
                showRadioChip = showRadioChip,
            )
        }
    }
}

/**
 * A short pushed screen that scrolls as one column (About, a sheet-like page): same chrome as [IosPushedScreen], but
 * every row is composed up front, so nothing waits on a lazy list.
 */
@Composable
fun IosPushedColumnScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    largeTitle: Boolean = false,
    grouped: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    backLabel: String = stringResource(Res.string.navigate_back),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Ios.colors
    val background = if (grouped) c.groupedBackground else c.background
    val scroll = rememberScrollState()
    val collapsed by remember(scroll, largeTitle) { derivedStateOf { !largeTitle || scroll.value > 90 } }
    IosDrawsUnderTabBar()
    val bottom = LocalIosBottomInset.current
    val glass = rememberIosGlassBackdrop()
    Box(modifier.fillMaxSize().background(background)) {
        Column(Modifier.fillMaxSize().iosGlassSource(glass).verticalScroll(scroll).padding(bottom = bottom + 24.dp)) {
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                Spacer(Modifier.height(TopBarHeight))
                if (largeTitle) {
                    Text(
                        title,
                        style = Ios.type.largeTitle,
                        color = c.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                        Modifier.padding(
                            start = IosInset,
                            end = IosInset,
                            top = LargeTitleTop,
                            bottom = LargeTitleBottom,
                        )
                            .iosLargeTitleFade(collapsed),
                    )
                }
            }
            content()
        }
        CompositionLocalProvider(LocalIosGlassBackdrop provides glass) {
            IosTopBar(
                title = title,
                showTitle = collapsed,
                background = background,
                leading = {
                    IosGlassIconButton(IosIcons.ChevronLeft, contentDescription = backLabel, onClick = onBack)
                },
                trailing = trailing,
            )
        }
    }
}

/**
 * The top bar: glass buttons over a fade of the screen's background, and the inline title in the middle once
 * [showTitle] is true. Used by both scaffolds; use it directly for screens that aren't a list (a chat). In Expert Mode
 * the radio chip ends the bar, as on iOS, unless [showRadioChip] is false (the tab roots that have none).
 */
@Composable
fun IosTopBar(
    title: String,
    showTitle: Boolean,
    background: Color,
    modifier: Modifier = Modifier,
    titleContent: (@Composable () -> Unit)? = null,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showRadioChip: Boolean = true,
    // False where the bar is the top of a taller header that draws the scroll edge behind all of itself (a chat's).
    scrollEdge: Boolean = true,
) {
    val titleAlpha by animateFloatAsState(if (showTitle) 1f else 0f, label = "iosInlineTitle")
    val chip = LocalIosRadioChip.current?.takeIf { showRadioChip }
    Box(modifier.fillMaxWidth()) {
        // iOS 26's scroll edge: what scrolls under the bar blurs and fades toward the top. It is a layer of its own
        // behind the buttons, so their shadows can fall past the bar's lower edge.
        if (scrollEdge) Box(Modifier.matchParentSize().iosScrollEdge(background))
        IosBarLayout(
            modifier =
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(TopBarHeight)
                .padding(top = IosTopBarDrop)
                .padding(horizontal = IosInset),
            leading = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading?.invoke(this)
                }
            },
            title = {
                Box(Modifier.alpha(if (titleContent != null) 1f else titleAlpha)) {
                    if (titleContent != null) {
                        titleContent()
                    } else {
                        Text(
                            title,
                            style = Ios.type.headline,
                            color = Ios.colors.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    trailing?.invoke(this)
                    chip?.let { IosRadioChip(it) }
                }
            },
        )
    }
}

/**
 * A bar's row as iOS lays it out: [leading] at the start, [trailing] at the end, and [title] centred on the bar when
 * that keeps it clear of both, otherwise starting just after [leading] and shortened to the room left.
 */
@Composable
fun IosBarLayout(
    leading: @Composable () -> Unit,
    title: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            Box { leading() }
            Box { title() }
            Box { trailing() }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = Constraints(maxWidth = width, maxHeight = height)
        val lead = measurables[0].measure(loose)
        val gap = TITLE_GAP.roundToPx()
        // The trailing buttons get what the leading ones leave, so a crowded bar never covers the back button.
        val trail = measurables[2].measure(loose.copy(maxWidth = (width - lead.width - gap).coerceAtLeast(0)))
        // A side with no buttons still keeps the title clear of the bar's edge.
        val minInset = MIN_TITLE_INSET.roundToPx()
        val start = if (lead.width > 0) lead.width + gap else minInset
        val end = width - (if (trail.width > 0) trail.width + gap else minInset)
        val free = (end - start).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(Constraints(maxWidth = free, maxHeight = height))
        layout(width, height) {
            lead.placeRelative(0, (height - lead.height) / 2)
            trail.placeRelative(width - trail.width, (height - trail.height) / 2)
            val centred = (width - titlePlaceable.width) / 2
            val fitsCentred = centred >= start && centred + titlePlaceable.width <= end
            titlePlaceable.placeRelative(if (fitsCentred) centred else start, (height - titlePlaceable.height) / 2)
        }
    }
}

/** Space between the title and the bar's buttons. */
private val TITLE_GAP = 10.dp

/** The narrowest the title's margins get, so a short title on a bare bar still sits clear of the edges. */
private val MIN_TITLE_INSET = 64.dp

/**
 * The top of an iOS sheet: **Cancel** at the left (when [cancelLabel] is set), the [title] centred, and an optional
 * emphasized action at the right ([actionLabel], e.g. **Done**).
 */
@Composable
fun IosSheetHeader(
    title: String,
    cancelLabel: String?,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionEnabled: Boolean = true,
    onAction: () -> Unit = {},
    horizontalPadding: Dp = IosInset,
    height: Dp = SheetHeaderHeight,
) {
    Box(modifier.fillMaxWidth().height(height).padding(horizontal = horizontalPadding)) {
        if (cancelLabel != null) {
            IosGlassTextButton(cancelLabel, onClick = onCancel, modifier = Modifier.align(Alignment.CenterStart))
        }
        Text(title, style = Ios.type.headline, color = Ios.colors.label, modifier = Modifier.align(Alignment.Center))
        if (actionLabel != null) {
            IosGlassTextButton(
                actionLabel,
                onClick = onAction,
                emphasized = true,
                enabled = actionEnabled,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/** A sheet's header row: its title is centred 37 pt under the sheet's top edge. */
val SheetHeaderHeight = 74.dp

/** The header row of a sheet with a grabber above it, which takes 10 pt of that room. */
val GrabberSheetHeaderHeight = 56.dp

/** The large title's gap under the button row, measured against the iPhone app. */
// Inter's baseline sits a point and a half higher in its line than San Francisco's; this puts the title's letters
// where the iPhone's are, and [LargeTitleBottom] keeps the first section under it where the iPhone's is.
internal val LargeTitleTop = 9.5.dp
internal val LargeTitleBottom = 1.5.dp

/**
 * The large title fades out as the small one in the bar fades in, so the two are never read on top of each other while
 * the page scrolls under the bar.
 */
@Composable
private fun Modifier.iosLargeTitleFade(collapsed: Boolean): Modifier {
    val alpha by animateFloatAsState(if (collapsed) 0f else 1f, label = "iosLargeTitle")
    return this.alpha(alpha)
}
