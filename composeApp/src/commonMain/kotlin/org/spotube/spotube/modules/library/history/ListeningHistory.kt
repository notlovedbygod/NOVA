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

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.audioplayer.trackKey
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod

/** One play of a track, kept on this device only. [entry] is ready to load into the queue again. */
@Serializable
data class ListeningHistoryEntry(val playedAtEpochMs: Long, val entry: QueueEntry)

/** How many plays are kept; older ones are dropped. */
const val LISTENING_HISTORY_LIMIT = 500

/** A play counts once this much of it was actually heard, or nearly all of a shorter track. */
const val LISTENING_HISTORY_THRESHOLD_MS = 30_000L

/** The listening time after which a play of a track [durationMs] long is recorded (unknown length: 30 s). */
fun listeningHistoryThresholdMs(durationMs: Long): Long =
    if (durationMs in 1 until LISTENING_HISTORY_THRESHOLD_MS) durationMs * 9 / 10 else LISTENING_HISTORY_THRESHOLD_MS

/**
 * Adds [play] at the front, newest first. Playing the same track again right after (repeat one, replay) moves it to
 * the new time instead of filling the list with copies. Keeps at most [limit] plays.
 */
fun appendPlay(
    history: List<ListeningHistoryEntry>,
    play: ListeningHistoryEntry,
    limit: Int = LISTENING_HISTORY_LIMIT): List<ListeningHistoryEntry> {
    val rest = if (history.firstOrNull()?.entry?.trackKey() == play.entry.trackKey()) history.drop(1) else history
    return (listOf(play) + rest).take(limit)
}

/** The day heading of a group of plays. */
sealed interface HistoryDay {
    data object Today : HistoryDay
    data object Yesterday : HistoryDay
    data class Date(val date: LocalDate) : HistoryDay
}

data class HistoryDayGroup(val day: HistoryDay, val plays: List<ListeningHistoryEntry>)

/** Groups newest-first [history] by local calendar day, relative to [nowEpochMs]. */
fun groupByDay(history: List<ListeningHistoryEntry>, nowEpochMs: Long, timeZone: TimeZone): List<HistoryDayGroup> {
    fun dateOf(epochMs: Long) = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(timeZone).date
    val today = dateOf(nowEpochMs)
    val yesterday = today.minus(DatePeriod(days = 1))
    return history.groupBy { dateOf(it.playedAtEpochMs) }.map { (date, plays) ->
        val day = when (date) {
            today -> HistoryDay.Today
            yesterday -> HistoryDay.Yesterday
            else -> HistoryDay.Date(date)
        }
        HistoryDayGroup(day, plays)
    }
}

/** Union of two histories, newest first, the same play (time + track) once, at most [limit] plays. */
fun mergeHistory(
    a: List<ListeningHistoryEntry>,
    b: List<ListeningHistoryEntry>,
    limit: Int = LISTENING_HISTORY_LIMIT): List<ListeningHistoryEntry> =
    (a + b).distinctBy { it.playedAtEpochMs to it.entry.trackKey() }
        .sortedByDescending { it.playedAtEpochMs }
        .take(limit)
