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

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IosMenuPositionTest {
    private val window = IntSize(1000, 2000)
    private val panel = IntSize(400, 300)
    private var origin = TransformOrigin.Center

    private fun provider(belowAnchor: Boolean = false, offsetX: Int = 0, offsetY: Int = 0, room: Int = 0) =
        IosMenuPositionProvider(offsetX, offsetY, room, margin = 10, belowAnchor = belowAnchor) { origin = it }

    @Test
    fun aButtonAtTheTrailingEdgeGetsAMenuHangingFromItsTrailingCorner() {
        val button = IntRect(880, 100, 980, 200)
        assertEquals(IntOffset(580, 100), provider().place(button, window, panel, rtl = false))
    }

    @Test
    fun aButtonAtTheLeadingEdgeGetsAMenuHangingFromItsLeadingCorner() {
        val button = IntRect(20, 100, 120, 200)
        assertEquals(IntOffset(20, 100), provider().place(button, window, panel, rtl = false))
    }

    @Test
    fun aButtonNearTheBottomOpensUpward() {
        val button = IntRect(880, 1850, 980, 1950)
        assertEquals(IntOffset(580, 1650), provider().place(button, window, panel, rtl = false))
    }

    @Test
    fun aRowsContextMenuSitsUnderTheRowInFromTheEdge() {
        val row = IntRect(0, 400, 1000, 560)
        val menu = provider(belowAnchor = true, offsetX = 48)
        assertEquals(IntOffset(48, 560), menu.place(row, window, panel, rtl = false))
        // From the other edge when the screen reads right to left.
        assertEquals(IntOffset(552, 560), menu.place(row, window, panel, rtl = true))
        // Above the row when there is no room under it.
        assertEquals(IntOffset(48, 1400), menu.place(IntRect(0, 1700, 1000, 1860), window, panel, rtl = false))
    }

    @Test
    fun theMenuStaysOnTheScreen() {
        val wide = IntSize(990, 300)
        assertEquals(10, provider().place(IntRect(880, 100, 980, 200), window, wide, rtl = false).x)
        val tall = IntSize(400, 1995)
        assertEquals(10, provider().place(IntRect(20, 900, 120, 1000), window, tall, rtl = false).y)
    }

    @Test
    fun theMenuGrowsFromTheMiddleOfItsButton() {
        // The popup carries 20 px of room for the shadow all round, so it is placed that much up and to the left.
        val position =
            provider(room = 20)
                .calculatePosition(IntRect(880, 100, 980, 200), window, LayoutDirection.Ltr, IntSize(440, 340))
        assertEquals(IntOffset(560, 80), position)
        // The button's centre (930, 150) is 350 px across and 50 px down a panel at (580, 100).
        assertTrue(kotlin.math.abs(origin.pivotFractionX - 350f / 400f) < 0.001f)
        assertTrue(kotlin.math.abs(origin.pivotFractionY - 50f / 300f) < 0.001f)
    }
}
