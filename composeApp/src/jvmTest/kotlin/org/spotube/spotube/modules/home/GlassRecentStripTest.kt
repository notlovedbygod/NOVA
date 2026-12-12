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

package org.spotube.spotube.modules.home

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
import org.spotube.spotube.modules.library.history.ListeningHistoryEntry
import org.spotube.spotube.modules.library.history.recentStrip
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Glass layout's "Recent" strip on Home: which plays it shows, and PNGs in build/glass-home for review. */
class GlassRecentStripTest {
    private val tz = TimeZone.UTC
    private fun at(d: Int, h: Int) = LocalDateTime(2026, 12, d, h, 0).toInstant(tz).toEpochMilliseconds()
    private fun play(title: String, artist: String, time: Long) = ListeningHistoryEntry(
        time, QueueEntry.LocalTrack(name = title, artists = listOf(artist), duration = 200_000, album = "Album", url = "/m/$title"))

    private val history = listOf(
        play("Midnight City", "M83", at(8, 14)),
        play("Starboy", "The Weeknd", at(8, 12)),
        play("Midnight City", "M83", at(8, 10)),
        play("Blinding Lights", "The Weeknd", at(7, 22)),
        play("Get Lucky", "Daft Punk", at(3, 18)))

    @Test
    fun newestFirstOncePerTrackAndCapped() {
        val rows = recentStrip(history, at(8, 15), tz)
        assertEquals(listOf("Midnight City", "Starboy", "Blinding Lights", "Get Lucky"), rows.map { it.title })
        assertEquals(2, recentStrip(history, at(8, 15), tz, limit = 2).size)
        assertEquals(emptyList(), recentStrip(emptyList(), at(8, 15), tz))
    }

    @Test
    fun renderStrip() {
        val rows = recentStrip(history, at(8, 15), tz)
        val theme = BuiltInThemes.loadGlass("build/tmp/theme-gallery-cache")
        for (dark in listOf(true, false)) {
            ThemeGallery.renderContent(
                theme, dark, File("build/glass-home/strip-${if (dark) "dark" else "light"}.png"), width = 420, height = 160) {
                Box(Modifier.fillMaxSize().appBackground().padding(vertical = 12.dp)) { GlassRecentStrip(rows, onPlay = {}) }
            }
        }
    }
}
