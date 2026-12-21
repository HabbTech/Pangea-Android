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
package org.meshtastic.feature.map.maplibre.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.maplibre.compose.overlay.AttributionLinks
import org.maplibre.compose.overlay.ExpandingAttributionButton
import org.maplibre.compose.overlay.LocalCameraPadding
import org.maplibre.compose.overlay.MaplibreLogo
import org.maplibre.compose.overlay.include
import org.maplibre.compose.overlay.MapOverlay as MaplibreOverlay

/**
 * The map's own ornaments: a scale bar while zooming, and the logo and attribution along the bottom.
 *
 * This is `MapOverlay.Default` with its compass removed. The mesh map already has a compass in its toolbar — one that
 * also toggles heading-lock — and drawing the library's as well would put two compasses on screen. The Google flavor
 * makes the same call from the other direction with `compassEnabled = false`.
 *
 * The logo and attribution are deliberately kept: the styles this map serves are licensed on the condition that they
 * are shown. Do not replace this with `MapOverlay.None`.
 *
 * Scale-bar units are left to the library, which picks them by region — the same locale-driven approach the rest of the
 * app takes through `localeUnitsProvider`.
 */
internal val MeshMapOrnaments: MaplibreOverlay = MaplibreOverlay {
    // The logo and the attribution button, in the places `MapOverlay.Default` puts them.
    include(MaplibreOverlay.AttributionOnly)
}

/**
 * Standard mode's ornaments: the logo with the attribution button beside it, both at the bottom's start, where the
 * iPhone's map keeps its "Maps" mark and "Legal" link. The bottom's end belongs to the map style button there, and the
 * library's own attribution button, placed at the end, would sit under it.
 */
internal val PlainMapOrnaments: MaplibreOverlay = MaplibreOverlay {
    // Inside the camera padding and the library's own margin, as its default ornaments are.
    Row(
        Modifier.align(Alignment.BottomStart)
            .padding(LocalCameraPadding.current)
            .padding(MaplibreOverlay.Spacing)
            .padding(end = StyleButtonRoom),
        verticalAlignment = Alignment.Bottom,
    ) {
        MaplibreLogo()
        ExpandingAttributionButton(
            contentAlignment = Alignment.BottomStart,
            // The credit wraps in the room beside the style button; cut short it would not say whose the data is.
            expandedContent = { attributions, textStyle ->
                AttributionLinks(attributions = attributions, textStyle = textStyle, breakWithinAttribution = true)
            },
        )
    }
}

/** The map style button's 44 dp and its margins, kept clear at the bottom's end. */
private val StyleButtonRoom = 64.dp

/**
 * The Route Recorder's ornaments: the attribution button over the logo at the bottom's start, in the room beside the
 * record button, which stands in the middle of the bottom edge where the library's own row of ornaments would run under
 * it.
 */
internal val RecorderMapOrnaments: MaplibreOverlay = MaplibreOverlay {
    Column(
        Modifier.align(Alignment.BottomStart)
            .fillMaxWidth(RECORDER_ORNAMENT_SHARE)
            .padding(LocalCameraPadding.current)
            .padding(MaplibreOverlay.Spacing),
        horizontalAlignment = Alignment.Start,
    ) {
        ExpandingAttributionButton(
            contentAlignment = Alignment.BottomStart,
            expandedContent = { attributions, textStyle ->
                // A size down, so the sources' names fit the narrow room whole.
                AttributionLinks(
                    attributions = attributions,
                    textStyle = textStyle.copy(fontSize = RecorderCreditSize),
                    breakWithinAttribution = true,
                )
            },
        )
        MaplibreLogo()
    }
}

/** The share of the map's width to the start of the record button. */
private const val RECORDER_ORNAMENT_SHARE = 0.38f
private val RecorderCreditSize = 11.sp
