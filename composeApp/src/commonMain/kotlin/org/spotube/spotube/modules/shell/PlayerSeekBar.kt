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

package org.spotube.spotube.modules.shell

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlin.math.abs
import org.spotube.millennium.composables.MillenniumSlider

/**
 * What the seek bar shows: the finger's place only while a finger is on the bar, then the place just sought to until
 * playback gets there (so the thumb doesn't jump back for a moment), otherwise the playback position. A drag value
 * left behind by a gesture the slider never finished can't be shown once the finger is up, whatever the cause.
 */
internal fun seekBarValue(progress: Float, fingerDown: Boolean, dragValue: Float?, pendingSeek: Float?): Float = when {
    fingerDown && dragValue != null -> dragValue
    pendingSeek != null && abs(progress - pendingSeek) > SEEK_ARRIVED_TOLERANCE -> pendingSeek
    else -> progress
}

private const val SEEK_ARRIVED_TOLERANCE = 0.01f
/** After this, a seek that playback never reached (refused, still buffering) stops holding the thumb. */
private const val PENDING_SEEK_MILLIS = 1_500L

/**
 * The playback seek bar of every player. While a finger drags it shows the drag position, and [onSeek] gets the
 * fraction (0..1) when the drag or tap ends. A touch that a parent takes over (a vertical scroll or the player's
 * swipe-down started on the bar) never finishes the slider's drag; that drag is never shown once the finger is up
 * (see [seekBarValue]). [resetKey] (the current track) drops any drag or pending seek.
 */
@Composable
internal fun PlayerSeekBar(
    progress: Float,
    enabled: Boolean,
    label: String,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    resetKey: Any? = null,
) {
    // Not keyed: the gesture watcher below is started once and must keep writing to the same state objects.
    var dragValue by remember { mutableStateOf<Float?>(null) }
    var pendingSeek by remember { mutableStateOf<Float?>(null) }
    var fingerDown by remember { mutableStateOf(false) }
    LaunchedEffect(resetKey) {
        dragValue = null
        pendingSeek = null
    }
    LaunchedEffect(pendingSeek) {
        if (pendingSeek != null) {
            delay(PENDING_SEEK_MILLIS)
            pendingSeek = null
        }
    }
    MillenniumSlider(
        value = seekBarValue(progress, fingerDown, dragValue, pendingSeek),
        onValueChange = { dragValue = it },
        onValueChangeFinished = {
            dragValue?.let {
                onSeek(it)
                pendingSeek = it
            }
            dragValue = null
        },
        enabled = enabled,
        label = label,
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                // Final pass: sees the touch after the slider and its parents have handled it.
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                fingerDown = true
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                    } while (event.changes.any { it.pressed })
                } finally {
                    // Also when the gesture is cancelled (the bar left the screen mid-touch). The drag value stays:
                    // the slider may still finish it (and seek) after this; unfinished, it is simply never shown.
                    fingerDown = false
                }
            }
        }
    )
}
