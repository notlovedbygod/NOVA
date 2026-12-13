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

package org.spotube.spotube.core.sleep

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.spotube.spotube.core.audioplayer.FakeAudioPlayer
import org.spotube.spotube.core.audioplayer.MediaItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SleepTimerTest {
    private fun item(title: String) = MediaItem(title, "A", "B", 3.minutes, "", "file:///$title.mp3")

    @Test
    fun countsDownAndPausesOnce() = runTest {
        val player = FakeAudioPlayer()
        val timer = SleepTimer(player, backgroundScope, testTimeSource)
        timer.start(15)
        runCurrent()
        assertIs<SleepTimerState.Counting>(timer.state.value)
        advanceTimeBy(14.minutes)
        runCurrent()
        assertEquals(0, player.pauseCallCount)
        assertEquals(60_000L, (timer.state.value as SleepTimerState.Counting).remainingMs)
        advanceTimeBy(61.seconds)
        runCurrent()
        assertEquals(1, player.pauseCallCount)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun cancelStopsWithoutPausing() = runTest {
        val player = FakeAudioPlayer()
        val timer = SleepTimer(player, backgroundScope, testTimeSource)
        timer.start(1)
        runCurrent()
        timer.cancel()
        advanceTimeBy(2.minutes)
        runCurrent()
        assertEquals(0, player.pauseCallCount)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun rejectsOutOfRangeMinutes() = runTest {
        val timer = SleepTimer(FakeAudioPlayer(), backgroundScope, testTimeSource)
        timer.start(0)
        timer.start(SleepTimer.MAX_MINUTES + 1)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun endOfTrackPausesNearTheEnd() = runTest {
        val player = FakeAudioPlayer()
        player.setCurrentItem(item("one"))
        player.setDuration(3.minutes)
        player.setPosition(1.minutes)
        val timer = SleepTimer(player, backgroundScope, testTimeSource)
        timer.endOfTrack()
        runCurrent()
        assertEquals(SleepTimerState.EndOfTrack, timer.state.value)
        assertEquals(0, player.pauseCallCount)
        player.setPosition(3.minutes - 0.2.seconds)
        runCurrent()
        assertEquals(1, player.pauseCallCount)
        assertEquals(SleepTimerState.Off, timer.state.value)
    }

    @Test
    fun endOfTrackAlsoPausesOnTrackChange() = runTest {
        val player = FakeAudioPlayer()
        player.setCurrentItem(item("one"))
        val timer = SleepTimer(player, backgroundScope, testTimeSource)
        timer.endOfTrack()
        runCurrent()
        player.setCurrentItem(item("two"))
        runCurrent()
        assertEquals(1, player.pauseCallCount)
    }
}
