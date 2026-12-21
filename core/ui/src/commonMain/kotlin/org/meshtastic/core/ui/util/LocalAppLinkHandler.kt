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
package org.meshtastic.core.ui.util

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Hands one of the app's own links (`pangea://…`, and Meshtastic contact and channel links) to the app itself, where
 * each asks before it changes anything. The app shell provides it; a link tapped in a message goes through here instead
 * of out to the system and back.
 */
@Suppress("CompositionLocalAllowlist")
val LocalAppLinkHandler = staticCompositionLocalOf<(String) -> Unit> { {} }
