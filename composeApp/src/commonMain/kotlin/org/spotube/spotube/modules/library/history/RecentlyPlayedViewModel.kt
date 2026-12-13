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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.library.LibraryState
import org.spotube.spotube.modules.library.LibraryTab
import org.spotube.spotube.modules.settings.SettingsRepository
import kotlin.time.Clock
import kotlin.time.Instant

data class RecentlyPlayedRow(
    /** Unique within the list (a track can appear on several days). */
    val key: String,
    val title: String,
    val subtitle: String,
    val artwork: Any?,
    /** Local time of the play, "HH:mm". */
    val timeLabel: String,
    val play: ListeningHistoryEntry)

/** [dateLabel] is set for [HistoryDay.Date]; Today and Yesterday are localized by the screen. */
data class RecentlyPlayedSection(val day: HistoryDay, val dateLabel: String?, val rows: List<RecentlyPlayedRow>)

data class RecentlyPlayedUiState(
    val loading: Boolean = true,
    val enabled: Boolean = true,
    /** True when there are plays at all (the filter may still hide them). */
    val hasHistory: Boolean = false,
    val sections: List<RecentlyPlayedSection> = emptyList(),
    val confirmClear: Boolean = false,
    /** History list or Statistics. */
    val showStats: Boolean = false,
    val statsPeriod: StatsPeriod = StatsPeriod.Month,
    val stats: ListeningStats = ListeningStats())

class RecentlyPlayedViewModel(
    private val repository: ListeningHistoryRepository,
    private val audioPlayerQueue: AudioPlayerQueue,
    settingsRepository: SettingsRepository,
    libraryState: LibraryState) : ViewModel() {
    private val confirmClear = MutableStateFlow(false)
    private val view = MutableStateFlow(StatsView())

    val uiState: StateFlow<RecentlyPlayedUiState> = combine(
        repository.history,
        libraryState.queryFlow(LibraryTab.RecentlyPlayed),
        settingsRepository.userSettings.map { it.saveListeningHistory },
        confirmClear,
        view) { history, query, enabled, confirm, view ->
        val now = Clock.System.now().toEpochMilliseconds()
        RecentlyPlayedUiState(
            loading = false,
            enabled = enabled,
            hasHistory = history.isNotEmpty(),
            // Only the shown view is computed.
            sections = if (view.showStats) emptyList() else buildSections(history, query, now, TimeZone.currentSystemDefault()),
            confirmClear = confirm,
            showStats = view.showStats,
            statsPeriod = view.period,
            stats = if (view.showStats) buildListeningStats(history, view.period, now) else ListeningStats())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecentlyPlayedUiState())

    fun showStats(show: Boolean) {
        view.value = view.value.copy(showStats = show)
    }

    fun setStatsPeriod(period: StatsPeriod) {
        view.value = view.value.copy(period = period)
    }

    fun play(track: StatTrack) {
        viewModelScope.launch { audioPlayerQueue.load(listOf(track.entry), autoPlay = true) }
    }

    fun play(row: RecentlyPlayedRow) {
        viewModelScope.launch { audioPlayerQueue.load(listOf(row.play.entry), autoPlay = true) }
    }

    fun requestClear() {
        confirmClear.value = true
    }

    fun dismissClear() {
        confirmClear.value = false
    }

    fun clear() {
        confirmClear.value = false
        viewModelScope.launch { repository.clear() }
    }
}

private data class StatsView(val showStats: Boolean = false, val period: StatsPeriod = StatsPeriod.Month)

/** Filters by title/artists/album (case-insensitive) and groups by day. Pure, so it is unit-testable. */
internal fun buildSections(
    history: List<ListeningHistoryEntry>,
    query: String,
    nowEpochMs: Long,
    timeZone: TimeZone): List<RecentlyPlayedSection> {
    val needle = query.trim()
    val shown = if (needle.isEmpty()) history else history.filter { play ->
        play.entry.searchText().any { it.contains(needle, ignoreCase = true) }
    }
    return groupByDay(shown, nowEpochMs, timeZone).map { group ->
        val dateLabel = (group.day as? HistoryDay.Date)?.date?.let { d ->
            "${d.day.toString().padStart(2, '0')}.${d.month.number.toString().padStart(2, '0')}.${d.year}"
        }
        RecentlyPlayedSection(group.day, dateLabel, group.plays.mapIndexed { i, play ->
            val time = Instant.fromEpochMilliseconds(play.playedAtEpochMs).toLocalDateTime(timeZone).time
            RecentlyPlayedRow(
                key = "${play.playedAtEpochMs}-$i",
                title = play.entry.title(),
                subtitle = play.entry.searchText().drop(1).first(),
                artwork = play.entry.artworkModel,
                timeLabel = "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}",
                play = play)
        })
    }
}

private fun QueueEntry.title(): String = when (this) {
    is QueueEntry.StreamingTrack -> track.title
    is QueueEntry.LocalTrack -> name
}

/** Title, artists, album. */
private fun QueueEntry.searchText(): List<String> = when (this) {
    is QueueEntry.StreamingTrack -> listOf(track.title, track.artists.joinToString(", ") { it.name }, track.album?.title.orEmpty())
    is QueueEntry.LocalTrack -> listOf(name, artists.joinToString(", "), album.orEmpty())
}
