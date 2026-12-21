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
@file:Suppress("MatchingDeclarationName")

package org.meshtastic.core.ui.ios

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign

/**
 * iOS's rubber band at the end of a list, in place of Android's stretch: pulled past its edge, the content follows the
 * finger less and less the further it goes, and springs back when let go. Flung into its edge, it runs on a little way
 * and settles back.
 */
internal object IosBounceOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = IosBounceOverscrollEffect()

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -1
}

/**
 * How far the content is drawn from its edge when the finger has pulled [pull] pixels past it, in a container
 * [dimension] pixels long: UIKit's rubber band. It starts at a little over half the finger's travel and flattens out,
 * never reaching [dimension].
 */
internal fun rubberBand(pull: Float, dimension: Float): Float {
    if (dimension <= 0f || pull == 0f) return 0f
    val distance = abs(pull)
    return sign(pull) * (1f - 1f / (distance * RUBBER_BAND / dimension + 1f)) * dimension
}

/**
 * The part of a drag [delta] that goes to easing a band stretched by [pull] before any of it scrolls the content: only
 * a drag back toward the edge, and no more than the stretch that is left.
 */
internal fun relaxing(pull: Float, delta: Float): Float = when {
    pull > 0f && delta < 0f -> maxOf(delta, -pull)
    pull < 0f && delta > 0f -> minOf(delta, -pull)
    else -> 0f
}

private const val RUBBER_BAND = 0.55f

/** A fling that reaches the edge carries on with this much of its speed, up to a limit, so the bounce stays small. */
private const val EDGE_SPEED_KEPT = 0.35f
private const val EDGE_SPEED_LIMIT = 2600f

private val SpringBack = spring<Float>(dampingRatio = 1f, stiffness = 210f)

private class IosBounceOverscrollEffect : OverscrollEffect {
    // How far the finger has pulled past the edge on each axis, in pixels. What is drawn is rubberBand() of it.
    private var pullX by mutableFloatStateOf(0f)
    private var pullY by mutableFloatStateOf(0f)
    private var width = 0f
    private var height = 0f

    override val isInProgress: Boolean
        get() = pullX != 0f || pullY != 0f

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        // Only the finger stretches the band; a fling reaches it through applyToFling.
        if (source != NestedScrollSource.UserInput) return performScroll(delta)
        val relaxed = Offset(relaxing(pullX, delta.x), relaxing(pullY, delta.y))
        pullX += relaxed.x
        pullY += relaxed.y
        val remaining = delta - relaxed
        val scrolled = if (remaining == Offset.Zero) Offset.Zero else performScroll(remaining)
        val past = remaining - scrolled
        pullX += past.x
        pullY += past.y
        return delta
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        if (isInProgress) {
            // Let go while stretched: back to the edge, without flinging the content as well.
            settle(Velocity.Zero)
            return
        }
        val left = velocity - performFling(velocity)
        if (left != Velocity.Zero) settle(left)
    }

    /** Springs both axes back to rest, starting with [speed] (what a fling had left when it met the edge). */
    private suspend fun settle(speed: Velocity) {
        val startX = pullX
        val startY = pullY
        val speedX = (speed.x * EDGE_SPEED_KEPT).coerceIn(-EDGE_SPEED_LIMIT, EDGE_SPEED_LIMIT)
        val speedY = (speed.y * EDGE_SPEED_KEPT).coerceIn(-EDGE_SPEED_LIMIT, EDGE_SPEED_LIMIT)
        // A list scrolls along one axis, so at most one of these has anything to do.
        if (startX != 0f || speedX != 0f) {
            animate(startX, 0f, initialVelocity = speedX, animationSpec = SpringBack) { value, _ -> pullX = value }
        }
        if (startY != 0f || speedY != 0f) {
            animate(startY, 0f, initialVelocity = speedY, animationSpec = SpringBack) { value, _ -> pullY = value }
        }
        pullX = 0f
        pullY = 0f
    }

    override val node: DelegatableNode =
        object : Modifier.Node(), LayoutModifierNode {
            override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
                val placeable = measurable.measure(constraints)
                width = placeable.width.toFloat()
                height = placeable.height.toFloat()
                return layout(placeable.width, placeable.height) {
                    placeable.placeWithLayer(0, 0) {
                        translationX = rubberBand(pullX, width)
                        translationY = rubberBand(pullY, height)
                    }
                }
            }
        }
}
