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


package org.spotube.spotube.core.audioplayer

import kotlin.time.Clock

/** Stable identity of a queue entry's track: the plugin's track id, or the file path for on-device tracks. */
fun QueueEntry.trackKey(): String = when (this) {
    is QueueEntry.StreamingTrack -> track.id
    is QueueEntry.LocalTrack -> url
}

/** The track's own length from its metadata, 0 when unknown. */
fun QueueEntry.metadataDurationMs(): Long = when (this) {
    is QueueEntry.StreamingTrack -> track.durationMs
    is QueueEntry.LocalTrack -> duration
}

/**
 * Counts how long the current play of a track was actually heard, for scrobbling and listening history.
 *
 * Only time while [PlayerState.PLAYING] counts, as the difference between position ticks: forward seeks and stalls
 * (a jump over [MAX_COUNTED_POSITION_DELTA_MS]) credit nothing, pauses credit nothing. A backward seek to the very
 * start (repeat one, replay) begins a new play. [counted] is for the caller: set it once the play has been used, so
 * each play is used at most once.
 */
class ListenSession(private val nowEpochSeconds: () -> Long = { Clock.System.now().epochSeconds }) {
    var trackKey: String? = null
        private set
    var listenedMs: Long = 0L
        private set

    /** When this play started (the first PLAYING tick), in epoch seconds. */
    var startedAtEpochSeconds: Long? = null
        private set
    var counted: Boolean = false
    private var lastPositionMs: Long? = null

    /**
     * Feeds one playback snapshot. Returns true when it credited listening time to the current play, i.e. when the
     * caller should check its threshold.
     */
    fun update(trackKey: String?, playerState: PlayerState, positionMs: Long): Boolean {
        if (trackKey == null) {
            this.trackKey = null
            restart(null)
            return false
        }
        if (trackKey != this.trackKey) {
            this.trackKey = trackKey
            restart(positionMs)
            return false
        }

        val previousPositionMs = lastPositionMs
        lastPositionMs = positionMs

        if (playerState != PlayerState.PLAYING) return false
        if (startedAtEpochSeconds == null) startedAtEpochSeconds = nowEpochSeconds()
        if (previousPositionMs == null) return false

        val deltaMs = positionMs - previousPositionMs
        if (deltaMs < 0) {
            if (positionMs <= RESTART_POSITION_THRESHOLD_MS) restart(positionMs)
            return false
        }
        if (deltaMs > MAX_COUNTED_POSITION_DELTA_MS) return false

        listenedMs += deltaMs
        return true
    }

    private fun restart(positionMs: Long?) {
        listenedMs = 0L
        startedAtEpochSeconds = null
        lastPositionMs = positionMs
        counted = false
    }

    companion object {
        /** Largest position delta credited as listening, covers position polling jitter. */
        const val MAX_COUNTED_POSITION_DELTA_MS = 2_000L

        /** Positions at or below this are treated as the start of a fresh play. */
        const val RESTART_POSITION_THRESHOLD_MS = 5_000L
    }
}
