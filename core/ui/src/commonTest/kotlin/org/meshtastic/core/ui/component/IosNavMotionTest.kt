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

import androidx.compose.animation.EnterExitState
import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosNavMotionTest {
    private data class Page(val name: String) : NavKey

    private val list = Page("list")
    private val chat = Page("chat")

    @Test
    fun aPagesPlaceIsReadFromTheStack() {
        assertEquals(PlaceInStack.Top, placeInStack(listOf(list, chat), chat.toString()))
        assertEquals(PlaceInStack.Below, placeInStack(listOf(list, chat), list.toString()))
        assertEquals(PlaceInStack.Gone, placeInStack(listOf(list), chat.toString()))
    }

    @Test
    fun aPushDimsThePageItCovers() {
        // The chat list is still in the stack, under the chat that is arriving.
        assertTrue(isUnderPage(EnterExitState.PostExit, IosNavChange.Push, PlaceInStack.Below))
        assertFalse(isUnderPage(EnterExitState.PreEnter, IosNavChange.Push, PlaceInStack.Top))
    }

    @Test
    fun aPopStartsThePageItRevealsDimmed() {
        // The chat has left the stack; the chat list is the top again.
        assertTrue(isUnderPage(EnterExitState.PreEnter, IosNavChange.Pop, PlaceInStack.Top))
        assertFalse(isUnderPage(EnterExitState.PostExit, IosNavChange.Pop, PlaceInStack.Gone))
    }

    @Test
    fun theBackGestureDimsThePageUnderTheOneBeingDragged() {
        // Nothing has been popped yet, so the last change is still the push that opened the chat.
        assertTrue(isUnderPage(EnterExitState.PreEnter, IosNavChange.Push, PlaceInStack.Below))
        assertFalse(isUnderPage(EnterExitState.PostExit, IosNavChange.Push, PlaceInStack.Top))
    }

    @Test
    fun aChangeOfTabDimsNothing() {
        assertFalse(isUnderPage(EnterExitState.PreEnter, IosNavChange.Tab, PlaceInStack.Top))
        assertFalse(isUnderPage(EnterExitState.PostExit, IosNavChange.Tab, PlaceInStack.Gone))
    }

    @Test
    fun aPageAtRestIsNeverDimmed() {
        for (change in IosNavChange.entries) {
            for (place in PlaceInStack.entries) assertFalse(isUnderPage(EnterExitState.Visible, change, place))
        }
    }
}
