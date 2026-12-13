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

package org.spotube.spotube.core.sleep

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

sealed interface SleepTimerState {
    data object Off : SleepTimerState
    data class Counting(val remainingMs: Long) : SleepTimerState
    /** Pauses when the current track ends (or the player moves to another one, whichever comes first). */
    data object EndOfTrack : SleepTimerState
}

/**
 * The app-wide sleep timer (Koin single): it outlives the player screens, so closing the player or switching between
 * the phone and desktop players doesn't drop it. One timer at a time; starting a new one replaces the old.
 */
class SleepTimer(
    private val audioPlayer: AudioPlayerInterface,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val _state = MutableStateFlow<SleepTimerState>(SleepTimerState.Off)
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()
    private var job: Job? = null

    fun start(minutes: Long) {
        if (minutes !in 1..MAX_MINUTES) return
        replace {
            // Measured against a monotonic clock, so a slow or suspended tick never stretches the timer.
            val endAt = timeSource.markNow() + minutes.minutes
            while (true) {
                val left = -endAt.elapsedNow()
                if (left <= Duration.ZERO) break
                _state.value = SleepTimerState.Counting(left.inWholeMilliseconds)
                delay(minOf(left, 1.seconds))
            }
            pauseAndStop()
        }
    }

    fun endOfTrack() {
        replace {
            _state.value = SleepTimerState.EndOfTrack
            val nearEnd = combine(audioPlayer.positionFlow, audioPlayer.durationFlow) { position, duration ->
                duration > Duration.ZERO && duration - position <= END_MARGIN
            }
            // Position updates come every ~250 ms and can skip the last window, so a track change or the end of the
            // queue also counts (then the next track may be heard for a moment before the pause).
            merge(
                nearEnd.filter { it }.map { },
                audioPlayer.currentMediaItemFlow.drop(1).map { },
                audioPlayer.completionFlow,
            ).first()
            pauseAndStop()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = SleepTimerState.Off
    }

    private fun replace(block: suspend () -> Unit) {
        job?.cancel()
        job = scope.launch { block() }
    }

    private suspend fun pauseAndStop() {
        runCatching { audioPlayer.pause() }
        _state.value = SleepTimerState.Off
        job = null
    }

    companion object {
        const val MAX_MINUTES = 600L
        val PRESETS = listOf(15L, 30L, 45L, 60L)
        private val END_MARGIN = 400.milliseconds
    }
}
