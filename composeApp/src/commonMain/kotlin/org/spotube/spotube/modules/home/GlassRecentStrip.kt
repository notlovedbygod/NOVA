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

package org.spotube.spotube.modules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.engine.AppComponents
import org.spotube.spotube.core.ui.theming.engine.AppState
import org.spotube.spotube.core.ui.theming.engine.ScreensSlots
import org.spotube.spotube.core.ui.component.dragScrollable
import org.spotube.spotube.modules.library.history.RecentlyPlayedRow
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxMusic
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.home_recent_title

private val RecentCircle = 66.dp

/**
 * Glass layout: the latest tracks from this device's listening history as round covers with an accent ring (like a
 * messenger's stories row); tapping one plays it. Nothing is shown while the history is empty.
 */
@Composable
internal fun GlassRecentStrip(rows: List<RecentlyPlayedRow>, onPlay: (RecentlyPlayedRow) -> Unit) {
    if (rows.isEmpty()) return
    val header = AppComponents.slot(ScreensSlots.SectionHeader)[AppState.Default]
    val colors = MillenniumTheme.colors
    val ring = Brush.linearGradient(listOf(colors.accent, Color(0xFFAF52DE)))
    val rowState = rememberLazyListState()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.home_recent_title),
            style = AppTheme.typography.labelLarge,
            color = colors.muted,
            modifier = Modifier.padding(horizontal = header.horizontalPadding)
        )
        LazyRow(
            state = rowState,
            modifier = Modifier.dragScrollable(rowState),
            contentPadding = PaddingValues(horizontal = header.horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(rows, key = { it.key }) { row ->
                Column(
                    Modifier
                        .width(RecentCircle + 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClickLabel = row.title, role = Role.Button) { onPlay(row) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(RecentCircle).border(2.5.dp, ring, CircleShape).padding(5.dp).clip(CircleShape)
                            .background(colors.inset),
                        contentAlignment = Alignment.Center
                    ) {
                        if (row.artwork != null) AsyncImage(
                            model = row.artwork, contentDescription = null,
                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                        ) else AppIcon(Iconsax.IconsaxMusic, contentDescription = null, tint = colors.muted,
                            modifier = Modifier.size(22.dp))
                    }
                    Text(
                        row.title,
                        style = AppTheme.typography.labelMedium,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
    }
}
