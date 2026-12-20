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

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.shadow.DropShadowPainter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.meshtastic.core.ui.util.supportsBackdropBlur

/**
 * What lies behind a pane of glass: a recording of the content under it, which the glass draws again, blurred. One is
 * made by whatever owns both the content and the bars that float over it (the app shell, for the tab bar).
 */
@Stable
class IosGlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    /** Where the recorded content sits in the window, so glass can line its copy up with the real thing. */
    internal var origin by mutableStateOf(Offset.Zero)

    /**
     * The window the content is in. Glass in another window (a sheet or menu opened from a bar inherits the bar's
     * backdrop) can't line up with it, and falls back to a plain fill.
     */
    internal var root: LayoutCoordinates? = null
}

@Composable
fun rememberIosGlassBackdrop(): IosGlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { IosGlassBackdrop(layer) }
}

/**
 * The backdrop for glass drawn here, or null where there is nothing to blur (or the content can't be recorded, as with
 * the map, which draws on its own surface): glass then falls back to a plain translucent fill.
 */
@Suppress("CompositionLocalAllowlist")
val LocalIosGlassBackdrop = staticCompositionLocalOf<IosGlassBackdrop?> { null }

/** Records everything drawn under this modifier into [backdrop], and draws it as usual. */
fun Modifier.iosGlassSource(backdrop: IosGlassBackdrop): Modifier = onGloballyPositioned {
    backdrop.origin = it.positionInRoot()
    backdrop.root = it.findRootCoordinates()
}
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/**
 * iOS 26's glass as a background: whatever is behind this element, blurred, under a wash of [tint]. Clip the element to
 * its shape first. Where the platform can't blur what's behind (before Android 12) or nothing has been recorded, it is
 * filled with [fallback] instead.
 */
@Composable
fun Modifier.iosGlass(tint: Color, fallback: Color, blurRadius: Dp = GlassBlur): Modifier {
    val backdrop = LocalIosGlassBackdrop.current
    if (backdrop == null || !supportsBackdropBlur()) return background(fallback)
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    var sameWindow by remember { mutableStateOf(false) }
    return onGloballyPositioned {
        position = it.positionInRoot()
        sameWindow = it.findRootCoordinates() === backdrop.root
    }
        .drawBehind {
            if (!sameWindow) {
                drawRect(fallback)
                return@drawBehind
            }
            drawBlurred(blurred, backdrop, position, blurRadius.toPx())
            drawRect(tint)
        }
}

/** Draws the part of [backdrop] under an element at [position] into [blurred], and that onto the element. */
private fun DrawScope.drawBlurred(blurred: GraphicsLayer, backdrop: IosGlassBackdrop, position: Offset, radius: Float) {
    blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
    blurred.record(size = IntSize(size.width.toInt(), size.height.toInt())) {
        // The backdrop's own picture, moved so the part under this element is what lands here.
        translate(backdrop.origin.x - position.x, backdrop.origin.y - position.y) { drawLayer(backdrop.layer) }
    }
    drawLayer(blurred)
}

/**
 * iOS 26's scroll edge effect, for the strip a top bar's buttons float in: the content passing under it blurs and fades
 * into the page colour toward the top of the screen, instead of being cut off by a solid bar. [page] is the screen's
 * background. Without a backdrop it is the plain fade to [page] it was before.
 */
@Composable
fun Modifier.iosScrollEdge(page: Color): Modifier {
    val solidFade = Brush.verticalGradient(0f to page, EDGE_SOLID to page, 1f to page.copy(alpha = 0f))
    val backdrop = LocalIosGlassBackdrop.current
    if (backdrop == null || !supportsBackdropBlur()) return background(solidFade)
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    var sameWindow by remember { mutableStateOf(false) }
    return onGloballyPositioned {
        position = it.positionInRoot()
        sameWindow = it.findRootCoordinates() === backdrop.root
    }
        // Its own layer, so the fade-out below cuts into the blurred copy only and not the page under the bar.
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawBehind {
            if (!sameWindow) {
                drawRect(solidFade)
                return@drawBehind
            }
            drawBlurred(blurred, backdrop, position, EdgeBlur.toPx())
            // More of the page colour toward the top, where the status bar is.
            drawRect(
                Brush.verticalGradient(
                    0f to page.copy(alpha = EDGE_TOP_WASH),
                    EDGE_SOLID to page.copy(alpha = EDGE_MID_WASH),
                    1f to page.copy(alpha = 0f),
                ),
            )
            // The blurred copy thins out to nothing at the strip's lower edge, so there is no line where it stops.
            drawRect(
                Brush.verticalGradient(EDGE_SOLID to Color.Black, 1f to Color.Transparent),
                blendMode = BlendMode.DstIn,
            )
        }
}

private val EdgeBlur = 14.dp
private const val EDGE_SOLID = 0.62f
private const val EDGE_TOP_WASH = 0.97f
private const val EDGE_MID_WASH = 0.86f

/** Enough to turn text behind the glass into soft patches of colour, as iOS's does. */
private val GlassBlur = 22.dp

/** The wash over blurred content that makes glass: mostly the bar's own colour, with the page showing through. */
val IosColors.chromeGlass: Color
    get() = if (isDark) DarkGlass else chrome.copy(alpha = LIGHT_GLASS_ALPHA)

private const val LIGHT_GLASS_ALPHA = 0.72f

/** Dark glass over black is the iPhone's (25, 25, 25): a little lighter than the bar colour, still see-through. */
private val DarkGlass = Color(0xA3272729)

/** The light edge iOS 26 gives dark glass, which is what separates it from a black page. */
private const val DARK_GLASS_RIM = 0.1f

// The shadow iOS 26 casts round floating glass, fitted to the iPhone app's screens. A round button's is about 4% black
// at its lower edge, 2% at its top, and gone 30 pt out; the tab bar's is fainter and wider. Material's elevation shadow
// under the same shapes is a third as strong, which is why a glass button all but vanished on a white page.
private val ControlShadowBlur = 26.dp
private val ControlShadowDrop = 6.dp
private const val CONTROL_SHADOW = 0.09f
private val BarShadowBlur = 34.dp
private val BarShadowDrop = 10.dp
private const val BAR_SHADOW = 0.095f
private const val DARK_SHADOW = 0.4f

/**
 * The soft shadow round a piece of floating glass of this [shape]: a control's (a round button, a capsule), or with
 * [bar] the tab bar's. It is drawn only outside the shape, because glass is see-through and a shadow under it would
 * grey the glass itself. Unlike `Modifier.shadow` it does not clip, so follow it with `clip(shape)`.
 */
fun Modifier.iosGlassShadow(shape: Shape, colors: IosColors, bar: Boolean = false): Modifier = drawWithCache {
    val shadow =
        Shadow(
            radius = if (bar) BarShadowBlur else ControlShadowBlur,
            color = Color.Black,
            offset = DpOffset(0.dp, if (bar) BarShadowDrop else ControlShadowDrop),
            alpha =
            when {
                colors.isDark -> DARK_SHADOW
                bar -> BAR_SHADOW
                else -> CONTROL_SHADOW
            },
        )
    val painter = DropShadowPainter(shape, shadow)
    val glass = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val rim = Stroke(width = 1.dp.toPx())
    onDrawWithContent {
        clipPath(glass, ClipOp.Difference) { with(painter) { draw(size) } }
        drawContent()
        if (colors.isDark) drawPath(glass, Color.White.copy(alpha = DARK_GLASS_RIM), style = rim)
    }
}
