package org.spotube.spotube.modules.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginCapability
import org.spotube.spotube.modules.plugin.PluginEntry
import java.io.File
import kotlin.test.Test

/** Renders the Home account heading and the profile sheet (NOVA theme) as PNGs in build/profile for review. */
class ProfileGalleryTest {
    private fun plugin(name: String, signsIn: Boolean = true) = PluginEntry(
        name = name, version = "1.0.0", apiVersion = "2.0.0", description = "", author = "someone",
        capabilities = if (signsIn) listOf(PluginCapability.WEBVIEW) else emptyList(), abilities = listOf(PluginAbility.METADATA), contact = "", repository = "",
        bugs = "", license = "")

    private val services = listOf(plugin("Spotify"), plugin("YouTube Music"), plugin("SoundCloud", signsIn = false))

    @Test
    fun renderProfile() {
        val theme = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        val signedIn = ProfileUiState(
            account = ProfileAccount("notlovedbygod", null), activeServiceName = "Spotify",
            services = services.mapIndexed { i, p -> ProfileService(p, null, isActive = i == 0) },
            canSignIn = true, isSignedIn = true)
        val signedOut = signedIn.copy(account = null, isSignedIn = false)
        for (dark in listOf(true, false)) {
            val mode = if (dark) "dark" else "light"
            ThemeGallery.renderContent(theme, dark, File("build/profile/header-$mode.png"), width = 412, height = 160) {
                Column(Modifier.fillMaxSize().appBackground().padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    ProfileHeaderTitle(signedIn.account, onClick = {}, large = true)
                    ProfileHeaderTitle(null, onClick = {}, large = true)
                }
            }
            for ((name, state) in listOf("signed-in" to signedIn, "signed-out" to signedOut)) {
                ThemeGallery.renderContent(theme, dark, File("build/profile/sheet-$name-$mode.png"), width = 412, height = 520) {
                    Column(Modifier.fillMaxSize().appBackground()) {
                        ProfileSheetContent(state, {}, {}, {}, {})
                    }
                }
            }
        }
    }
}
