/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.core.ui.component.cards

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.spotube.core.ui.component.AdaptiveDropdownBottomSheet
import org.spotube.spotube.core.ui.component.AdaptiveMenuItem
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.Iconsax3DotsMore
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.player_more_options_content_description

/** The "more" button of a media card: a dropdown on wide screens, a bottom sheet on phones. */
@Composable
internal fun CardMenuButton(
    items: List<AdaptiveMenuItem>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) {
    AdaptiveDropdownBottomSheet(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        items = items,
        modifier = modifier,
        trigger = { open ->
            MillenniumIconButton(
                onClick = open,
                modifier = Modifier.size(size),
                style = MillenniumIconButtonStyle.Secondary
            ) {
                AppIcon(
                    imageVector = Iconsax.Iconsax3DotsMore,
                    contentDescription = stringResource(Res.string.player_more_options_content_description)
                )
            }
        }
    )
}
