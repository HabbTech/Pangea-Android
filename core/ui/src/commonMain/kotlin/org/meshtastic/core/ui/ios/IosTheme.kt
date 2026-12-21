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
@file:Suppress("MagicNumber")

package org.meshtastic.core.ui.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.inter_bold
import org.meshtastic.core.resources.inter_medium
import org.meshtastic.core.resources.inter_regular
import org.meshtastic.core.resources.inter_semibold

/**
 * Pangea's iOS look: the colours, type and shapes of the Pangea iPhone app, so Android matches it pixel for pixel
 * (design/PANGEA-BRAND.md v2). Values are Apple's published system colours and the iOS default ("Large") type scale.
 */
@Immutable
data class IosColors(
    /**
     * The app tint, for orange words, symbols and controls (the iPhone app's `AccentColor` / `pangeaPrimary`): Ember in
     * light mode, Fossil Light in dark mode, each chosen to read at 4.5:1 or better on the surfaces it sits on.
     */
    val tint: Color,
    /**
     * The orange under white words: main buttons, your own chat bubbles, badges, group and channel circles (the iPhone
     * app's `accentFill`). Ember in both modes: white on it is 5.2:1, where on Fossil it was 3.5:1.
     */
    val tintFill: Color,
    /** Words and symbols on [tintFill]. */
    val onTint: Color,
    /** Soft fill for secondary buttons (`pangeaPrimaryContainer`) and the text on it. */
    val tintContainer: Color,
    val onTintContainer: Color,
    val expertCaption: Color,
    /** Plain screens (Chats, a chat) — `systemBackground`. */
    val background: Color,
    /** Settings-style screens behind the cards — `systemGroupedBackground`. */
    val groupedBackground: Color,
    /** Cards and rows on a grouped screen — `secondarySystemGroupedBackground`. */
    val groupedRow: Color,
    /** Fields inside a card, and sheets' fields — `tertiarySystemFill` over the row. */
    val fieldFill: Color,
    /** `.tertiarySystemFill`: search fields, translucent so they darken whatever they sit on. */
    val searchFill: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val separator: Color,
    /** Glass circle buttons and the floating tab bar. */
    val chrome: Color,
    val chromeSelected: Color,
    val chromeShadow: Color,
    /** Their messages: the iPhone app's `MeshtasticBubble` and, for the words in it, `MeshtasticBubbleText`. */
    val incomingBubble: Color,
    val incomingBubbleText: Color,
    val systemGray: Color,
    val systemGray4: Color,
    val systemRed: Color,
    val systemGreen: Color,
    val systemBlue: Color,
    /** iOS's `MeshtasticLink`: links in messages others sent, and the "settings" links on the setup pages. */
    val link: Color,
    /** `.orange`: warnings that aren't errors. */
    val systemOrange: Color,
    /** `.yellow`: favourites' stars and an open lock. */
    val systemYellow: Color,
    /** `.background.secondary` inside a sheet: cards and fields on the setup pages. */
    val secondaryFill: Color,
    /** The globe circle for Everyone Nearby. */
    val everyoneNearby: Color,
    val isDark: Boolean,
)

/** Ember: the tint in light mode, and the fill under white words in both modes. */
val PangeaEmber = Color(0xFFC2410C)

/** Fossil Light: the tint in dark mode. */
val PangeaFossilLight = Color(0xFFF26A2E)

// The iPhone app gives SwiftUI's own colour names its brand palette (Color+Brand.swift): where its code asks for
// `Color.primary`, `Color.secondary`, `Color.green`, `Color.orange`, `Color.red` or `Color.blue` (and so
// `.foregroundColor(.secondary)`) it gets these, not the system colours. `.foregroundStyle(.secondary)` and the like
// still give the system ones. So a screen ported from Swift takes its colour from how the Swift names it.

/** The iPhone app's `Color.primary`: a slate label, near-white in dark mode. */
val IosColors.brandPrimary: Color
    get() = if (isDark) Color(0xFFF5F6FA) else Color(0xFF3D3E50)

/**
 * The iPhone app's `Color.secondary`: a pale grey, dark slate in dark mode. Paler than the system's secondary label.
 */
val IosColors.brandSecondary: Color
    get() = if (isDark) Color(0xFF555668) else Color(0xFFB8BAC8)

/** The iPhone app's `Color.green`: "connected", success. */
val IosColors.brandGreen: Color
    get() = if (isDark) Color(0xFF67EA94) else Color(0xFF3FB86D)

/** The iPhone app's `Color.orange`: a warning. The same in both modes. */
val IosColors.brandOrange: Color
    get() = Color(0xFFE8A33E)

/** The iPhone app's `Color.red`: an error. The same in both modes. */
val IosColors.brandRed: Color
    get() = Color(0xFFE05252)

/** The iPhone app's `Color.blue`: information. The same in both modes. */
val IosColors.brandBlue: Color
    get() = Color(0xFF5C6BC0)

/** The iPhone app's `Color.onSurfaceVariant`: previews and times in Expert Mode's message lists. */
val IosColors.onSurfaceVariant: Color
    get() = if (isDark) Color(0xFFBDBFCF) else Color(0xFF5C5E78)

/** SwiftUI's `.brightness(amount)`: each of red, green and blue raised by [amount] of full scale. */
fun Color.brightened(amount: Float): Color = Color(
    red = (red + amount).coerceIn(0f, 1f),
    green = (green + amount).coerceIn(0f, 1f),
    blue = (blue + amount).coerceIn(0f, 1f),
    alpha = alpha,
)

/** True with Increase Contrast on (the theme then carries the high-contrast tint). */
val IosColors.increasedContrast: Boolean
    get() = tint == PangeaEmberHighContrast || tint == PangeaFossilLightHighContrast

/**
 * SwiftUI's `.secondary` inside a button or a list row that opens something: the row's own colour at half strength (the
 * chat list's previews and times), which is a little darker than the secondary label.
 */
val IosColors.secondaryInRow: Color
    get() = label.copy(alpha = 0.5f)

/**
 * iOS 26's list separator: a full point thick and much fainter than the old hairline. Translucent, so it reads the same
 * on a page, on a card and on a pressed row.
 */
val IosColors.rule: Color
    get() = if (isDark) Color(0x80545458) else Color(0x1F3C3C43)

/** How thick [rule] is drawn. */
val IosRuleThickness = 1.dp

// The bold forms of three styles, each with its own fit: against San Francisco's bold, Inter's bold runs a different
// amount wide at each size than Inter's regular does against San Francisco's regular.

/** [IosTypography.title1] in bold: a setup page's title. */
val IosTypography.title1Bold: TextStyle
    get() =
        title1.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (TITLE1_TRACKING / TITLE1_SIZE + TIGHTEN_TITLE1_BOLD).em,
        )

/** [IosTypography.title2] in bold: a section title on a page. */
val IosTypography.title2Bold: TextStyle
    get() =
        title2.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (TITLE2_TRACKING / TITLE2_SIZE + TIGHTEN_TITLE2_BOLD).em,
        )

/** [IosTypography.body] in bold (SwiftUI's `.body.bold()`): the explanation on a permission page. */
val IosTypography.bodyBold: TextStyle
    get() = body.copy(fontWeight = FontWeight.Bold, letterSpacing = (BODY_TRACKING / BODY_SIZE + TIGHTEN_BODY_BOLD).em)

private const val TITLE1_TRACKING = 0.38f
private const val TITLE1_SIZE = 28
private const val BODY_TRACKING = -0.43f
private const val BODY_SIZE = 17

private const val TITLE2_TRACKING = -0.26f
private const val TITLE2_SIZE = 22

/** The tints the iPhone app uses with Increase Contrast on: darker in light mode, lighter in dark mode. */
val PangeaEmberHighContrast = Color(0xFFA8380A)
val PangeaFossilLightHighContrast = Color(0xFFF58A5C)

val LightIosColors =
    IosColors(
        tint = PangeaEmber,
        tintFill = PangeaEmber,
        onTint = Color.White,
        tintContainer = Color(0xFFFFDBCB),
        onTintContainer = Color(0xFF3B0900),
        expertCaption = Color(0xFF2855A8),
        background = Color.White,
        groupedBackground = Color(0xFFF2F2F7),
        groupedRow = Color.White,
        fieldFill = Color(0xFFEEEEEF),
        searchFill = Color(0x13000000),
        label = Color.Black,
        secondaryLabel = Color(0x993C3C43),
        tertiaryLabel = Color(0x4D3C3C43),
        separator = Color(0xFFC6C6C8),
        chrome = Color(0xF7FFFFFF),
        chromeSelected = Color(0xFFEDEDED),
        chromeShadow = Color(0x26000000),
        incomingBubble = Color(0xFFE8E9F0),
        incomingBubbleText = Color(0xFF3D3E50),
        systemGray = Color(0xFF8E8E93),
        systemGray4 = Color(0xFFD1D1D6),
        systemRed = Color(0xFFFF3B30),
        systemGreen = Color(0xFF34C759),
        systemBlue = Color(0xFF0088FF),
        link = Color(0xFF5C6BC0),
        systemOrange = Color(0xFFFF9500),
        systemYellow = Color(0xFFFFCC00),
        secondaryFill = Color(0xFFF2F2F7),
        everyoneNearby = Color(0xFF3355A6),
        isDark = false,
    )

val DarkIosColors =
    IosColors(
        tint = PangeaFossilLight,
        tintFill = PangeaEmber,
        onTint = Color.White,
        tintContainer = Color(0xFF7A2E04),
        onTintContainer = Color(0xFFFFDBCB),
        expertCaption = Color(0xFFB0BFF0),
        background = Color.Black,
        groupedBackground = Color.Black,
        groupedRow = Color(0xFF1C1C1E),
        fieldFill = Color(0xFF2C2C2E),
        searchFill = Color(0x1FFFFFFF),
        label = Color.White,
        secondaryLabel = Color(0x99EBEBF5),
        tertiaryLabel = Color(0x4DEBEBF5),
        separator = Color(0xFF38383A),
        chrome = Color(0xF21C1C1E),
        chromeSelected = Color(0xFF3A3A3C),
        chromeShadow = Color(0x66000000),
        incomingBubble = Color(0xFF3D3E50),
        incomingBubbleText = Color(0xFFF5F6FA),
        systemGray = Color(0xFF8E8E93),
        systemGray4 = Color(0xFF3A3A3C),
        systemRed = Color(0xFFFF453A),
        systemGreen = Color(0xFF30D158),
        systemBlue = Color(0xFF0091FF),
        link = Color(0xFF9BA8E0),
        systemOrange = Color(0xFFFF9F0A),
        systemYellow = Color(0xFFFFD60A),
        secondaryFill = Color(0xFF2C2C2E),
        everyoneNearby = Color(0xFF3355A6),
        isDark = true,
    )

/** The iOS text styles (Dynamic Type "Large"), set in Inter because San Francisco is licensed for Apple platforms. */
@Immutable
data class IosTypography(
    val largeTitle: TextStyle,
    val title1: TextStyle,
    val title2: TextStyle,
    val title3: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val callout: TextStyle,
    val subheadline: TextStyle,
    val footnote: TextStyle,
    val caption1: TextStyle,
    val caption2: TextStyle,
    /** Personal codes, like `@0500-000V`: monospaced so they read character by character. */
    val code: TextStyle,
)

/**
 * Inter does not run the same width as San Francisco at the same size, so each style's tracking is Apple's published
 * figure plus a correction, to keep words as wide, and line breaks where, iOS has them. This is the correction for the
 * styles not measured one by one (the captions).
 */
private const val INTER_TIGHTEN = -0.012f

// How much each style is tightened, in em. San Francisco is two designs, a wide one for text sizes and a narrow one
// for titles, where Inter is one: so against the iPhone app's own screens Inter comes out up to 5% too wide in titles
// and up to 3% too narrow in body text under one figure for all. These are fitted to the same words measured on both.
private const val TIGHTEN_LARGE_TITLE = -0.042f
private const val TIGHTEN_TITLE1 = -0.038f
private const val TIGHTEN_TITLE1_BOLD = -0.043f
private const val TIGHTEN_TITLE2 = -0.030f
private const val TIGHTEN_TITLE2_BOLD = -0.015f
private const val TIGHTEN_BODY_BOLD = 0.003f
private const val TIGHTEN_TITLE3 = -0.016f
private const val TIGHTEN_HEADLINE = 0.006f
private const val TIGHTEN_BODY = -0.004f
private const val TIGHTEN_SMALL_TEXT = -0.006f

fun iosTypography(family: FontFamily): IosTypography {
    fun style(
        size: Int,
        line: Int,
        tracking: Float,
        weight: FontWeight = FontWeight.Normal,
        tighten: Float = INTER_TIGHTEN,
    ) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = (tracking / size + tighten).em,
    )
    return IosTypography(
        largeTitle = style(34, 41, 0.40f, FontWeight.Bold, TIGHTEN_LARGE_TITLE),
        title1 = style(TITLE1_SIZE, 34, TITLE1_TRACKING, tighten = TIGHTEN_TITLE1),
        title2 = style(TITLE2_SIZE, 28, TITLE2_TRACKING, tighten = TIGHTEN_TITLE2),
        title3 = style(20, 25, -0.45f, tighten = TIGHTEN_TITLE3),
        headline = style(17, 22, -0.43f, FontWeight.SemiBold, TIGHTEN_HEADLINE),
        body = style(BODY_SIZE, 22, BODY_TRACKING, tighten = TIGHTEN_BODY),
        callout = style(16, 21, -0.31f, tighten = TIGHTEN_BODY),
        subheadline = style(15, 20, -0.23f, tighten = TIGHTEN_SMALL_TEXT),
        footnote = style(13, 18, -0.08f, tighten = TIGHTEN_SMALL_TEXT),
        caption1 = style(12, 16, 0f),
        caption2 = style(11, 13, 0.06f),
        code = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 17.sp, lineHeight = 22.sp),
    )
}

/**
 * Inter 3.19 in the four weights iOS's text styles use: Regular, Medium, SemiBold and Bold (SIL Open Font License 1.1;
 * the licence ships with the app as `files/inter-font-license.txt`).
 */
@Composable
fun interFontFamily(): FontFamily = FontFamily(
    Font(Res.font.inter_regular, FontWeight.Normal),
    Font(Res.font.inter_medium, FontWeight.Medium),
    Font(Res.font.inter_semibold, FontWeight.SemiBold),
    Font(Res.font.inter_bold, FontWeight.Bold),
)

/**
 * The colours of a sheet in Dark Mode: iOS lifts a sheet off the screen by drawing it in its *elevated* greys, so the
 * sheet is #1C1C1E rather than black and its cards and fields one step lighter. Light Mode has no elevated set.
 */
fun IosColors.elevated(): IosColors = if (!isDark) {
    this
} else {
    copy(
        background = Color(0xFF1C1C1E),
        groupedBackground = Color(0xFF1C1C1E),
        groupedRow = Color(0xFF2C2C2E),
        fieldFill = Color(0xFF3A3A3C),
        separator = Color(0xFF48484A),
        chrome = Color(0xFF2C2C2E),
    )
}

/**
 * The iOS colours for this appearance. With [increasedContrast] only the tint changes, as in the iPhone app's
 * `AccentColor` asset; the fill under white words stays Ember, which already reads at 5.2:1.
 */
fun iosColors(dark: Boolean, increasedContrast: Boolean = false): IosColors {
    val base = if (dark) DarkIosColors else LightIosColors
    if (!increasedContrast) return base
    return base.copy(tint = if (dark) PangeaFossilLightHighContrast else PangeaEmberHighContrast)
}

@Suppress("CompositionLocalAllowlist")
val LocalIosColors = staticCompositionLocalOf { LightIosColors }

@Suppress("CompositionLocalAllowlist")
val LocalIosTypography = staticCompositionLocalOf { iosTypography(FontFamily.Default) }

/** `Ios.colors.tint`, `Ios.type.headline`, … — the iOS look, read from the theme. */
object Ios {
    val colors: IosColors
        @Composable @ReadOnlyComposable
        get() = LocalIosColors.current

    val type: IosTypography
        @Composable @ReadOnlyComposable
        get() = LocalIosTypography.current
}
