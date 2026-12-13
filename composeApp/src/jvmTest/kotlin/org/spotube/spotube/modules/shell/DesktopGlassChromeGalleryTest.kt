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

import androidx.compose.foundation.shape.CircleShape
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.resources.iconsax.IconsaxShuffle
import org.spotube.spotube.resources.iconsax.IconsaxPrevious
import org.spotube.spotube.resources.iconsax.IconsaxPause
import org.spotube.spotube.resources.iconsax.IconsaxNext
import org.spotube.spotube.resources.iconsax.IconsaxRepeateMusic
import org.spotube.spotube.resources.iconsax.IconsaxMusicFilter
import org.spotube.spotube.resources.iconsax.IconsaxDirectboxReceive
import org.spotube.spotube.resources.iconsax.IconsaxMusic
import org.spotube.spotube.resources.iconsax.Iconsax3DotsMore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import org.spotube.millennium.composables.MillenniumSidebar
import org.spotube.millennium.composables.MillenniumSidebarContent
import org.spotube.millennium.composables.MillenniumSidebarItem
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxHome
import org.spotube.spotube.resources.iconsax.IconsaxSearch
import org.spotube.spotube.resources.iconsax.IconsaxMusicLibrary
import org.spotube.spotube.resources.iconsax.IconsaxSetting2
import java.io.File
import kotlin.test.Test

/**
 * Renders the desktop Glass chrome (floating sidebar panel + floating player capsule over the content) to
 * build/desktop-glass for review. The sidebar and player bodies are stand-ins: the real ones need Koin; the
 * chrome (margins, capsules, blur, Glass sidebar item style) is the real code.
 */
class DesktopGlassChromeGalleryTest {
    @Test
    fun renderDesktopGlassChrome() {
        val glass = BuiltInThemes.loadGlass("build/tmp/theme-gallery-cache")
        for ((name, params) in listOf("glass" to emptyMap(), "glass-solid" to mapOf("blur" to "solid")))
            for (dark in listOf(true, false)) ThemeGallery.renderContent(
                glass, dark, File("build/desktop-glass/$name-${if (dark) "dark" else "light"}.png"),
                parameters = params, width = 1360, height = 820
            ) {
                GlassDesktopChrome(
                    sidebar = { modifier ->
                        MillenniumSidebar(modifier = modifier) {
                            MillenniumSidebarContent {
                                MillenniumSidebarItem(label = "Home", onClick = {}, selected = true, icon = Iconsax.IconsaxHome)
                                MillenniumSidebarItem(label = "Search", onClick = {}, icon = Iconsax.IconsaxSearch)
                                MillenniumSidebarItem(label = "Library", onClick = {}, icon = Iconsax.IconsaxMusicLibrary)
                                MillenniumSidebarItem(label = "Settings", onClick = {}, icon = Iconsax.IconsaxSetting2)
                            }
                        }
                    },
                    player = { modifier ->
                        Box(
                            modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp).fillMaxWidth().height(84.dp)
                                .then(capsuleSurface(RoundedCornerShape(24.dp)))
                        ) {
                            // Stand-in layout (the real player needs Koin) built from the real Glass parts: round cover,
                            // contrast play disc and the actions capsule.
                            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(56.dp).clip(CircleShape).background(Color(0xFFFF2D55)))
                                Text("Track title — Artist", modifier = Modifier.padding(start = 12.dp).weight(1f),
                                    color = MillenniumTheme.colors.text)
                                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)) {
                                    AppIcon(Iconsax.IconsaxShuffle, contentDescription = null)
                                    AppIcon(Iconsax.IconsaxPrevious, contentDescription = null)
                                    GlassContrastPlayButton(Iconsax.IconsaxPause, "Pause", {}, 40.dp, 20.dp)
                                    AppIcon(Iconsax.IconsaxNext, contentDescription = null)
                                    AppIcon(Iconsax.IconsaxRepeateMusic, contentDescription = null)
                                }
                                Row(Modifier.glassActionCapsule().padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                    AppIcon(Iconsax.IconsaxMusicFilter, contentDescription = null)
                                    AppIcon(Iconsax.IconsaxDirectboxReceive, contentDescription = null)
                                    AppIcon(Iconsax.IconsaxMusic, contentDescription = null)
                                    AppIcon(Iconsax.Iconsax3DotsMore, contentDescription = null)
                                }
                            }
                        }
                    }
                ) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Good evening", color = MillenniumTheme.colors.text)
                        listOf(0xFFFF2D55, 0xFF5856D6, 0xFFFF9500, 0xFF34C759, 0xFF007AFF).forEach { c ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                repeat(5) {
                                    Box(Modifier.width(170.dp).height(150.dp).clip(RoundedCornerShape(16.dp)).background(
                                        Brush.linearGradient(listOf(Color(c), Color(c).copy(alpha = 0.3f)))))
                                }
                            }
                        }
                    }
                }
            }
    }
}
