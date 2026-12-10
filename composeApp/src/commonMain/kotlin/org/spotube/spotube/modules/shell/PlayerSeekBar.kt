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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import org.spotube.millennium.composables.MillenniumSlider

/**
 * The playback seek bar of every player. While the finger drags it shows the drag position, and [onSeek] gets the
 * fraction (0..1) when the drag or tap ends. A touch that a parent takes over (a vertical scroll or the player's
 * swipe-down started on the bar) never finishes the slider's drag: that drag is dropped once the finger is up, so the
 * bar goes back to [progress] instead of staying frozen at the touched point. [resetKey] (the current track) also
 * drops a pending drag.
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
    var dragValue by remember(resetKey) { mutableStateOf<Float?>(null) }
    val scope = rememberCoroutineScope()
    MillenniumSlider(
        value = dragValue ?: progress,
        onValueChange = { dragValue = it },
        onValueChangeFinished = {
            dragValue?.let(onSeek)
            dragValue = null
        },
        enabled = enabled,
        label = label,
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                // Final pass: sees the touch after the slider and its parents have handled it.
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                } while (event.changes.any { it.pressed })
                // A finished drag has already sought by now or will within the frame; give it two frames, then
                // drop whatever is left (a drag the slider never finished).
                scope.launch {
                    withFrameNanos { }
                    withFrameNanos { }
                    dragValue = null
                }
            }
        }
    )
}
