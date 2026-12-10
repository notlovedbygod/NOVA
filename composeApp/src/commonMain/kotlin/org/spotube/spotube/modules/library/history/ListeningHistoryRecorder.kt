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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.ListenSession
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.audioplayer.metadataDurationMs
import org.spotube.spotube.core.audioplayer.trackKey
import org.spotube.spotube.core.di.injectLogger
import org.spotube.spotube.modules.settings.UserSettingsSource
import kotlin.time.Clock

/**
 * Records a play in the listening history once it was actually heard for [listeningHistoryThresholdMs] (pauses and
 * forward seeks don't count, see [ListenSession]), while "Save listening history" is on. Each play is recorded once.
 */
class ListeningHistoryRecorder(
    private val audioPlayer: AudioPlayerInterface,
    private val audioPlayerQueue: AudioPlayerQueue,
    private val settings: UserSettingsSource,
    private val repository: ListeningHistoryRepository,
    private val scope: CoroutineScope) : KoinComponent {
    private val logger by injectLogger<ListeningHistoryRecorder>()
    private val session = ListenSession()

    init {
        scope.launch {
            combine(
                audioPlayerQueue.currentQueueEntryFlow,
                audioPlayer.playerStateFlow,
                audioPlayer.positionFlow,
                audioPlayer.durationFlow) { entry, state, position, duration ->
                Snapshot(entry, state, position.inWholeMilliseconds, duration.inWholeMilliseconds)
            }.collect(::onSnapshot)
        }
    }

    private fun onSnapshot(snapshot: Snapshot) {
        val entry = snapshot.entry
        if (!session.update(entry?.trackKey(), snapshot.state, snapshot.positionMs)) return
        if (entry == null || session.counted) return
        val durationMs = entry.metadataDurationMs().takeIf { it > 0 } ?: snapshot.durationMs
        if (session.listenedMs < listeningHistoryThresholdMs(durationMs)) return
        session.counted = true
        if (!settings.userSettings.value.saveListeningHistory) return

        val play = ListeningHistoryEntry(
            playedAtEpochMs = session.startedAtEpochSeconds?.times(1000) ?: Clock.System.now().toEpochMilliseconds(),
            entry = entry.forHistory())
        scope.launch {
            try {
                repository.record(play)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "Couldn't save a play to the listening history" }
            }
        }
    }

    private data class Snapshot(val entry: QueueEntry?, val state: PlayerState, val positionMs: Long, val durationMs: Long)
}

/**
 * What is stored: the stream URL is a local proxy address that changes between runs (the queue resolves a fresh one
 * on load), and covers of on-device tracks aren't serialized anyway.
 */
internal fun QueueEntry.forHistory(): QueueEntry = when (this) {
    is QueueEntry.StreamingTrack -> copy(url = "", addedBy = "")
    is QueueEntry.LocalTrack -> copy(coverBytes = null, addedBy = "")
}
