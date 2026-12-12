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
import kotlin.test.assertNull

class VlcVolumeTest {
    @Test
    fun `report while playing becomes the app volume`() {
        assertEquals(0.4f, VlcVolume.fromReport(0.4f, current = 1f, PlayerState.PLAYING))
        assertEquals(0f, VlcVolume.fromReport(0f, current = 0.7f, PlayerState.PAUSED))
    }

    @Test
    fun `report above 100 percent is clamped, not divided`() {
        assertEquals(1f, VlcVolume.fromReport(1.0000001f, current = 0.5f, PlayerState.PLAYING))
        assertEquals(1f, VlcVolume.fromReport(1.5f, current = 0.5f, PlayerState.PLAYING))
    }

    @Test
    fun `invalid reports are ignored`() {
        assertNull(VlcVolume.fromReport(-1f, current = 0.8f, PlayerState.PLAYING))
        assertNull(VlcVolume.fromReport(Float.NaN, current = 0.8f, PlayerState.PLAYING))
    }

    @Test
    fun `reports between tracks are ignored`() {
        for (state in listOf(PlayerState.IDLE, PlayerState.BUFFERING, PlayerState.READY, PlayerState.COMPLETED)) {
            assertNull(VlcVolume.fromReport(0f, current = 0.8f, state), "state $state")
        }
    }

    @Test
    fun `echo of the app's own volume is not a change`() {
        assertNull(VlcVolume.fromReport(0.8f, current = 0.8f, PlayerState.PLAYING))
        assertNull(VlcVolume.fromReport(0.803f, current = 0.8f, PlayerState.PLAYING))
    }

    @Test
    fun `app volume maps to vlc percent`() {
        assertEquals(0, VlcVolume.toVlc(0f))
        assertEquals(29, VlcVolume.toVlc(0.29f))
        assertEquals(100, VlcVolume.toVlc(1f))
        assertEquals(100, VlcVolume.toVlc(1.7f))
        assertEquals(0, VlcVolume.toVlc(-0.2f))
    }
}
