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

package org.spotube.spotube.modules.library.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import java.io.File
import kotlin.test.Test

/** Renders Library → History (NOVA theme, phone size) as PNGs in build/history for review. */
class RecentlyPlayedGalleryTest {
    @Test
    fun renderHistory() {
        val tz = TimeZone.UTC
        fun at(d: Int, h: Int, m: Int) = LocalDateTime(2026, 12, d, h, m).toInstant(tz).toEpochMilliseconds()
        fun play(title: String, artist: String, time: Long) = ListeningHistoryEntry(
            time, QueueEntry.LocalTrack(name = title, artists = listOf(artist), duration = 200_000, album = "Album", url = "/m/$title"))
        val history = listOf(
            play("Midnight City", "M83", at(8, 14, 2)),
            play("Starboy", "The Weeknd", at(8, 9, 41)),
            play("Blinding Lights", "The Weeknd", at(7, 22, 15)),
            play("Get Lucky", "Daft Punk", at(3, 18, 30)))
        val state = RecentlyPlayedUiState(
            loading = false, hasHistory = true, sections = buildSections(history, "", at(8, 15, 0), tz))
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        for (dark in listOf(true, false)) {
            ThemeGallery.renderContent(
                theme, dark, File("build/history/${if (dark) "dark" else "light"}.png"), width = 420, height = 860) {
                Box(Modifier.fillMaxSize().appBackground().padding(horizontal = 12.dp)) { RecentlyPlayedContent(state, {}, {}, {}, {}) }
            }
        }
        ThemeGallery.renderContent(theme, true, File("build/history/empty.png"), width = 420, height = 400) {
            Box(Modifier.fillMaxSize().appBackground()) { RecentlyPlayedContent(RecentlyPlayedUiState(loading = false), {}, {}, {}, {}) }
        }
    }
}
