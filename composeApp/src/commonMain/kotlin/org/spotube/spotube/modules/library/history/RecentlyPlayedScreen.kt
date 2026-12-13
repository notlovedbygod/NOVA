/*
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


package org.spotube.spotube.modules.library.history

import androidx.compose.foundation.layout.Arrangement
import spotube.composeapp.generated.resources.stats_footnote
import spotube.composeapp.generated.resources.stats_empty
import spotube.composeapp.generated.resources.stats_top_artists
import spotube.composeapp.generated.resources.stats_top_tracks
import spotube.composeapp.generated.resources.stats_time
import spotube.composeapp.generated.resources.stats_plays
import spotube.composeapp.generated.resources.stats_period_all
import spotube.composeapp.generated.resources.stats_period_month
import spotube.composeapp.generated.resources.stats_period_week
import spotube.composeapp.generated.resources.history_mode_stats
import spotube.composeapp.generated.resources.history_mode_plays
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumListTile
import org.spotube.spotube.core.ui.component.cards.MediaArtwork
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.engine.AppComponents
import org.spotube.spotube.core.ui.theming.engine.AppState
import org.spotube.spotube.core.ui.theming.engine.ContentSlots
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.common_cancel
import spotube.composeapp.generated.resources.history_clear
import spotube.composeapp.generated.resources.history_clear_confirm_action
import spotube.composeapp.generated.resources.history_clear_confirm_message
import spotube.composeapp.generated.resources.history_clear_confirm_title
import spotube.composeapp.generated.resources.history_empty
import spotube.composeapp.generated.resources.history_off
import spotube.composeapp.generated.resources.history_today
import spotube.composeapp.generated.resources.history_yesterday

/** Library → History: plays saved on this device, newest first, grouped by day. Tap a row to play it again. */
@Composable
fun RecentlyPlayedScreen(viewModel: RecentlyPlayedViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecentlyPlayedContent(
        state = state,
        onPlay = viewModel::play,
        onClear = viewModel::requestClear,
        onConfirmClear = viewModel::clear,
        onDismissClear = viewModel::dismissClear,
        onShowStats = viewModel::showStats,
        onStatsPeriod = viewModel::setStatsPeriod,
        onPlayTop = viewModel::play)
}

@Composable
internal fun RecentlyPlayedContent(
    state: RecentlyPlayedUiState,
    onPlay: (RecentlyPlayedRow) -> Unit,
    onClear: () -> Unit,
    onConfirmClear: () -> Unit,
    onDismissClear: () -> Unit,
    onShowStats: (Boolean) -> Unit = {},
    onStatsPeriod: (StatsPeriod) -> Unit = {},
    onPlayTop: (StatTrack) -> Unit = {}) {
    if (state.loading) return
    if (!state.hasHistory) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                stringResource(if (state.enabled) Res.string.history_empty else Res.string.history_off),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center)
        }
        return
    }
    val look = AppComponents.slot(ContentSlots.TrackRow)[AppState.Default]
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp + LocalAppShellBottomInset.current)) {
        if (!state.enabled) {
            item(key = "off") {
                Text(
                    stringResource(Res.string.history_off),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        item(key = "clear") {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ToggleButton(stringResource(Res.string.history_mode_plays), !state.showStats) { onShowStats(false) }
                ToggleButton(stringResource(Res.string.history_mode_stats), state.showStats) { onShowStats(true) }
                Spacer(Modifier.weight(1f))
                if (!state.showStats) MillenniumButton(onClick = onClear, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.history_clear))
                }
            }
        }
        if (state.showStats) statsItems(state, onStatsPeriod, onPlayTop)
        state.sections.forEach { section ->
            item(key = "day-${section.rows.first().key}") {
                Text(
                    when (section.day) {
                        HistoryDay.Today -> stringResource(Res.string.history_today)
                        HistoryDay.Yesterday -> stringResource(Res.string.history_yesterday)
                        is HistoryDay.Date -> section.dateLabel.orEmpty()
                    },
                    style = AppTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AppTheme.colors.onSurface,
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
            }
            items(section.rows, key = { it.key }) { row ->
                MillenniumListTile(
                    onClick = { onPlay(row) },
                    background = look.background,
                    leading = { MediaArtwork(row.artwork, row.title, Modifier.size(look.artworkSize), shape = look.artworkShape) },
                    title = { Text(row.title, style = look.titleStyle, maxLines = 1) },
                    subtitle = row.subtitle.takeIf { it.isNotEmpty() }?.let { { Text(it, style = look.artistStyle, maxLines = 1) } },
                    trailing = { Text(row.timeLabel, style = look.durationStyle) })
            }
        }
    }
    if (state.confirmClear) {
        MillenniumAlertDialog(
            visible = true,
            onDismissRequest = onDismissClear,
            title = { Text(stringResource(Res.string.history_clear_confirm_title)) },
            description = { Text(stringResource(Res.string.history_clear_confirm_message)) }) {
            MillenniumButton(onClick = onDismissClear, style = MillenniumButtonStyle.Secondary) {
                Text(stringResource(Res.string.common_cancel))
            }
            MillenniumButton(onClick = onConfirmClear, style = MillenniumButtonStyle.Danger) {
                Text(stringResource(Res.string.history_clear_confirm_action))
            }
        }
    }
}

@Composable
private fun ToggleButton(label: String, selected: Boolean, onClick: () -> Unit) {
    MillenniumButton(
        onClick = onClick,
        style = if (selected) MillenniumButtonStyle.Primary else MillenniumButtonStyle.Secondary) { Text(label, maxLines = 1) }
}

private fun LazyListScope.statsItems(
    state: RecentlyPlayedUiState,
    onPeriod: (StatsPeriod) -> Unit,
    onPlay: (StatTrack) -> Unit) {
    item(key = "stats-period") {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { period ->
                ToggleButton(
                    stringResource(when (period) {
                        StatsPeriod.Week -> Res.string.stats_period_week
                        StatsPeriod.Month -> Res.string.stats_period_month
                        StatsPeriod.All -> Res.string.stats_period_all
                    }),
                    period == state.statsPeriod) { onPeriod(period) }
            }
        }
    }
    val stats = state.stats
    if (stats.plays == 0) {
        item(key = "stats-empty") {
            Text(
                stringResource(Res.string.stats_empty),
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp))
        }
        return
    }
    item(key = "stats-summary") {
        val minutes = stats.listenedMs / 60_000
        Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.stats_plays, stats.plays), style = AppTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = AppTheme.colors.onSurface)
            Text(stringResource(Res.string.stats_time, (minutes / 60).toInt(), (minutes % 60).toInt()), style = AppTheme.typography.bodyMedium, color = AppTheme.colors.onSurfaceVariant)
        }
    }
    item(key = "stats-tracks-title") { StatsHeader(stringResource(Res.string.stats_top_tracks)) }
    itemsIndexed(stats.topTracks, key = { _, t -> "stats-track-${t.key}" }) { index, track ->
        val look = AppComponents.slot(ContentSlots.TrackRow)[AppState.Default]
        MillenniumListTile(
            onClick = { onPlay(track) },
            background = look.background,
            leading = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${index + 1}", style = look.durationStyle, modifier = Modifier.width(22.dp), textAlign = TextAlign.End)
                    MediaArtwork(track.artwork, track.title, Modifier.size(look.artworkSize), shape = look.artworkShape)
                }
            },
            title = { Text(track.title, style = look.titleStyle, maxLines = 1) },
            subtitle = track.subtitle.takeIf { it.isNotEmpty() }?.let { { Text(it, style = look.artistStyle, maxLines = 1) } },
            trailing = { Text("${track.plays}", style = look.durationStyle) })
    }
    item(key = "stats-artists-title") { StatsHeader(stringResource(Res.string.stats_top_artists)) }
    itemsIndexed(stats.topArtists, key = { _, a -> "stats-artist-${a.name}" }) { index, artist ->
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}", style = AppTheme.typography.bodyMedium, color = AppTheme.colors.onSurfaceVariant,
                modifier = Modifier.width(32.dp), textAlign = TextAlign.End)
            Text(artist.name, style = AppTheme.typography.bodyLarge, color = AppTheme.colors.onSurface, maxLines = 1,
                modifier = Modifier.weight(1f).padding(start = 12.dp))
            Text("${artist.plays}", style = AppTheme.typography.bodyMedium, color = AppTheme.colors.onSurfaceVariant)
        }
    }
    item(key = "stats-footnote") {
        Text(
            stringResource(Res.string.stats_footnote, LISTENING_HISTORY_LIMIT),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
private fun StatsHeader(text: String) {
    Text(
        text,
        style = AppTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = AppTheme.colors.onSurface,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
}
