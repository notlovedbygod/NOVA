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

package org.spotube.spotube.modules.update

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import okio.Path.Companion.toPath
import java.io.File
import kotlin.test.Test

/** Renders the app update dialog (NOVA theme, phone size) as PNGs in build/update-dialog for review. */
class AppUpdateDialogGalleryTest {
    private val update = AvailableAppUpdate(
        tag = "v1.0.3",
        version = "1.0.3",
        currentVersion = "1.0.2",
        highlights = listOf(
            "A shorter update window: logo, versions and the main changes",
            "Settings → About shows your version and a \"Check for updates\" button"),
        pageUrl = "https://example.invalid",
        installsInApp = true)

    @Test
    fun renderDialog() {
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        listOf(
            "idle" to AppUpdateInstallState.Idle,
            "downloading" to AppUpdateInstallState.Downloading(0.42f),
            "ready" to AppUpdateInstallState.Ready("nova.apk".toPath()),
        ).forEach { (name, state) ->
            for (dark in listOf(true, false)) {
                ThemeGallery.renderContent(
                    theme, dark, File("build/update-dialog/$name-${if (dark) "dark" else "light"}.png"),
                    width = 420, height = 860) {
                    Box(Modifier.fillMaxSize().appBackground()) {
                        AppUpdateDialog(update, state, {}, {}, {}, {}, {}, {}, {})
                    }
                }
            }
        }
    }
}
