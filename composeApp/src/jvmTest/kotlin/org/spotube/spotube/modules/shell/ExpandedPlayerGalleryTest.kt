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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsLine
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import org.spotube.spotube.modules.lyrics.LyricsUiState
import java.io.File
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** Renders the phone "Now playing" screen (NOVA theme) as PNGs in build/expanded-player for review. */
class ExpandedPlayerGalleryTest {
    private val player = PlayerUiState(
        title = "Track title",
        artistList = listOf(PlayerArtist("a", "Artist")),
        position = 48.seconds,
        metadataDuration = 126.seconds,
        playerState = PlayerState.PLAYING,
        isShuffling = true,
    )
    private val lyrics = LyricsUiState(
        syncedLyrics = (0 until 12).map { LyricsLine(it * 4000L, "Line number ${it + 1} of the song") },
        currentIndex = 3,
    ).expandedPlayerLyrics()

    @Test
    fun renderExpandedPlayer() {
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        for (cover in listOf(false, true)) for (dark in listOf(true, false)) for (scrolled in listOf(false, true)) {
            val name = "${if (cover) "cover" else "plain"}-${if (dark) "dark" else "light"}-${if (scrolled) "lyrics" else "page"}"
            render(theme, dark, File("build/expanded-player/$name.png"), 412, 915, if (cover) 0xFF7C4DFF.toInt() else null, scrolled)
        }
        render(theme, true, File("build/expanded-player/short-dark-page.png"), 360, 640, null, false)
        val cupertino = BuiltInThemes.loadCupertino("build/tmp/theme-gallery-cache")
        for (dark in listOf(true, false)) for (scrolled in listOf(false, true)) {
            val name = "cupertino-${if (dark) "dark" else "light"}-${if (scrolled) "lyrics" else "page"}"
            render(cupertino, dark, File("build/expanded-player/$name.png"), 412, 915, null, scrolled)
        }
    }

    private fun render(
        theme: org.spotube.spotube.core.ui.theming.engine.LoadedTheme,
        dark: Boolean, out: File, width: Int, height: Int, coverColor: Int?, scrolled: Boolean,
    ) = ThemeGallery.renderContent(theme, dark, out, width = width, height = height) {
        Box(Modifier.fillMaxSize().appBackground()) {
            ExpandedPlayerContent(
                playerUiState = player, coverColor = coverColor, lyrics = lyrics, controlsEnabled = true,
                onCollapse = {}, onQueue = {}, onMoreOptions = {}, onPlayPause = {}, onSkipPrevious = {},
                onSkipNext = {}, onShuffleToggle = {}, onLoopToggle = {}, onSeek = {}, onArtistClick = {},
                onCoverLoaded = { _, _ -> }, onExpandLyrics = {}, onLyricLineClick = {},
                heartButton = {}, initialScroll = if (scrolled) 100_000 else 0,
            )
        }
    }
}
