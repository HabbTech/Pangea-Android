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
package org.meshtastic.feature.intro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.navigate_back
import org.meshtastic.core.resources.pangea_settings_word
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosColors
import org.meshtastic.core.ui.ios.IosGlassIconButton
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosInset
import org.meshtastic.core.ui.ios.bodyBold
import org.meshtastic.core.ui.ios.brandPrimary
import org.meshtastic.core.ui.ios.brandSecondary
import org.meshtastic.core.ui.ios.increasedContrast
import org.meshtastic.core.ui.ios.iosLastLine
import org.meshtastic.core.ui.ios.leadingSlack
import org.meshtastic.core.ui.ios.title1Bold
import org.meshtastic.core.ui.ios.title2Bold

/** The grey behind a light-mode iOS sheet. */
private val SheetBackdrop = Color(0xFFCFCFD4)

/** Goes back one setup page; null on the first page. Provided by the setup graph. */
@Suppress("CompositionLocalAllowlist")
internal val LocalIntroBack = staticCompositionLocalOf<(() -> Unit)?> { null }

/** True inside [PairRadioSheet]: the setup pages then draw no backdrop or rounded top of their own. */
@Suppress("CompositionLocalAllowlist")
internal val LocalSetupInSheet = staticCompositionLocalOf { false }

/**
 * The sheet every setup page sits on, as on the Pangea iPhone app: rounded top corners over grey, a glass back button
 * when [onBack] is set, scrolling [content] and a [bottom] pinned under it. With [centered] the content doesn't scroll
 * and sits in the middle of the page, as on "You're All Set".
 */
@Composable
internal fun IosSetupSheet(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = LocalIntroBack.current,
    bottom: @Composable () -> Unit = {},
    centered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Ios.colors
    // Setup shows as a sheet over grey, as on iOS: rounded top corners a little below the status bar.
    val sheet = if (c.isDark) c.groupedRow else c.background
    val behind = if (c.isDark) Color.Black else SheetBackdrop
    Column(
        if (LocalSetupInSheet.current) {
            modifier.fillMaxSize().imePadding()
        } else {
            modifier
                .fillMaxSize()
                .background(behind)
                .statusBarsPadding()
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp))
                .background(sheet)
                .imePadding()
        },
    ) {
        // Pages without a back button hide the bar altogether, as iOS does (navigationBarBackButtonHidden).
        if (onBack != null) {
            Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = IosInset)) {
                IosGlassIconButton(
                    IosIcons.ChevronLeft,
                    contentDescription = stringResource(Res.string.navigate_back),
                    onClick = onBack,
                    // The iPhone's back button sits 38 pt down its sheet, a little below the middle of this bar.
                    modifier = Modifier.align(Alignment.CenterStart).offset(y = 6.dp),
                )
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }
        Column(
            Modifier.weight(1f)
                .fillMaxWidth()
                .then(if (centered) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = IosInset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top,
            content = content,
        )
        bottom()
    }
}

/**
 * The gaps down a setup page: above its title, between the title and the explanation, and above the page's own content.
 * Measured from the iPhone app's setup pages, which space the three kinds of page differently.
 */
internal data class SetupGaps(val aboveTitle: Dp, val aboveDescription: Dp, val aboveContent: Dp) {
    companion object {
        /** A title and then the page's rows (App Notifications). */
        val TitleOnly = SetupGaps(aboveTitle = 6.dp, aboveDescription = 0.dp, aboveContent = 15.dp)

        /** A title, a bold explanation, then rows (Phone Location, Bluetooth). */
        val Explained = SetupGaps(aboveTitle = 6.dp, aboveDescription = 36.dp, aboveContent = 8.dp)

        /** A picture, a title, a grey explanation, then a field (the name page). */
        val Plain = SetupGaps(aboveTitle = 9.dp, aboveDescription = 12.dp, aboveContent = 28.dp)

        /** Welcome: no back button and no explanation, the rows close under the title. */
        val Welcome = SetupGaps(aboveTitle = 0.dp, aboveDescription = 0.dp, aboveContent = 9.dp)
    }
}

/** An iPhone's home-indicator area: the least space a setup page leaves under its last control. */
private val HomeIndicatorInset = 34.dp

/**
 * The room under a setup page's last control: the system bar's, and never less than an iPhone's home-indicator area, so
 * the button sits where the iPhone app's does on a phone with a thin gesture bar.
 */
@Composable
internal fun setupBottomInsets(): WindowInsets =
    WindowInsets.navigationBars.union(WindowInsets(bottom = HomeIndicatorInset))

/**
 * One setup page, as on the Pangea iPhone app: a glass back button, a large centred title, an explanation, an icon-led
 * list of what the step is for, and one full-width orange button pinned at the bottom (with an optional Skip link under
 * it). [plainDescription] draws the explanation in grey body text, as the pairing and name pages do.
 */
@Composable
internal fun IosSetupPage(
    title: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    plainDescription: Boolean = false,
    primaryEnabled: Boolean = true,
    skipLabel: String? = null,
    onSkip: () -> Unit = {},
    header: (@Composable () -> Unit)? = null,
    largeTitle: Boolean = false,
    onDescriptionLink: (() -> Unit)? = null,
    gaps: SetupGaps? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val c = Ios.colors
    val spacing =
        gaps
            ?: when {
                description == null -> SetupGaps.TitleOnly
                plainDescription -> SetupGaps.Plain
                else -> SetupGaps.Explained
            }
    IosSetupSheet(
        modifier = modifier,
        bottom = {
            IntroBottomBar(
                onSkip = onSkip,
                onConfigure = onPrimary,
                skipButtonText = skipLabel.orEmpty(),
                configureButtonText = primaryLabel,
                showSkipButton = skipLabel != null,
                configureEnabled = primaryEnabled,
            )
        },
    ) {
        header?.invoke()
        Text(
            text = title.iosLastLine(),
            style = if (largeTitle) Ios.type.largeTitle else Ios.type.title1Bold,
            color = c.label,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = spacing.aboveTitle),
        )
        if (description != null) {
            SetupExplanation(
                description,
                plainDescription,
                onDescriptionLink,
                Modifier.padding(top = spacing.aboveDescription),
            )
        }
        Spacer(Modifier.height(spacing.aboveContent))
        content()
    }
}

/**
 * A setup page's explanation: grey body text ([plain]) on the pairing and name pages, bold on the permission pages,
 * where iOS links the word "settings" to the app's system settings page ([onLink]).
 */
@Composable
private fun SetupExplanation(
    description: String,
    plain: Boolean,
    onLink: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = Ios.colors
    val settingsWord = stringResource(Res.string.pangea_settings_word)
    val linkColor = c.link
    val text =
        remember(description, settingsWord, linkColor, onLink, plain) {
            buildAnnotatedString {
                // A grey explanation keeps a short last word with the one before; a bold one may break after a
                // hyphen ("BLE-" / "based"), as iOS breaks it.
                val shown = if (plain) description.iosLastLine() else description.replace("-", "-\u200B")
                append(shown)
                val at = shown.lastIndexOf(settingsWord)
                if (onLink != null && at >= 0) {
                    addLink(
                        LinkAnnotation.Clickable(
                            tag = "settings",
                            styles = TextLinkStyles(SpanStyle(color = linkColor)),
                        ) {
                            onLink()
                        },
                        at,
                        at + settingsWord.length,
                    )
                }
            }
        }
    var slack by remember { mutableIntStateOf(0) }
    Text(
        text = text,
        // iOS: `.body.bold()` on the permission pages.
        style = if (plain) Ios.type.body else Ios.type.bodyBold,
        color = if (plain) c.secondaryLabel else c.label,
        textAlign = TextAlign.Center,
        onTextLayout = { slack = if (plain) 0 else it.leadingSlack() },
        // iOS keeps a permission page's explanation in a leading-aligned stack with its rows: the lines are centred on
        // each other, and the block starts at the page's margin (seen when no line fills the width, as on the
        // Bluetooth page). Wrapped text here is as wide as the page, so it is moved over.
        modifier =
        modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.placeRelative(-slack, 0) }
        },
    )
}

// The iPhone's setup rows are `.foregroundColor(.primary)` over `.foregroundColor(.secondary)`, which in that app are
// its brand colours: a slate label over a pale explanation. With Increase Contrast on, the plain label colours are
// used instead, since the pale one is hard to read.
internal val IosColors.setupRowTitle: Color
    get() = if (increasedContrast) label else brandPrimary

internal val IosColors.setupRowBody: Color
    get() = if (increasedContrast) secondaryLabel else brandSecondary

/**
 * One point in a setup page's list: an icon, a bold label and a grey explanation, as on the iPhone app.
 *
 * @param feature The [FeatureUIData] containing information for the row.
 */
@Composable
internal fun FeatureRow(feature: FeatureUIData) {
    val c = Ios.colors
    // iOS makeRow: the symbol in a 72 × 60 frame (SF Symbols fill it more than these drawings do, hence the smaller
    // insets), the text 8 pt after it, and 16 pt between rows.
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Box(
            Modifier.size(width = 72.dp, height = 60.dp).padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (feature.capsule) {
                Box(
                    Modifier.size(width = 34.dp, height = 46.dp).clip(RoundedCornerShape(17.dp)).background(c.label),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = null,
                        tint = if (c.isDark) c.groupedRow else c.background,
                        modifier = Modifier.size(28.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = feature.tint ?: c.label,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // A row without a title keeps the title's line, as the iPhone's does (its critical-alerts row), which is
            // what sets that row's words a line lower than its symbol.
            Text(
                text = feature.titleRes?.let { stringResource(it) }.orEmpty(),
                style = Ios.type.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = c.setupRowTitle,
            )
            Text(text = stringResource(feature.subtitleRes), style = Ios.type.footnote, color = c.setupRowBody)
        }
    }
}

/** A section title inside a setup page ("Send Notifications"), as iOS's bold title 2. */
@Composable
internal fun SetupSectionTitle(text: String) {
    Text(
        text = text,
        style = Ios.type.title2Bold,
        color = Ios.colors.label,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
    )
}
