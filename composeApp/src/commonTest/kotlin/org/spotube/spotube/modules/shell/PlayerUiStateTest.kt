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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class PlayerUiStateTest {
    private fun state(position: Int, actual: Int, metadata: Int) = PlayerUiState(
        position = position.seconds, actualDuration = actual.seconds, metadataDuration = metadata.seconds)

    @Test
    fun barUsesThePlayersDurationWhenKnown() {
        assertEquals(0.25f, state(position = 30, actual = 120, metadata = 200).progress)
    }

    @Test
    fun barFallsBackToMetadataWhileThePlayerDurationIsUnknown() {
        // Right after a track starts on its own the player may not know the length yet; the labels already show the
        // metadata length, so the bar must use it too (not stay at 0 / the previous track's value).
        val s = state(position = 6, actual = 0, metadata = 126)
        assertEquals(126.seconds, s.seekDuration)
        assertEquals(6f / 126f, s.progress)
    }

    @Test
    fun barStaysEmptyWhenNothingKnowsTheLength() {
        assertEquals(0f, state(position = 6, actual = 0, metadata = 0).progress)
    }

    @Test
    fun barNeverLeavesItsRange() {
        assertEquals(1f, state(position = 300, actual = 120, metadata = 120).progress)
    }
}
