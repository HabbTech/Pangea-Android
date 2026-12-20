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
package org.meshtastic.feature.settings.pangea

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.help_and_documentation
import org.meshtastic.core.resources.pangea_help_apple_watch
import org.meshtastic.core.resources.pangea_help_connecting_radios
import org.meshtastic.core.resources.pangea_help_contacts_profiles
import org.meshtastic.core.resources.pangea_help_expert_section
import org.meshtastic.core.resources.pangea_help_faq
import org.meshtastic.core.resources.pangea_help_firmware_updates
import org.meshtastic.core.resources.pangea_help_footer
import org.meshtastic.core.resources.pangea_help_getting_started
import org.meshtastic.core.resources.pangea_help_glossary
import org.meshtastic.core.resources.pangea_help_guides
import org.meshtastic.core.resources.pangea_help_limits
import org.meshtastic.core.resources.pangea_help_local_mesh_discovery
import org.meshtastic.core.resources.pangea_help_logs_storage
import org.meshtastic.core.resources.pangea_help_map
import org.meshtastic.core.resources.pangea_help_map_standard
import org.meshtastic.core.resources.pangea_help_messaging
import org.meshtastic.core.resources.pangea_help_mqtt
import org.meshtastic.core.resources.pangea_help_nodes
import org.meshtastic.core.resources.pangea_help_privacy_security
import org.meshtastic.core.resources.pangea_help_report_problem
import org.meshtastic.core.resources.pangea_help_search
import org.meshtastic.core.resources.pangea_help_settings
import org.meshtastic.core.resources.pangea_help_signal_meter
import org.meshtastic.core.resources.pangea_help_supported_hardware
import org.meshtastic.core.resources.pangea_help_tak
import org.meshtastic.core.resources.pangea_help_telemetry
import org.meshtastic.core.resources.pangea_help_troubleshooting
import org.meshtastic.core.resources.pangea_help_units_locale
import org.meshtastic.core.resources.pangea_help_whats_new
import org.meshtastic.core.resources.pangea_no_results_for
import org.meshtastic.core.resources.pangea_no_results_hint
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosAccessory
import org.meshtastic.core.ui.ios.IosContentUnavailable
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosInset
import org.meshtastic.core.ui.ios.IosPushedScreen
import org.meshtastic.core.ui.ios.IosRow
import org.meshtastic.core.ui.ios.IosSearchField
import org.meshtastic.core.ui.ios.IosSection

/**
 * A guide in Pangea's documentation repository, with the symbol the iPhone app gives it. [keywords] are the words
 * someone might search for that the title doesn't hold; the iPhone app keeps them in English too.
 */
internal data class HelpGuide(
    val path: String,
    val title: StringResource,
    val keywords: List<String> = emptyList(),
    val icon: () -> ImageVector,
)

/** Whether [guide], under its shown [title], answers the search [query]: by title or by one of its keywords. */
internal fun helpGuideMatches(guide: HelpGuide, title: String, query: String): Boolean {
    val wanted = query.trim()
    return wanted.isEmpty() ||
        title.contains(wanted, ignoreCase = true) ||
        guide.keywords.any { it.contains(wanted, ignoreCase = true) }
}

/** Pangea's guides, as Pangea-Apple PangeaHelp lists them. */
object PangeaHelp {
    const val REPOSITORY = "https://github.com/HabbTech/Pangea-Documentation"
    const val REPORT_PROBLEM = "$REPOSITORY/issues/new/choose"

    fun page(path: String): String = "$REPOSITORY/blob/main/$path"
}

internal val standardGuides =
    listOf(
        HelpGuide(
            "docs/getting-started.md",
            Res.string.pangea_help_getting_started,
            listOf("install", "pair", "pairing", "setup", "radio", "bluetooth", "profile", "region"),
        ) {
            IosIcons.Flag
        },
        HelpGuide(
            "docs/messaging.md",
            Res.string.pangea_help_messaging,
            listOf(
                "message",
                "chat",
                "code",
                "group",
                "everyone nearby",
                "mention",
                "delivered",
                "try again",
                "retry",
                "reply",
                "reaction",
            ),
        ) {
            IosIcons.BubblesTwo
        },
        HelpGuide(
            "docs/map.md",
            Res.string.pangea_help_map_standard,
            listOf("map", "location", "where", "gps", "nearby radios"),
        ) {
            IosIcons.MapOutline
        },
        HelpGuide(
            "docs/contacts-and-profiles.md",
            Res.string.pangea_help_contacts_profiles,
            listOf("contact", "profile", "photo", "emoji", "nickname", "name"),
        ) {
            IosIcons.PersonCropCircle
        },
        HelpGuide(
            "docs/privacy-and-security.md",
            Res.string.pangea_help_privacy_security,
            listOf("encryption", "encrypted", "private", "public", "key", "security"),
        ) {
            IosIcons.LockOutline
        },
        HelpGuide(
            "docs/settings.md",
            Res.string.pangea_help_settings,
            listOf("settings", "expert", "battery", "power", "appearance", "dark mode", "clear app data"),
        ) {
            IosIcons.Gear
        },
        HelpGuide(
            "docs/supported-hardware.md",
            Res.string.pangea_help_supported_hardware,
            listOf("hardware", "radio", "device", "firmware", "region", "buy"),
        ) {
            IosIcons.Antenna
        },
        HelpGuide(
            "docs/limits.md",
            Res.string.pangea_help_limits,
            listOf("limit", "length", "size", "characters", "groups", "photo"),
        ) {
            IosIcons.Dial
        },
        HelpGuide(
            "docs/troubleshooting.md",
            Res.string.pangea_help_troubleshooting,
            listOf("problem", "not delivered", "won't connect", "pairing", "missing", "help"),
        ) {
            IosIcons.WrenchScrewdriver
        },
        HelpGuide("docs/faq.md", Res.string.pangea_help_faq, listOf("question", "faq", "range", "cost", "internet")) {
            IosIcons.QuestionCircle
        },
        HelpGuide(
            "docs/glossary.md",
            Res.string.pangea_help_glossary,
            listOf("lora", "mesh", "hop", "hops", "channel", "node", "terms"),
        ) {
            IosIcons.DocText
        },
    )

internal val expertGuides =
    listOf(
        HelpGuide(
            "docs/expert/connecting-radios.md",
            Res.string.pangea_help_connecting_radios,
            listOf("connect", "bluetooth", "ble", "wifi", "tcp", "usb", "serial", "switch radio", "pairing"),
        ) {
            IosIcons.Antenna
        },
        HelpGuide(
            "docs/expert/nodes.md",
            Res.string.pangea_help_nodes,
            listOf("node", "nodes", "trace route", "traceroute", "favorite", "ignore", "role", "hops"),
        ) {
            IosIcons.PointsConnected
        },
        HelpGuide(
            "docs/expert/map.md",
            Res.string.pangea_help_map,
            listOf("map", "waypoint", "offline map", "geofence", "overlay", "geojson", "coverage", "site planner"),
        ) {
            IosIcons.MapOutline
        },
        HelpGuide(
            "docs/expert/signal-meter.md",
            Res.string.pangea_help_signal_meter,
            listOf("signal", "snr", "rssi", "bars", "strength"),
        ) {
            IosIcons.CellularBars
        },
        HelpGuide(
            "docs/expert/telemetry.md",
            Res.string.pangea_help_telemetry,
            listOf(
                "telemetry",
                "sensor",
                "battery",
                "environment",
                "air quality",
                "power",
                "detection sensor",
                "metrics",
            ),
        ) {
            IosIcons.ChartLine
        },
        HelpGuide(
            "docs/expert/local-mesh-discovery.md",
            Res.string.pangea_help_local_mesh_discovery,
            listOf("discovery", "scan", "preset", "modem", "frequency", "slot"),
        ) {
            IosIcons.RadiowavesLeftRight
        },
        HelpGuide(
            "docs/expert/firmware-updates.md",
            Res.string.pangea_help_firmware_updates,
            listOf("firmware", "update", "bootloader", "dfu", "uf2", "flash", "erase"),
        ) {
            IosIcons.ArrowsUpDownSquare
        },
        HelpGuide(
            "docs/expert/mqtt.md",
            Res.string.pangea_help_mqtt,
            listOf("mqtt", "internet", "server", "broker", "gateway", "uplink", "downlink"),
        ) {
            IosIcons.DotRadiowavesUpForward
        },
        HelpGuide(
            "docs/expert/tak.md",
            Res.string.pangea_help_tak,
            listOf("tak", "atak", "itak", "cot", "cursor on target"),
        ) {
            IosIcons.Target
        },
        HelpGuide(
            "docs/expert/apple-watch.md",
            Res.string.pangea_help_apple_watch,
            listOf("watch", "foxhunt", "compass", "direction"),
        ) {
            IosIcons.Clock
        },
        HelpGuide(
            "docs/expert/units-and-locale.md",
            Res.string.pangea_help_units_locale,
            listOf("units", "metric", "imperial", "temperature", "distance", "language", "locale"),
        ) {
            IosIcons.Measurement
        },
        HelpGuide(
            "docs/expert/logs-and-storage.md",
            Res.string.pangea_help_logs_storage,
            listOf("logs", "debug", "export", "csv", "packet stream") +
                listOf("file storage", "app files", "database", "report"),
        ) {
            IosIcons.Scroll
        },
    )

/**
 * Help & Documentation as the iPhone app shows it: a pushed page with a search field, Pangea's guides with their
 * symbols (Expert Mode's own guides under them while it is on), then What's New and Report a Problem. Every row opens
 * the guide in the browser.
 */
@Composable
fun PangeaHelpScreen(expertMode: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    var query by rememberSaveable { mutableStateOf("") }
    val guideTitles = (standardGuides + expertGuides).associate { it.path to stringResource(it.title) }
    fun matches(guide: HelpGuide) = helpGuideMatches(guide, guideTitles[guide.path].orEmpty(), query)
    val standard = standardGuides.filter(::matches)
    val expert = if (expertMode) expertGuides.filter(::matches) else emptyList()

    IosPushedScreen(
        title = stringResource(Res.string.help_and_documentation),
        onBack = onBack,
        modifier = modifier,
        largeTitle = true,
    ) {
        item(key = "search") {
            IosSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(Res.string.pangea_help_search),
                glass = false,
                modifier = Modifier.padding(horizontal = IosInset).padding(top = 4.dp),
            )
        }
        if (standard.isNotEmpty()) {
            item(key = "guides") {
                IosSection(header = stringResource(Res.string.pangea_help_guides)) {
                    standard.forEach { guide ->
                        HelpRow(stringResource(guide.title), guide.icon()) {
                            uriHandler.openUri(PangeaHelp.page(guide.path))
                        }
                    }
                }
            }
        }
        if (expert.isNotEmpty()) {
            item(key = "expert") {
                IosSection(header = stringResource(Res.string.pangea_help_expert_section)) {
                    expert.forEach { guide ->
                        HelpRow(stringResource(guide.title), guide.icon()) {
                            uriHandler.openUri(PangeaHelp.page(guide.path))
                        }
                    }
                }
            }
        }
        if (standard.isEmpty() && expert.isEmpty()) {
            // `ContentUnavailableView.search(text:)`.
            item(key = "none") {
                IosContentUnavailable(
                    icon = IosIcons.Search,
                    title = stringResource(Res.string.pangea_no_results_for, query.trim()),
                    description = stringResource(Res.string.pangea_no_results_hint),
                    modifier = Modifier.padding(top = 96.dp),
                )
            }
        }
        if (query.isBlank()) {
            item(key = "more") {
                IosSection(footer = stringResource(Res.string.pangea_help_footer)) {
                    HelpRow(stringResource(Res.string.pangea_help_whats_new), IosIcons.WandStars) {
                        uriHandler.openUri(PangeaHelp.page("CHANGELOG.md"))
                    }
                    HelpRow(stringResource(Res.string.pangea_help_report_problem), IosIcons.MessageOutline) {
                        uriHandler.openUri(PangeaHelp.REPORT_PROBLEM)
                    }
                }
            }
        }
    }
}

/** A guide's row: its symbol in the label colour, its title, and the arrow iOS puts on a link that leaves the app. */
@Composable
private fun HelpRow(title: String, icon: ImageVector, onClick: () -> Unit) {
    val c = Ios.colors
    IosRow(
        title = title,
        icon = icon,
        iconTint = c.label,
        accessory =
        IosAccessory.Custom {
            Icon(
                IosIcons.ArrowUpForward,
                contentDescription = null,
                tint = c.tertiaryLabel,
                modifier = Modifier.size(14.dp),
            )
        },
        onClick = onClick,
    )
}
