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

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.meshtastic.core.ui.ios.Ios
import org.meshtastic.core.ui.ios.IosSwitch

/**
 * The switch iOS puts under a setup row (a `Toggle` with a labelled symbol).
 *
 * @param icon The label's symbol.
 * @param labelRes The label.
 * @param checked Whether the switch is on.
 * @param onChange A tap on the switch or its label.
 */
internal data class FeatureSwitch(
    val icon: ImageVector,
    val labelRes: StringResource,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit,
)

/**
 * A setup row's switch, as iOS's `Toggle { Label }.fixedSize().scaleEffect(0.85).padding(.leading, 52)`: the symbol,
 * the label and the switch at their natural width, 52 pt in from the rows' edge, drawn at 85% about their middle.
 */
@Composable
internal fun FeatureSwitchRow(switch: FeatureSwitch, modifier: Modifier = Modifier) {
    val c = Ios.colors
    Box(modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
            Modifier.padding(start = SwitchLeading)
                // iOS's `.fixedSize()`: the row keeps its natural width on a narrow phone, where the room left is
                // less than that width but more than the width it is drawn at.
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .scale(SWITCH_SCALE)
                .toggleable(
                    value = switch.checked,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Switch,
                    onValueChange = switch.onChange,
                ),
        ) {
            Icon(switch.icon, contentDescription = null, tint = c.label, modifier = Modifier.size(SwitchSymbol))
            Spacer(Modifier.width(SymbolToLabel))
            Text(stringResource(switch.labelRes), style = Ios.type.body, color = c.label, maxLines = 1)
            Spacer(Modifier.width(LabelToSwitch))
            IosSwitch(checked = switch.checked, onCheckedChange = null)
            // iOS's switch stands in a frame a little wider than its track; the scaling is about the frame's middle.
            Spacer(Modifier.width(SwitchFrameEnd))
        }
    }
}

private val SwitchLeading = 52.dp
private const val SWITCH_SCALE = 0.85f
private val SwitchSymbol = 20.8.dp
private val SymbolToLabel = 7.4.dp
private val LabelToSwitch = 7.2.dp
private val SwitchFrameEnd = 5.5.dp
