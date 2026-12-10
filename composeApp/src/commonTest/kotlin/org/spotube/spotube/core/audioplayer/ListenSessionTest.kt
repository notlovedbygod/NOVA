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

package org.spotube.spotube.core.audioplayer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListenSessionTest {
    private val session = ListenSession(nowEpochSeconds = { 1_000L })

    /** Plays [seconds] in 1 s ticks from [fromMs]; returns the end position. */
    private fun play(key: String, fromMs: Long, seconds: Int): Long {
        var pos = fromMs
        repeat(seconds) {
            pos += 1_000
            session.update(key, PlayerState.PLAYING, pos)
        }
        return pos
    }

    @Test
    fun countsOnlyPlayingTime() {
        session.update("a", PlayerState.PLAYING, 0)
        play("a", 0, 10)
        session.update("a", PlayerState.PAUSED, 10_000)
        session.update("a", PlayerState.PAUSED, 10_000)
        assertEquals(10_000, session.listenedMs)
        assertEquals(1_000L, session.startedAtEpochSeconds)
    }

    @Test
    fun forwardSeekCreditsNothing() {
        session.update("a", PlayerState.PLAYING, 0)
        play("a", 0, 5)
        assertFalse(session.update("a", PlayerState.PLAYING, 120_000))
        assertEquals(5_000, session.listenedMs)
    }

    @Test
    fun newTrackStartsAFreshPlay() {
        session.update("a", PlayerState.PLAYING, 0)
        play("a", 0, 20)
        session.counted = true
        session.update("b", PlayerState.PLAYING, 0)
        assertEquals(0, session.listenedMs)
        assertFalse(session.counted)
        assertEquals("b", session.trackKey)
    }

    @Test
    fun seekingBackToTheStartIsANewPlay() {
        session.update("a", PlayerState.PLAYING, 0)
        play("a", 0, 40)
        session.counted = true
        session.update("a", PlayerState.PLAYING, 0)
        assertEquals(0, session.listenedMs)
        assertFalse(session.counted)
        // A small backward seek mid-track keeps the play.
        play("a", 0, 40)
        session.counted = true
        session.update("a", PlayerState.PLAYING, 30_000)
        assertTrue(session.counted)
    }

    @Test
    fun noTrackClearsTheSession() {
        session.update("a", PlayerState.PLAYING, 0)
        play("a", 0, 3)
        session.update(null, PlayerState.IDLE, 0)
        assertNull(session.trackKey)
        assertEquals(0, session.listenedMs)
    }
}
