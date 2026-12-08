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

package org.spotube.spotube.modules.library.history

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.spotube.spotube.core.audioplayer.QueueEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class ListeningHistoryTest {
    private val tz = TimeZone.UTC
    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0) =
        LocalDateTime(y, m, d, h, min).toInstant(tz).toEpochMilliseconds()

    private fun local(name: String, artist: String = "Artist", album: String? = "Album") =
        QueueEntry.LocalTrack(name = name, artists = listOf(artist), duration = 180_000, album = album, url = "/music/$name.mp3")

    private fun play(name: String, at: Long, artist: String = "Artist") = ListeningHistoryEntry(at, local(name, artist))

    @Test
    fun thresholdIsThirtySecondsOrMostOfAShortTrack() {
        assertEquals(30_000, listeningHistoryThresholdMs(180_000))
        assertEquals(30_000, listeningHistoryThresholdMs(0))
        assertEquals(18_000, listeningHistoryThresholdMs(20_000))
    }

    @Test
    fun newestFirstAndCapped() {
        var history = emptyList<ListeningHistoryEntry>()
        for (i in 1..5) history = appendPlay(history, play("t$i", i.toLong()), limit = 3)
        assertEquals(listOf("t5", "t4", "t3"), history.map { (it.entry as QueueEntry.LocalTrack).name })
    }

    @Test
    fun replayingTheSameTrackMovesItInsteadOfCopying() {
        var history = appendPlay(emptyList(), play("a", 1))
        history = appendPlay(history, play("b", 2))
        history = appendPlay(history, play("b", 3))
        assertEquals(listOf(3L, 1L), history.map { it.playedAtEpochMs })
        // Not consecutive: kept as a separate play.
        history = appendPlay(history, play("a", 4))
        assertEquals(3, history.size)
    }

    @Test
    fun groupsByLocalDay() {
        val now = at(2026, 12, 8, 15)
        val history = listOf(
            play("a", at(2026, 12, 8, 9)),
            play("b", at(2026, 12, 7, 23, 59)),
            play("c", at(2026, 12, 7, 0, 1)),
            play("d", at(2026, 12, 1)))
        val groups = groupByDay(history, now, tz)
        assertEquals(
            listOf(HistoryDay.Today, HistoryDay.Yesterday, HistoryDay.Date(LocalDate(2026, 12, 1))),
            groups.map { it.day })
        assertEquals(listOf(1, 2, 1), groups.map { it.plays.size })
    }

    @Test
    fun sectionsFilterByTitleArtistOrAlbumAndFormatLabels() {
        val now = at(2026, 12, 8, 15)
        val history = listOf(
            play("Song", at(2026, 12, 8, 9, 5), artist = "Nova"),
            play("Other", at(2026, 11, 30, 21, 7), artist = "Someone"))
        val all = buildSections(history, "", now, tz)
        assertEquals(listOf(null, "30.11.2026"), all.map { it.dateLabel })
        assertEquals("09:05", all[0].rows[0].timeLabel)
        assertEquals("Nova", all[0].rows[0].subtitle)
        assertEquals(listOf("Other"), buildSections(history, "someone", now, tz).flatMap { s -> s.rows.map { it.title } })
        assertEquals(emptyList(), buildSections(history, "nothing", now, tz))
    }

    @Test
    fun storedEntriesDropSessionData() {
        val stored = local("x").copy(addedBy = "jam").forHistory() as QueueEntry.LocalTrack
        assertEquals("", stored.addedBy)
        assertEquals("/music/x.mp3", stored.url)
    }
}
