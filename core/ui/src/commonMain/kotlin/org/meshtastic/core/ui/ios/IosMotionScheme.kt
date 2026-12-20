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

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme

/**
 * How Material's own components move in this app: as on an iPhone, they glide to rest without overshooting. A sheet
 * rises and stops, a switch slides across and stops. (Material's expressive scheme, which the theme used before, makes
 * each of them bounce.) The few things that do spring past their mark on iOS, a menu popping open or the tab bar's
 * pill, say so themselves.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object IosMotionScheme : MotionScheme {
    /** Movement and size: about half a second to settle, the pace of an iOS sheet. */
    private const val DEFAULT_SPATIAL = 380f
    private const val FAST_SPATIAL = 800f
    private const val SLOW_SPATIAL = 200f

    /** Colour and opacity: quicker, and never past their target either. */
    private const val DEFAULT_EFFECTS = 1600f
    private const val FAST_EFFECTS = 3800f
    private const val SLOW_EFFECTS = 800f

    private fun <T> settle(stiffness: Float): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)

    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = settle(DEFAULT_SPATIAL)

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = settle(FAST_SPATIAL)

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = settle(SLOW_SPATIAL)

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = settle(DEFAULT_EFFECTS)

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = settle(FAST_EFFECTS)

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = settle(SLOW_EFFECTS)
}
