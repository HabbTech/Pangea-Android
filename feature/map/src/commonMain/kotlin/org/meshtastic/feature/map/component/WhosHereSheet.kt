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
@file:Suppress("MatchingDeclarationName") // The sheet is the file's subject; the entry is what it lists.

package org.meshtastic.feature.map.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.meshtastic.core.repository.PangeaProfileStore
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.close
import org.meshtastic.core.resources.pangea_map_whos_here
import org.meshtastic.core.ui.component.PangeaAvatar
import org.meshtastic.core.ui.component.rememberAvatarBitmap
import org.meshtastic.core.ui.ios.IosAccessory
import org.meshtastic.core.ui.ios.IosRow
import org.meshtastic.core.ui.ios.IosSection
import org.meshtastic.core.ui.ios.IosSheet

/** Someone in a stack of radios on standard mode's map: their radio's number, names and colour. */
data class WhosHereEntry(val nodeNum: Int, val radioName: String, val shortName: String, val color: Color)

/**
 * The radios standard mode lists for a tapped stack: everyone in it but your own, once each (the iPhone app's
 * `MeshMapMK.standardPickerItems`). Your own radio opens nothing in standard mode, so it isn't offered.
 */
fun whosHere(memberNums: List<Int>, myNodeNum: Int?): List<Int> = memberNums.distinct().filter { it != myNodeNum }

/**
 * "Who's Here (N)": standard mode's list for radios in the same spot, by the name and picture each person's profile
 * shows (the iPhone app's `MeshMapProfileRow`). Expert Mode keeps "Nodes at this location" with node chips.
 */
@Composable
fun WhosHereSheet(
    people: List<WhosHereEntry>,
    onPick: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    store: PangeaProfileStore = koinInject(),
) {
    if (people.isEmpty()) return
    // Collected so a name or photo that arrives while the list is open shows up in it.
    val contacts by store.contacts.collectAsStateWithLifecycle()

    IosSheet(
        title = stringResource(Res.string.pangea_map_whos_here, people.size),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        actionLabel = stringResource(Res.string.close),
        onAction = onDismissRequest,
        grouped = true,
        heightFraction = MEDIUM_DETENT,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            IosSection {
                people.forEach { person ->
                    val num = person.nodeNum.toLong() and UINT32_MASK
                    val profile = contacts[num]
                    val hasPhoto = (profile?.savedPhotoVersion ?: 0L) != 0L
                    IosRow(
                        title = store.name(num, person.radioName.takeIf { it.isNotBlank() }),
                        leading = {
                            PangeaAvatar(
                                photo =
                                rememberAvatarBitmap(if (hasPhoto) store.photoData(num)?.toByteArray() else null),
                                emoji = profile?.card?.emoji.orEmpty(),
                                colorIndex = profile?.card?.color,
                                initials = person.shortName,
                                fallbackColor = person.color,
                                size = AVATAR_SIZE.dp,
                            )
                        },
                        leadingWidth = AVATAR_COLUMN.dp,
                        accessory = IosAccessory.Chevron,
                        onClick = { onPick(person.nodeNum) },
                    )
                }
            }
        }
    }
}

/** iOS's medium detent: half the screen, the map still in view above. */
private const val MEDIUM_DETENT = 0.5f

/** The iPhone app draws these avatars at 28 points. */
private const val AVATAR_SIZE = 28
private const val AVATAR_COLUMN = 44

/** Node numbers are unsigned 32-bit; the profile store keys people by that value as a Long. */
private const val UINT32_MASK = 0xFFFFFFFFL
