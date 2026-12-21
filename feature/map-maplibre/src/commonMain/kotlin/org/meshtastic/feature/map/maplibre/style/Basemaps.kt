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
package org.meshtastic.feature.map.maplibre.style

import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.maplibre.compose.style.BaseStyle
import org.meshtastic.feature.map.tiles.MapTileCatalogue
import org.meshtastic.feature.map.tiles.RasterTileSpec

/**
 * A selectable basemap. Vector entries hand MapLibre a style URL; raster entries are rendered as a background plus a
 * single raster layer over an empty style, so both kinds compose identically.
 */
sealed interface Basemap {
    val id: String

    /** Menu label. Every one is a proper noun, so these are deliberately not translated. */
    val label: String

    /**
     * Vector style served as a MapLibre style document. With [imagery] it is a hybrid map: photographs slipped into the
     * style under its boundaries and labels, so the place names stay sharp vector text.
     */
    data class Vector(
        override val id: String,
        override val label: String,
        val styleUri: String,
        val imagery: HybridImagery? = null,
    ) : Basemap

    /**
     * Classic XYZ raster tiles — everything the OSMdroid map used to serve. [photographic] tiles carry no lettering, so
     * they are drawn at half size: sharper on a phone screen, and nothing on them gets too small to read.
     */
    data class Raster(
        override val id: String,
        override val label: String,
        val spec: RasterTileSpec,
        val photographic: Boolean = false,
    ) : Basemap
}

/**
 * Whether the map is dark at the top of the screen whatever the app's theme: satellite photographs, alone or under a
 * hybrid's labels, and the dark street style. The status bar's icons are drawn light over these.
 */
val Basemap.isDarkUnderStatusBar: Boolean
    get() =
        when (this) {
            is Basemap.Vector -> imagery != null || id == Basemaps.Dark.id
            is Basemap.Raster -> photographic
        }

/** The photographs a hybrid basemap draws, and the style layer they go under (everything from it up stays on top). */
data class HybridImagery(val spec: RasterTileSpec, val belowLayer: String)

/**
 * Basemaps offered by the MapLibre map, in menu order.
 *
 * The three vector styles come from OpenFreeMap, which requires no API key, no registration and imposes no request
 * limits. Only `liberty` is actively maintained upstream; `positron` and `dark` descend from the abandoned OpenMapTiles
 * style set, so if either rots the fix is to vendor its style JSON rather than chase the URL.
 *
 * The raster entries are a 1:1 carry-over of the OSMdroid tile sources so nothing a user had selected disappears in the
 * swap.
 */
object Basemaps {
    /** The catalogue's sources that are photographs, with no lettering baked in. */
    private val PHOTOGRAPHIC = setOf(MapTileCatalogue.EsriImagery.id, MapTileCatalogue.UsgsSatellite.id)

    /** Liberty's first layer above the land, water, roads and buildings: its borders, then every label. */
    private const val HYBRID_BELOW = "boundary_3"

    val Liberty =
        Basemap.Vector(id = "liberty", label = "Liberty", styleUri = "https://tiles.openfreemap.org/styles/liberty")

    val Positron =
        Basemap.Vector(id = "positron", label = "Positron", styleUri = "https://tiles.openfreemap.org/styles/positron")

    val Dark = Basemap.Vector(id = "dark", label = "Dark", styleUri = "https://tiles.openfreemap.org/styles/dark")

    /** The shared catalogue's rasters, as basemaps this renderer can draw. */
    private val catalogueRasters: List<Basemap.Raster> =
        MapTileCatalogue.basemaps.map {
            Basemap.Raster(id = it.id, label = it.label, spec = it.spec, photographic = it.id in PHOTOGRAPHIC)
        }

    /** Satellite imagery: the iPhone app's Satellite. */
    val Satellite: Basemap.Raster = catalogueRasters.first { it.id == MapTileCatalogue.EsriImagery.id }

    /**
     * Satellite imagery under place names: the iPhone app's Hybrid. The names, road numbers and borders are the
     * standard style's own vector layers, drawn over the imagery, so they stay sharp at any zoom. [HYBRID_BELOW] is the
     * first of them in OpenFreeMap's Liberty style; everything beneath it (land, water, roads, buildings) is covered by
     * the photographs.
     */
    val Hybrid: Basemap.Vector =
        Basemap.Vector(
            id = "hybrid",
            label = "Hybrid",
            styleUri = Liberty.styleUri,
            imagery = HybridImagery(spec = Satellite.spec, belowLayer = HYBRID_BELOW),
        )

    /** Menu order: vector styles first, then the raster carry-overs. Hybrid is last so stored indexes keep meaning. */
    val all: List<Basemap> = listOf(Liberty, Positron, Dark) + catalogueRasters + Hybrid

    val default: Basemap = Liberty

    /** What standard mode's Map Style menu offers, as on the iPhone app: Standard, Hybrid, Satellite. */
    val standardModeChoices: List<Basemap> = listOf(default, Hybrid, Satellite)

    /**
     * The style standard mode draws for what is stored: Hybrid or Satellite when one was chosen, otherwise Standard. A
     * style only Expert Mode's Map Options offers (a topo map, say) reads as Standard, since standard mode's menu has
     * no way to show or change it; it comes back when Expert Mode is turned on again.
     */
    fun forStandardMode(selected: Basemap): Basemap = if (selected in standardModeChoices) selected else default

    fun byId(id: String?): Basemap = all.firstOrNull { it.id == id } ?: default
}

/** Vector basemaps arrive as a style document; raster ones draw over a bare one that still declares its fonts. */
internal fun Basemap.toBaseStyle(): BaseStyle = when (this) {
    is Basemap.Vector -> BaseStyle.Uri(styleUri)
    is Basemap.Raster -> RasterBaseStyle
}

/**
 * Where a style gets its font glyphs. The vector styles above declare this same endpoint themselves; it is keyless and
 * unmetered, which is why the basemaps use OpenFreeMap in the first place.
 */
private const val GLYPHS_URL = "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf"

/**
 * The style a raster basemap draws its tiles over.
 *
 * Deliberately not `BaseStyle.Empty`, which is what this used to be. That document declares no `glyphs`, so a style
 * built on it can load no font at all, and a symbol layer carrying text has nothing to render with. The three vector
 * styles bring their own glyph endpoint, which is why the same layers drew there and nowhere else.
 *
 * The cost was not limited to the text. Confirmed by running the desktop app against the same camera on both: with
 * `BaseStyle.Empty` a raster basemap drew its tiles and **no mesh data at all** — not the node chips, and not even the
 * cluster bubbles, which are plain circles with no text in them. The first text layer to fail is `waypoint-label`,
 * composed ahead of the node layers, and everything added after it is lost with it.
 *
 * No sources or layers of its own — the basemap itself is added at runtime as a raster layer over the top of this.
 */
private val RasterBaseStyle: BaseStyle =
    BaseStyle.Json {
        put("version", STYLE_SPEC_VERSION)
        put("name", "Meshtastic raster basemap")
        put("glyphs", GLYPHS_URL)
        putJsonObject("sources") {}
        putJsonArray("layers") {}
    }

/** The MapLibre/Mapbox style specification version every style document here declares. */
private const val STYLE_SPEC_VERSION = 8

/**
 * The zoom levels this basemap actually has data for.
 *
 * The OSMdroid map took these from the tile source itself, so the map would not let you zoom past what the server could
 * serve. Several of these sources stop well short of the map's default ceiling — USGS and Esri at 16, OSM at 19 — and
 * zooming beyond that gets blank or stretched tiles.
 *
 * Vector styles carry their own zoom handling and overzoom cleanly, so they keep the map's default range.
 */
internal fun Basemap.zoomRange(): ClosedFloatingPointRange<Float> = when (this) {
    is Basemap.Vector -> DEFAULT_MIN_ZOOM..DEFAULT_MAX_ZOOM
    is Basemap.Raster -> spec.minZoom.toFloat()..spec.maxZoom.toFloat()
}

/** MaplibreMap's own default zoom range. */
internal const val DEFAULT_MIN_ZOOM = 0f
internal const val DEFAULT_MAX_ZOOM = 20f
