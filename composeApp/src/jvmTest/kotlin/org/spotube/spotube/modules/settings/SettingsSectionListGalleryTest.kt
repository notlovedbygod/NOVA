/*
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

package org.spotube.spotube.modules.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import org.spotube.spotube.modules.profile.ProfileAccount
import org.spotube.spotube.modules.profile.ProfileHero
import org.spotube.spotube.modules.profile.ProfileUiState
import java.io.File
import kotlin.test.Test

/** Renders the phone's settings section list (NOVA theme) as PNGs in build/settings-list for review. */
class SettingsSectionListGalleryTest {
    @Test
    fun renderList() {
        val themes = listOf(
            "list" to BuiltInThemes.loadNova("build/tmp/theme-gallery-cache"),
            "glass" to BuiltInThemes.loadGlass("build/tmp/theme-gallery-cache"))
        for ((prefix, theme) in themes) for (dark in listOf(true, false)) {
            ThemeGallery.renderContent(
                theme, dark, File("build/settings-list/$prefix-${if (dark) "dark" else "light"}.png"),
                width = 420, height = 860) {
                Box(Modifier.fillMaxSize().appBackground()) {
                    if (prefix == "glass") GlassSettingsSectionList(CompactTabs, PaddingValues(16.dp), onOpen = {}, header = {
                        ProfileHero(ProfileUiState(account = ProfileAccount("notlovedbygod", null), activeServiceName = "Spotify"), onClick = {})
                    })
                    else SettingsSectionList(CompactTabs, PaddingValues(16.dp), onOpen = {})
                }
            }
        }
    }

    /** Desktop settings dialog sidebar in the Glass layout (grouped rows, coloured tiles, open section highlighted). */
    @Test
    fun renderDesktopGlassSidebar() {
        val glass = BuiltInThemes.loadGlass("build/tmp/theme-gallery-cache")
        for (dark in listOf(true, false)) {
            ThemeGallery.renderContent(
                glass, dark, File("build/settings-list/glass-desktop-sidebar-${if (dark) "dark" else "light"}.png"),
                width = 300, height = 860) {
                Box(Modifier.fillMaxSize().appBackground()) {
                    GlassSettingsSidebar(
                        tabs = SettingsTab.entries,
                        selectedTab = SettingsTab.Desktop,
                        onSelect = {},
                        title = "Settings",
                        modifier = Modifier.width(236.dp).fillMaxHeight())
                }
            }
        }
    }
}
