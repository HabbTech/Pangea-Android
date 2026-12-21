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

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.map_type_hybrid
import org.meshtastic.core.resources.map_type_satellite
import org.meshtastic.core.resources.pangea_map_style
import org.meshtastic.core.resources.pangea_map_style_standard
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosIcons
import org.meshtastic.core.ui.ios.IosMenu
import org.meshtastic.core.ui.ios.IosMenuItem
import org.meshtastic.feature.map.SharedMapViewModel
import org.meshtastic.feature.map.component.MapButton
import org.meshtastic.feature.map.component.WhosHereEntry
import org.meshtastic.feature.map.component.WhosHereSheet
import org.meshtastic.feature.map.component.whosHere
import org.meshtastic.feature.map.maplibre.geojson.ClusterMember
import org.meshtastic.feature.map.maplibre.style.Basemap
import org.meshtastic.feature.map.maplibre.style.Basemaps

/**
 * Standard mode's one map button, as on the iPhone app (`mapStyleControl`): a menu of the three styles with the current
 * one ticked. Its symbol is a map on Standard and a globe on the two with imagery.
 */
@Composable
internal fun MapStyleButton(selected: Basemap, onSelect: (Basemap) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        // A round glass button with its symbol in the tint, like Expert Mode's row; the pair above it is MapKit's.
        MapButton(
            icon = if (selected == Basemaps.default) IosIcons.Map else IosIcons.Globe,
            contentDescription = stringResource(Res.string.pangea_map_style),
            onClick = { open = true },
        )
        IosMenu(expanded = open, onDismissRequest = { open = false }) {
            Basemaps.standardModeChoices.forEach { choice ->
                IosMenuItem(
                    text =
                    stringResource(
                        when (choice) {
                            Basemaps.Hybrid -> Res.string.map_type_hybrid
                            Basemaps.Satellite -> Res.string.map_type_satellite
                            else -> Res.string.pangea_map_style_standard
                        },
                    ),
                    checkable = true,
                    checked = choice == selected,
                    onClick = {
                        open = false
                        onSelect(choice)
                    },
                )
            }
        }
    }
}

/**
 * Standard mode's answer to a tapped stack of radios: "Who's Here", people by their profile name and picture, without
 * your own radio (it opens nothing in standard mode). With one person left there is nothing to choose, so their profile
 * opens straight away, as on the iPhone app.
 */
@Composable
internal fun WhosHereSlot(members: List<ClusterMember>, onPick: (Int) -> Unit, onClear: () -> Unit) {
    val viewModel: SharedMapViewModel = koinViewModel()
    val myNodeInfo by viewModel.myNodeInfo.collectAsStateWithLifecycle()
    val nodes by viewModel.nodes.collectAsStateWithLifecycle()
    val byNum = remember(nodes) { nodes.associateBy { it.num } }
    val byMember = remember(members) { members.associateBy { it.nodeNum } }
    val people = remember(members, myNodeInfo) { whosHere(members.map { it.nodeNum }, myNodeInfo?.myNodeNum) }
    val currentOnPick by rememberUpdatedState(onPick)
    val currentOnClear by rememberUpdatedState(onClear)

    if (members.isNotEmpty() && people.size < 2) {
        LaunchedEffect(members) {
            currentOnClear()
            people.firstOrNull()?.let { currentOnPick(it) }
        }
        return
    }

    WhosHereSheet(
        people =
        people.map { num ->
            val node = byNum[num]
            WhosHereEntry(
                nodeNum = num,
                radioName = node?.user?.long_name ?: byMember[num]?.longName.orEmpty(),
                shortName = node?.user?.short_name ?: byMember[num]?.shortName.orEmpty(),
                color = node?.let { Color(it.colors.second) } ?: Ios.colors.systemGray,
            )
        },
        onPick = { nodeNum ->
            onClear()
            onPick(nodeNum)
        },
        onDismissRequest = onClear,
    )
}
