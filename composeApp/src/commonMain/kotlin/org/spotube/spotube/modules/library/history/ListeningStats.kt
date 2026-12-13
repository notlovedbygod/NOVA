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

import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.audioplayer.metadataDurationMs
import org.spotube.spotube.core.audioplayer.trackKey

enum class StatsPeriod(val days: Int?) { Week(7), Month(30), All(null) }

data class StatTrack(val key: String, val title: String, val subtitle: String, val artwork: Any?, val plays: Int, val entry: QueueEntry)

data class StatArtist(val name: String, val plays: Int)

data class ListeningStats(
    val plays: Int = 0,
    /** Sum of the played tracks' lengths: an estimate (a play counts after 30 s, skips included). */
    val listenedMs: Long = 0,
    val topTracks: List<StatTrack> = emptyList(),
    val topArtists: List<StatArtist> = emptyList())

private const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * Statistics of the plays in [period] (counted back from [nowEpochMs]). Ties keep the most recently played first, so
 * the order is stable. A track with several artists counts for each of them. Pure, so it is unit-testable.
 */
fun buildListeningStats(
    history: List<ListeningHistoryEntry>,
    period: StatsPeriod,
    nowEpochMs: Long,
    top: Int = 10): ListeningStats {
    val since = period.days?.let { nowEpochMs - it * DAY_MS }
    val plays = if (since == null) history else history.filter { it.playedAtEpochMs >= since }
    if (plays.isEmpty()) return ListeningStats()
    // History is newest first, and groupBy keeps first-seen order: equal counts stay newest first.
    val tracks = plays.groupBy { it.entry.trackKey() }
        .map { (key, group) ->
            val entry = group.first().entry
            StatTrack(key, entry.statTitle(), entry.statArtists().joinToString(", "), entry.artworkModel, group.size, entry)
        }
        .sortedByDescending { it.plays }
        .take(top)
    val artists = plays.flatMap { play -> play.entry.statArtists().map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
        .groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }
        .take(top)
        .map { StatArtist(it.key, it.value) }
    return ListeningStats(
        plays = plays.size,
        listenedMs = plays.sumOf { it.entry.metadataDurationMs().coerceAtLeast(0) },
        topTracks = tracks,
        topArtists = artists)
}

private fun QueueEntry.statTitle(): String = when (this) {
    is QueueEntry.StreamingTrack -> track.title
    is QueueEntry.LocalTrack -> name
}

private fun QueueEntry.statArtists(): List<String> = when (this) {
    is QueueEntry.StreamingTrack -> track.artists.map { it.name }
    is QueueEntry.LocalTrack -> artists
}
