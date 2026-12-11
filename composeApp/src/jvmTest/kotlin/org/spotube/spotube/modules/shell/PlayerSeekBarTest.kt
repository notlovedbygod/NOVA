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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The seek bar inside a vertical scroll, as on the phone player. */
@OptIn(ExperimentalTestApi::class)
class PlayerSeekBarTest {
    private var progress by mutableFloatStateOf(0.1f)
    private var track by mutableIntStateOf(1)
    private val seeks = mutableListOf<Float>()

    private fun ComposeUiTest.showBar() = setContent {
        Column(Modifier.width(400.dp).height(600.dp).verticalScroll(rememberScrollState())) {
            Box(Modifier.height(300.dp))
            PlayerSeekBar(
                progress = progress, enabled = true, label = "seek", onSeek = { seeks += it }, resetKey = track,
                modifier = Modifier.fillMaxWidth().testTag("bar")
            )
            Box(Modifier.height(1000.dp))
        }
    }

    private fun ComposeUiTest.shownValue(): Float =
        onNodeWithTag("bar").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)!!.current

    @Test
    fun aScrollStartedOnTheBarDoesNotFreezeIt() = runComposeUiTest {
        showBar()
        // Finger lands on the right of the bar, then the page scrolls: the slider never finishes this drag.
        onNodeWithTag("bar").performTouchInput {
            down(Offset(width * 0.9f, centerY))
            moveBy(Offset(0f, -40f))
            moveBy(Offset(0f, -200f))
            up()
        }
        waitForIdle()
        progress = 0.3f
        waitForIdle()
        assertEquals(0.3f, shownValue(), 0.001f)
        assertTrue(seeks.isEmpty(), "a scroll must not seek, got $seeks")
    }

    @Test
    fun aHorizontalDragSeeksToWhereItEnds() = runComposeUiTest {
        showBar()
        onNodeWithTag("bar").performTouchInput {
            down(Offset(width * 0.2f, centerY))
            moveTo(Offset(width * 0.5f, centerY))
            moveTo(Offset(width * 0.7f, centerY))
            up()
        }
        waitForIdle()
        assertEquals(1, seeks.size, "seeks: $seeks")
        assertEquals(0.7f, seeks.single(), 0.08f)
    }

    @Test
    fun aTapSeeks() = runComposeUiTest {
        showBar()
        onNodeWithTag("bar").performTouchInput {
            down(Offset(width * 0.6f, centerY))
            up()
        }
        waitForIdle()
        assertEquals(1, seeks.size, "seeks: $seeks")
        assertEquals(0.6f, seeks.single(), 0.08f)
    }

    @Test
    fun followsPlaybackWhenUntouched() = runComposeUiTest {
        showBar()
        progress = 0.55f
        waitForIdle()
        assertEquals(0.55f, shownValue(), 0.001f)
    }

    @Test
    fun aScrollStartedOnTheBarDoesNotFreezeItOnTheNextTrack() = runComposeUiTest {
        showBar()
        // A new track re-keys the bar's drag state; the gesture watcher must follow it.
        track = 2
        waitForIdle()
        onNodeWithTag("bar").performTouchInput {
            down(Offset(width * 0.9f, centerY))
            moveBy(Offset(0f, -40f))
            moveBy(Offset(0f, -200f))
            up()
        }
        waitForIdle()
        progress = 0.3f
        waitForIdle()
        assertEquals(0.3f, shownValue(), 0.001f)
        assertTrue(seeks.isEmpty(), "a scroll must not seek, got $seeks")
    }

    @Test
    fun valueRules() {
        // Finger on the bar: its place.
        assertEquals(0.8f, seekBarValue(0.2f, fingerDown = true, dragValue = 0.8f, pendingSeek = null))
        // Finger up with a drag the slider never finished: the playback position.
        assertEquals(0.2f, seekBarValue(0.2f, fingerDown = false, dragValue = 0.8f, pendingSeek = null))
        // Just sought, playback not there yet: the sought place; once there: playback.
        assertEquals(0.8f, seekBarValue(0.2f, fingerDown = false, dragValue = null, pendingSeek = 0.8f))
        assertEquals(0.805f, seekBarValue(0.805f, fingerDown = false, dragValue = null, pendingSeek = 0.8f))
    }

    @Test
    fun aDragFinishedAfterTheFingerIsUpStillSeeksAndShowsTheTarget() = runComposeUiTest {
        showBar()
        onNodeWithTag("bar").performTouchInput {
            down(Offset(width * 0.2f, centerY))
            moveTo(Offset(width * 0.7f, centerY))
            up()
        }
        waitForIdle()
        assertEquals(1, seeks.size, "seeks: $seeks")
        // Playback hasn't moved yet: the thumb waits at the target instead of jumping back.
        assertEquals(seeks.single(), shownValue(), 0.001f)
        progress = seeks.single()
        waitForIdle()
        assertEquals(seeks.single(), shownValue(), 0.001f)
    }
}
