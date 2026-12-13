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
import kotlin.test.Test
import kotlin.test.assertEquals

class ListeningStatsTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day

    private fun play(name: String, artists: List<String>, daysAgo: Long, durationMs: Long = 180_000) =
        ListeningHistoryEntry(now - daysAgo * day, QueueEntry.LocalTrack(name, artists, durationMs, null, url = "file:///$name"))

    // Newest first, like the repository.
    private val history = listOf(
        play("a", listOf("X"), 0),
        play("b", listOf("Y", "X"), 1),
        play("a", listOf("X"), 2),
        play("c", listOf("Z"), 10),
        play("c", listOf("Z"), 40),
        play("c", listOf("Z"), 41))

    @Test
    fun periodFiltersAndCountsPlays() {
        val week = buildListeningStats(history, StatsPeriod.Week, now)
        assertEquals(3, week.plays)
        assertEquals(3 * 180_000L, week.listenedMs)
        assertEquals(listOf("a" to 2, "b" to 1), week.topTracks.map { it.title to it.plays })
        assertEquals(4, buildListeningStats(history, StatsPeriod.Month, now).plays)
        assertEquals(6, buildListeningStats(history, StatsPeriod.All, now).plays)
    }

    @Test
    fun everyCreditedArtistCounts() {
        val week = buildListeningStats(history, StatsPeriod.Week, now)
        assertEquals(listOf("X" to 3, "Y" to 1), week.topArtists.map { it.name to it.plays })
    }

    @Test
    fun allTimeOrderAndTiesStayNewestFirst() {
        val all = buildListeningStats(history, StatsPeriod.All, now)
        assertEquals(listOf("c" to 3, "a" to 2, "b" to 1), all.topTracks.map { it.title to it.plays })
        val tie = buildListeningStats(listOf(play("new", listOf("N"), 0), play("old", listOf("O"), 1)), StatsPeriod.All, now)
        assertEquals(listOf("new", "old"), tie.topTracks.map { it.title })
    }

    @Test
    fun emptyPeriodGivesEmptyStats() {
        assertEquals(ListeningStats(), buildListeningStats(listOf(play("old", listOf("O"), 50)), StatsPeriod.Week, now))
        assertEquals(ListeningStats(), buildListeningStats(emptyList(), StatsPeriod.All, now))
    }

    @Test
    fun topIsCapped() {
        val many = (1..15).map { play("t$it", listOf("A$it"), 0) }
        val stats = buildListeningStats(many, StatsPeriod.All, now, top = 10)
        assertEquals(10, stats.topTracks.size)
        assertEquals(10, stats.topArtists.size)
    }
}
