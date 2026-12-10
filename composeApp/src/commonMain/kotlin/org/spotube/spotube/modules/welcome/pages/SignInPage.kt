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

package org.spotube.spotube.modules.welcome.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.CheckCircle
import org.jetbrains.compose.resources.stringResource
import org.spotube.spotube.core.ui.component.LoginRequiredDisplay
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.plugin.MetadataAuthUiState
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.welcome_signin_connected
import spotube.composeapp.generated.resources.welcome_signin_connected_hint
import spotube.composeapp.generated.resources.welcome_signin_preparing

/**
 * Second onboarding step: sign in to the metadata provider (the bundled Spotify plugin by default).
 * Reuses the app's sign-in prompt, so the login flow is the same one Home and every catalog screen use.
 */
@Composable
fun SignInPage(
    authState: MetadataAuthUiState,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 32.dp) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        when {
            // The bundled plugin is installed and selected in the background on first launch.
            authState.pluginName == null -> Text(
                stringResource(Res.string.welcome_signin_preparing),
                style = AppTheme.typography.bodyLarge,
                color = AppTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center)

            authState.loginRequired -> LoginRequiredDisplay(
                pluginName = authState.pluginName,
                onLogin = onLogin,
                isLoggingIn = authState.isLoggingIn,
                modifier = Modifier.widthIn(max = 440.dp))

            else -> {
                AppIcon(
                    imageVector = FeatherIcons.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = AppTheme.colors.primary)
                Text(
                    stringResource(Res.string.welcome_signin_connected, authState.pluginName),
                    style = AppTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center)
                Text(
                    stringResource(Res.string.welcome_signin_connected_hint),
                    modifier = Modifier.widthIn(max = 440.dp),
                    style = AppTheme.typography.bodyLarge,
                    color = AppTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center)
            }
        }
    }
}
