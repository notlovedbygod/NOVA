package org.spotube.spotube.modules.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import org.spotube.spotube.core.ui.theming.ThemeGallery
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import org.spotube.spotube.modules.plugin.MetadataAuthUiState
import org.spotube.spotube.modules.welcome.pages.BrandingPage
import org.spotube.spotube.modules.welcome.pages.SignInPage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Renders the onboarding pages under NOVA to `build/theme-gallery/welcome-*.png` for a visual check. */
class WelcomePagesGalleryTest {
    @Test
    fun rendersOnboardingPages() {
        val nova = BuiltInThemes.loadNova("build/tmp/theme-gallery-cache")
        val out = File("build/theme-gallery")
        val signIn = mapOf(
            "preparing" to MetadataAuthUiState(),
            "login" to MetadataAuthUiState(loginRequired = true, pluginName = "Spotify"),
            "connected" to MetadataAuthUiState(loginRequired = false, pluginName = "Spotify"),
        )
        for (dark in listOf(true, false)) {
            val mode = if (dark) "dark" else "light"
            ThemeGallery.renderContent(nova, dark, File(out, "welcome-branding-$mode.png"), width = 900, height = 600) {
                Box(Modifier.fillMaxSize().appBackground()) { BrandingPage() }
            }
            signIn.forEach { (name, state) ->
                ThemeGallery.renderContent(nova, dark, File(out, "welcome-signin-$name-$mode.png"), width = 900, height = 600) {
                    Box(Modifier.fillMaxSize().appBackground()) { SignInPage(authState = state, onLogin = {}) }
                }
            }
        }
        assertTrue(File(out, "welcome-signin-login-dark.png").length() > 0)
    }
}
