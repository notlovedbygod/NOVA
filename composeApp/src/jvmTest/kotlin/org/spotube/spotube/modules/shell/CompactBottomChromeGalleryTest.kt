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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.spotube.spotube.core.navigation.Navigator
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.navigation.TOP_LEVEL_ROUTES
import org.spotube.spotube.core.navigation.rememberNavigationState
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import java.io.File
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** Renders the phone mini player + navigation bar (NOVA theme) as PNGs in build/bottom-bar for review. */
class CompactBottomChromeGalleryTest {
    @Test
    fun renderCompactBottomChrome() {
        val playing = PlayerUiState(position = 48.seconds, metadataDuration = 126.seconds)
        val themes = listOf(
            "real" to BuiltInThemes.loadNova("build/tmp/theme-gallery-cache"),
            "cupertino" to BuiltInThemes.loadCupertino("build/tmp/theme-gallery-cache"))
        for ((prefix, theme) in themes) for (dark in listOf(true, false)) {
            ThemeGallery.renderContent(
                theme, dark, File("build/bottom-bar/$prefix-${if (dark) "dark" else "light"}.png"),
                width = 420, height = 860) {
                val navigation = rememberNavigationState(Routes.Home, TOP_LEVEL_ROUTES)
                val navigator = remember(navigation) { Navigator(navigation) }
                Box(Modifier.fillMaxSize().appBackground()) {
                    CompactPlayerOverlay(
                        navigator = navigator,
                        navigationState = navigation,
                        viewModel = remember { AppShellViewModel() },
                        onQueue = {}, onAlternativeSource = {}, onExpandLyrics = {},
                        floatingPlayer = { modifier ->
                            FloatingPlayerContent(playing, modifier = modifier, onPlayPause = {}, heartButton = {})
                        },
                        bottomBar = { modifier ->
                            AppBottombar(navigator, navigation, modifier = modifier, libraryBadge = {})
                        }
                    ) {}
                }
            }
        }
    }
}
