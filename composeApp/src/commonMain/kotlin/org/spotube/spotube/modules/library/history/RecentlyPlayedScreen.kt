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
        onDismissClear = viewModel::dismissClear)
}

@Composable
internal fun RecentlyPlayedContent(
    state: RecentlyPlayedUiState,
    onPlay: (RecentlyPlayedRow) -> Unit,
    onClear: () -> Unit,
    onConfirmClear: () -> Unit,
    onDismissClear: () -> Unit) {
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
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                MillenniumButton(onClick = onClear, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.history_clear))
                }
            }
        }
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
