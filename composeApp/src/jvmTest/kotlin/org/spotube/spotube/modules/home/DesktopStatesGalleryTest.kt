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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.test.assertTrue
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import java.io.File
import kotlin.test.Test
import com.composeunstyled.Text
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxMusic
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.spotube.core.ui.component.cards.MediaEmptyState

class DesktopStatesGalleryTest {
    @Test
    fun renderDesktopStates() {
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        val dir = File("build/desktop-states")
        val title = "В медиатеке пока нет музыки"
        val description = "Выберите папку с музыкой на компьютере. После сканирования здесь появятся ваши треки, альбомы и исполнители."
        val action = "Выбрать папку"
        val longTitle = "Рекомендации на основе недавно прослушанных альбомов и любимых исполнителей за последние несколько месяцев"
        for (dark in listOf(true, false)) {
            val mode = if (dark) "dark" else "light"
            for (height in listOf(220, 540)) {
                var buttonTop = -1f
                var buttonHeight = 0
                ThemeGallery.renderContent(theme, dark, File(dir, "empty-$height-$mode.png"), width = 900, height = height) {
                    Box(Modifier.fillMaxSize().appBackground()) {
                        MediaEmptyState(Iconsax.IconsaxMusic, title, description = description) {
                            MillenniumButton(
                                onClick = {},
                                modifier = Modifier.onGloballyPositioned {
                                    buttonTop = it.positionInRoot().y
                                    buttonHeight = it.size.height
                                }
                            ) { Text(action) }
                        }
                    }
                }
                assertTrue(buttonHeight >= 40 && buttonTop >= 0 && buttonTop + buttonHeight <= height,
                    "Clipped folder action at height $height ($mode): y=$buttonTop, height=$buttonHeight")
            }
            for (source in listOf(HomeSectionsSource.Loading, HomeSectionsSource.Unavailable, HomeSectionsSource.Loaded)) {
                val state = HomeSectionsUiState(source = source, shown = listOf(HomeSectionEntry("long", longTitle)))
                ThemeGallery.renderContent(theme, dark, File(dir, "sections-$source-$mode.png"), width = 900, height = 640) {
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
