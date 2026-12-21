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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IosOverscrollTest {
    private val screen = 2400f

    @Test
    fun atRestNothingMoves() {
        assertEquals(0f, rubberBand(0f, screen))
        assertEquals(0f, rubberBand(120f, 0f))
    }

    @Test
    fun theContentFollowsTheFingerLessAndLess() {
        val first = rubberBand(100f, screen)
        val second = rubberBand(200f, screen) - first
        val third = rubberBand(300f, screen) - rubberBand(200f, screen)
        // A little over half the finger's travel to begin with, and less with each step.
        assertTrue(first in 50f..56f, "first step was $first")
        assertTrue(second < first && third < second)
        // However far the pull, the content never travels the whole container.
        assertTrue(rubberBand(1_000_000f, screen) < screen)
    }

    @Test
    fun pullingTheOtherWayMirrorsIt() {
        assertEquals(-rubberBand(180f, screen), rubberBand(-180f, screen))
    }

    @Test
    fun aDragBackTowardTheEdgeEasesTheBandFirst() {
        // Stretched 80 px down from the top: dragging up 30 eases it by 30, and dragging up 200 by no more than 80.
        assertEquals(-30f, relaxing(pull = 80f, delta = -30f))
        assertEquals(-80f, relaxing(pull = 80f, delta = -200f))
        assertEquals(50f, relaxing(pull = -50f, delta = 300f))
    }

    @Test
    fun aDragFurtherOutOrWithNoStretchEasesNothing() {
        assertEquals(0f, relaxing(pull = 80f, delta = 40f))
        assertEquals(0f, relaxing(pull = 0f, delta = -40f))
        assertEquals(0f, relaxing(pull = -50f, delta = -10f))
    }
}
