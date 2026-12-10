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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.welcome

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import org.spotube.spotube.core.branding.AppIdentity
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.millennium.theme.MillenniumTheme
import spotube.composeapp.generated.resources.*

/**
 * Reapplies the Millennium theme for the onboarding pages using the app's active configuration,
 * so onboarding matches the palette and appearance used by the rest of the app.
 */
@Composable
fun WelcomeTheme(content: @Composable () -> Unit) {
    val dark = AppTheme.colors.surface.luminance() < 0.5f
    MillenniumTheme(
        dark = dark,
        config = MillenniumTheme.config,
        content = content)
}

/** The app's own background brush, so onboarding shows the active theme's backdrop. */
@Composable
fun WelcomeBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().appBackground())
}

/** The NOVA logo and wordmark; [large] is the hero size used on the first onboarding page. */
@Composable
fun WelcomeWordmark(modifier: Modifier = Modifier, large: Boolean = false) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (large) 16.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(Res.drawable.spotube_logo),
            contentDescription = null,
            modifier = Modifier.size(if (large) 64.dp else 28.dp).clip(RoundedCornerShape(if (large) 18.dp else 8.dp)))
        Text(
            AppIdentity.NAME,
            style = (if (large) AppTheme.typography.displaySmall else AppTheme.typography.titleLarge)
                .copy(fontWeight = FontWeight.Black, letterSpacing = if (large) 6.sp else 3.sp),
            color = AppTheme.colors.onSurface)
    }
}
