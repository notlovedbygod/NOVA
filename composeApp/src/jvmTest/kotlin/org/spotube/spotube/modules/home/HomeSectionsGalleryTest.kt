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
import androidx.compose.ui.Modifier
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import java.io.File
import kotlin.test.Test

/** Renders Settings → Home screen (NOVA theme, phone and desktop width) as PNGs in build/home-sections for review. */
class HomeSectionsGalleryTest {
    @Test
    fun renderHomeSections() {
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        val state = HomeSectionsUiState(
            source = HomeSectionsSource.Loaded,
            shown = listOf("New releases for you", "Jump back in", "Recently played", "Discover Weekly")
                .map { HomeSectionEntry("key:$it", it) },
            hidden = listOf(HomeSectionEntry("key:podcasts", "Podcasts for you")),
            showCarousel = true,
            showGenres = false,
            customized = true)
        for ((name, width) in listOf("phone" to 420, "desktop" to 1000)) {
            for (dark in listOf(true, false)) {
                ThemeGallery.renderContent(
                    theme, dark, File("build/home-sections/$name-${if (dark) "dark" else "light"}.png"),
                    width = width, height = 760) {
                    Box(Modifier.fillMaxSize().appBackground()) {
                        HomeSectionsContent(
                            state = state, onMove = { _, _ -> }, onDragStop = {}, onHide = {}, onShow = {},
                            onShowCarousel = {}, onShowGenres = {}, onShowDevicesButton = {}, onShowJamButton = {}, onRetry = {})
                    }
                }
            }
        }
    }
}
