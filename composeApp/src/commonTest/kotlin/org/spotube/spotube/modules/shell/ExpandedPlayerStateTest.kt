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

import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsLine
import org.spotube.spotube.modules.lyrics.LyricsUiState
import org.spotube.spotube.modules.settings.PlayerBackground
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class ExpandedPlayerStateTest {
    private val purple = 0xFF7C4DFF.toInt()

    @Test
    fun plainBackgroundNeverTints() {
        assertNull(expandedPlayerUiState(PlayerBackground.Plain, "a", "a", purple).coverColor)
    }

    @Test
    fun coverBackgroundTintsWithTheCurrentCoversColor() {
        assertEquals(purple, expandedPlayerUiState(PlayerBackground.Cover, "a", "a", purple).coverColor)
    }

    @Test
    fun colorOfAnotherCoverIsIgnored() {
        assertNull(expandedPlayerUiState(PlayerBackground.Cover, "b", "a", purple).coverColor)
        assertNull(expandedPlayerUiState(PlayerBackground.Cover, null, null, purple).coverColor)
    }

    @Test
    fun syncedLyricsWinOverPlainText() {
        val state = LyricsUiState(syncedLyrics = listOf(LyricsLine(0, "x")), plainLyrics = "x")
        assertIs<ExpandedPlayerLyrics.Synced>(state.expandedPlayerLyrics())
    }

    @Test
    fun plainLyricsAreTrimmed() {
        assertEquals(ExpandedPlayerLyrics.Plain("a\nb"), LyricsUiState(plainLyrics = "\n a\nb \n".trim().let { " $it " }).expandedPlayerLyrics())
    }

    @Test
    fun nothingWhileLoadingOrWithoutLyrics() {
        assertNull(LyricsUiState(isLoading = true, plainLyrics = "x").expandedPlayerLyrics())
        assertNull(LyricsUiState(syncedLyrics = emptyList(), plainLyrics = "  ").expandedPlayerLyrics())
    }
}
