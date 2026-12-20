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
package org.meshtastic.feature.map.maplibre.layers

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.HillshadeLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.sources.RasterDemEncoding
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.rememberRasterDemTileSource
import org.maplibre.compose.sources.rememberRasterTileSource
import org.meshtastic.feature.map.layers.opacityOf
import org.meshtastic.feature.map.maplibre.style.Basemap
import org.meshtastic.feature.map.maplibre.style.MapOverlay
import org.meshtastic.feature.map.tiles.DemEncoding
import org.meshtastic.feature.map.tiles.RasterTileSpec

internal fun RasterTileSpec.toTileSetOptions(): TileSetOptions =
    TileSetOptions(minZoom = minZoom, maxZoom = maxZoom, attributionHtml = attributionHtml)

/**
 * Renders a raster basemap.
 *
 * Vector basemaps are handed to MapLibre as a style URL and need nothing here; raster ones are drawn as an ordinary
 * layer over the empty style, which keeps both kinds interchangeable from the caller's point of view.
 */
@Composable
internal fun RasterBasemapLayer(basemap: Basemap.Raster) {
    val source =
        if (basemap.photographic) {
            rememberRasterTileSource(
                tiles = basemap.spec.tiles,
                options = basemap.spec.toTileSetOptions(),
                tileSize = basemap.spec.photographTileSize(),
            )
        } else {
            rememberRasterTileSource(tiles = basemap.spec.tiles, options = basemap.spec.toTileSetOptions())
        }
    RasterLayer(id = "basemap-${basemap.id}", source = source)
}

/**
 * A hybrid basemap's photographs, slipped into its vector style under the borders and labels.
 *
 * Anchored by layer id, so the style's own text draws over the imagery as sharp vector lettering. Raster tiles with the
 * names baked in were tried first and came out blurred and three times too large on a phone screen.
 */
@Composable
internal fun HybridImageryLayer(basemap: Basemap.Vector) {
    val imagery = basemap.imagery ?: return
    val source =
        rememberRasterTileSource(
            tiles = imagery.spec.tiles,
            options = imagery.spec.toTileSetOptions(),
            tileSize = imagery.spec.photographTileSize(),
        )
    Anchor.Below(imagery.belowLayer) { RasterLayer(id = "basemap-${basemap.id}-imagery", source = source) }
}

/** Whatever a basemap draws as layers of its own: a raster's tiles, or a hybrid's photographs. */
@Composable
internal fun BasemapContentLayers(basemap: Basemap) {
    when (basemap) {
        is Basemap.Raster -> RasterBasemapLayer(basemap)
        is Basemap.Vector -> HybridImageryLayer(basemap)
    }
}

/**
 * The size a photographic tile is drawn at, in style pixels: half its own size.
 *
 * The renderer's default stretches a 256-pixel tile over 512, which on a phone is six device pixels for every one in
 * the photograph. Lettered tiles need that size to stay readable; photographs have no lettering, so they are drawn four
 * to a default tile and come out sharp.
 */
private fun RasterTileSpec.photographTileSize(): Int = tileSize / 2

/**
 * Renders the toggled overlays, in registry order, above the basemap and below the mesh data.
 *
 * @param opacity per-overlay opacity, keyed by [MapOverlay.id]. See
 *   [org.meshtastic.core.repository.MapPrefs.layerOpacity].
 */
@Composable
internal fun MapOverlayLayers(overlays: List<MapOverlay>, opacity: Map<String, Float>) {
    overlays.forEach { overlay ->
        val layerOpacity = opacity.opacityOf(overlay.id)
        when (overlay) {
            is MapOverlay.Hillshade -> HillshadeOverlayLayer(overlay, layerOpacity)

            is MapOverlay.Raster -> {
                val source =
                    rememberRasterTileSource(tiles = overlay.spec.tiles, options = overlay.spec.toTileSetOptions())
                RasterLayer(id = "overlay-${overlay.id}", source = source, opacity = const(layerOpacity))
            }
        }
    }
}

/**
 * Terrain shading, faded through its own colours.
 *
 * The style spec gives hillshade no opacity property — those colours *are* what gets composited, so scaling their alpha
 * is the fade. The three values restated here are the spec's own defaults; naming them is the only way to reach their
 * alpha.
 */
@Composable
private fun HillshadeOverlayLayer(overlay: MapOverlay.Hillshade, opacity: Float) {
    val source =
        rememberRasterDemTileSource(
            tiles = overlay.spec.tiles,
            options = overlay.spec.toTileSetOptions(),
            // Not the default. MapLibre assumes Mapbox Terrain-RGB; every keyless public DEM is
            // Terrarium, and the mismatch is silent — shading looks plausible but is wrong.
            encoding =
            when (overlay.encoding) {
                DemEncoding.TERRARIUM -> RasterDemEncoding.Terrarium
                DemEncoding.MAPBOX -> RasterDemEncoding.Mapbox
            },
        )
    HillshadeLayer(
        id = "overlay-${overlay.id}",
        source = source,
        shadowColor = const(Color.Black.copy(alpha = opacity)),
        highlightColor = const(Color.White.copy(alpha = opacity)),
        accentColor = const(Color.Black.copy(alpha = opacity)),
    )
}
