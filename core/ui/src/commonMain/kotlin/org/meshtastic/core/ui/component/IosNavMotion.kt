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
package org.meshtastic.core.ui.component

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * How one screen gives way to the next, as an iPhone does it.
 * - **Push**: the new page slides in from the trailing edge over the old one, which drifts a third of the way toward
 *   the leading edge and dims a little under it.
 * - **Pop**: the reverse. The top page slides away to the trailing edge and the one under it drifts back and brightens.
 *   Android's back gesture drives the same motion with the finger (predictive back), which is iOS's swipe-back.
 * - **Tab**: no slide. The new tab's page fades in, growing very slightly, as the tab bar on iOS 18 and later does.
 */
internal enum class IosNavChange {
    Push,
    Pop,
    Tab,
}

/**
 * Works out which [IosNavChange] the navigation display is about to animate, from what the back stack looked like the
 * last time it was composed. Read by the transition specs and by each page's dimming.
 */
@Stable
internal class IosNavMotion {
    var change by mutableStateOf(IosNavChange.Push)
        private set

    private var stack: NavBackStack<NavKey>? = null
    private var size = 0
    private var top: NavKey? = null

    /** Called while composing, before the display reads the stack, so the specs see this change and not the last. */
    fun observe(backStack: NavBackStack<NavKey>) {
        val newSize = backStack.size
        val newTop = backStack.lastOrNull()
        val next =
            when {
                stack == null -> null
                stack !== backStack -> IosNavChange.Tab
                newSize < size -> IosNavChange.Pop
                newSize > size || newTop != top -> IosNavChange.Push
                else -> null
            }
        stack = backStack
        size = newSize
        top = newTop
        if (next != null && next != change) change = next
    }
}

/** The fraction of the screen the page underneath travels while the top page crosses all of it. */
private const val PARALLAX = 0.3f

/** How dark the page underneath gets at full cover: black at this opacity, as UIKit's dimming view. */
private const val UNDER_PAGE_DIM = 0.1f

/**
 * A critically damped spring that lands in under half a second: most of the travel happens in the first 200 ms and the
 * rest eases out, the shape of UIKit's push.
 */
private const val PAGE_STIFFNESS = 450f

private fun <T> pageSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = PAGE_STIFFNESS,
    visibilityThreshold = visibilityThreshold,
)

private val PageSlide: FiniteAnimationSpec<IntOffset> = pageSpring(IntOffset(1, 1))

/** Follows the finger: position is proportional to how far the back gesture has gone. */
private val GestureSlide: FiniteAnimationSpec<IntOffset> = tween(durationMillis = 350, easing = LinearEasing)

private const val TAB_FADE_IN_MILLIS = 180
private const val TAB_FADE_OUT_MILLIS = 90
private const val TAB_INITIAL_SCALE = 0.985f

private fun tabSwitch(): ContentTransform = ContentTransform(
    targetContentEnter =
    fadeIn(tween(TAB_FADE_IN_MILLIS, easing = LinearEasing)) +
        scaleIn(tween(TAB_FADE_IN_MILLIS), initialScale = TAB_INITIAL_SCALE),
    initialContentExit = fadeOut(tween(TAB_FADE_OUT_MILLIS, easing = LinearEasing)),
)

private fun push(spec: FiniteAnimationSpec<IntOffset>): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally(spec) { width -> width },
    initialContentExit = slideOutHorizontally(spec) { width -> -(width * PARALLAX).toInt() },
)

private fun pop(spec: FiniteAnimationSpec<IntOffset>): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally(spec) { width -> -(width * PARALLAX).toInt() },
    initialContentExit = slideOutHorizontally(spec) { width -> width },
)

/** Where a page sits in the back stack while a transition runs. */
internal enum class PlaceInStack {
    Top,
    Below,
    Gone,
}

internal fun placeInStack(backStack: List<NavKey>, contentKey: Any): PlaceInStack {
    val index = backStack.indexOfLast { it.toString() == contentKey.toString() }
    return when {
        index < 0 -> PlaceInStack.Gone
        index == backStack.lastIndex -> PlaceInStack.Top
        else -> PlaceInStack.Below
    }
}

/**
 * Whether a page in transition [state] is the one underneath, and so the one to dim.
 * - Leaving ([EnterExitState.PostExit]) while still in the stack below the top: a push is covering it. A page that
 *   leaves because it was popped is gone from the stack, and one the back gesture is dragging away is still the top;
 *   neither dims.
 * - Arriving ([EnterExitState.PreEnter]) from below the top: the back gesture is uncovering it before the stack has
 *   changed. Arriving as the new top after a pop: the same, once the gesture or the Back button has committed.
 */
internal fun isUnderPage(state: EnterExitState, change: IosNavChange, place: PlaceInStack): Boolean = when (state) {
    EnterExitState.Visible -> false

    EnterExitState.PostExit -> place == PlaceInStack.Below

    EnterExitState.PreEnter ->
        place == PlaceInStack.Below || (place == PlaceInStack.Top && change == IosNavChange.Pop)
}

/** Forward navigation: a push, or a fade when it is really a change of tab. */
internal fun iosTransitionSpec(
    motion: IosNavMotion,
): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
    if (motion.change == IosNavChange.Tab) tabSwitch() else push(PageSlide)
}

/** Back navigation by a button or the Back key. */
internal fun iosPopTransitionSpec(
    motion: IosNavMotion,
): AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
    if (motion.change == IosNavChange.Tab) tabSwitch() else pop(PageSlide)
}

/** Back navigation by the system's back gesture, which moves the pages with the finger. */
internal fun iosPredictivePopTransitionSpec(): AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform =
    {
        pop(GestureSlide)
    }

/**
 * Darkens a page while another one covers it, and brightens it again as that one leaves: the depth cue under an
 * iPhone's push and pop. Wraps each destination's content inside the navigation display.
 */
@Composable
internal fun IosUnderPageDim(
    motion: IosNavMotion,
    backStack: NavBackStack<NavKey>,
    contentKey: Any,
    content: @Composable () -> Unit,
) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val dim by
        transition.animateFloat(transitionSpec = { pageSpring() }, label = "iosUnderPageDim") { state ->
            val under = isUnderPage(state, motion.change, placeInStack(backStack, contentKey))
            if (under) UNDER_PAGE_DIM else 0f
        }
    Box(
        Modifier.drawWithContent {
            drawContent()
            if (dim > 0f) drawRect(Color.Black, alpha = dim)
        },
    ) {
        content()
    }
}
