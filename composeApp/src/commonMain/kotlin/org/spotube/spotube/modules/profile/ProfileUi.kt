/*
 * Copyright (C) 2026 NOVA contributors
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

package org.spotube.spotube.modules.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.theme.millenniumActionPointer
import org.spotube.spotube.core.ui.component.AdaptiveDialogBottomSheet
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appBevelBrush
import org.spotube.spotube.core.ui.theming.appPanelBrush
import org.spotube.spotube.modules.plugin.PluginEntry
import org.spotube.spotube.modules.plugin.components.PluginLogo
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxAdd
import org.spotube.spotube.resources.iconsax.IconsaxCheckCircle
import org.spotube.spotube.resources.iconsax.User
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.plugin_action_login
import spotube.composeapp.generated.resources.plugin_action_logout
import spotube.composeapp.generated.resources.profile_add_service
import spotube.composeapp.generated.resources.profile_app_name
import spotube.composeapp.generated.resources.profile_no_service
import spotube.composeapp.generated.resources.profile_open
import spotube.composeapp.generated.resources.profile_services_caption
import spotube.composeapp.generated.resources.profile_services_title
import spotube.composeapp.generated.resources.profile_signed_out
import spotube.composeapp.generated.resources.profile_title
import spotube.composeapp.generated.resources.profile_use_service

/** Home's heading: the active service's logo and the account name (or "NOVA" when signed out); opens the profile sheet. */
@Composable
fun ProfileHeaderTitle(account: ProfileAccount?, service: ProfileService?, onClick: () -> Unit, large: Boolean) {
    val label = stringResource(Res.string.profile_open)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .millenniumActionPointer()
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val size = if (large) 36.dp else 30.dp
        if (service != null) ServiceLogo(service, size, CircleShape) else ProfileAvatar(account, size)
        Text(
            account?.name ?: stringResource(Res.string.profile_app_name),
            style = (if (large) AppTheme.typography.headlineSmall else AppTheme.typography.titleLarge)
                .copy(fontWeight = FontWeight.Bold),
            color = AppTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

/** Glass layout: the profile centred at the top of Settings (large picture, name, service); opens the profile sheet. */
@Composable
fun ProfileHero(state: ProfileUiState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(Res.string.profile_open)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .millenniumActionPointer()
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val service = state.activeService
        if (service != null) ServiceLogo(service, 92.dp, CircleShape) else ProfileAvatar(state.account, 92.dp)
        Text(
            state.account?.name ?: stringResource(Res.string.profile_app_name),
            style = AppTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = AppTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp))
        state.activeServiceName?.let { name ->
            Text(name, style = AppTheme.typography.bodyMedium, color = AppTheme.colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Shows the profile sheet while [state] says it is open, wired to [viewModel]. */
@Composable
fun ProfileSheetHost(state: ProfileUiState, viewModel: ProfileViewModel, onAddService: () -> Unit) {
    if (!state.isSheetOpen) return
    ProfileSheet(
        state = state,
        onDismiss = viewModel::closeSheet,
        onSignIn = viewModel::signIn,
        onSignOut = viewModel::signOut,
        onSelectService = viewModel::selectService,
        onAddService = {
            viewModel.closeSheet()
            onAddService()
        })
}

/** The account's picture, or a person icon on a bevelled circle when there is none. */
@Composable
fun ProfileAvatar(account: ProfileAccount?, size: Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(appBevelBrush()),
        contentAlignment = Alignment.Center) {
        AppIcon(
            imageVector = Iconsax.User,
            contentDescription = null,
            modifier = Modifier.size(size * 0.55f),
            tint = AppTheme.colors.onSurfaceVariant)
        account?.avatarUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        }
    }
}

/** A service's logo (built-in, from its package, or its first letter) on a bevelled tile. */
@Composable
fun ServiceLogo(service: ProfileService, size: Dp, shape: Shape) {
    Box(
        Modifier.size(size).clip(shape).background(appBevelBrush()),
        contentAlignment = Alignment.Center) {
        PluginLogo(
            plugin = service.plugin,
            logoPath = service.logoPath,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            fallback = {
                Text(
                    service.plugin.name.take(1).uppercase(),
                    style = AppTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.colors.onSurfaceVariant)
            })
    }
}

@Composable
fun ProfileSheet(
    state: ProfileUiState,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSelectService: (PluginEntry) -> Unit,
    onAddService: () -> Unit,
) {
    val title = stringResource(Res.string.profile_title)
    AdaptiveDialogBottomSheet(
        onDismiss = onDismiss,
        dialogTitle = title,
        title = { Text(title, style = AppTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }) {
        ProfileSheetContent(state, onSignIn, onSignOut, onSelectService, onAddService)
    }
}

@Composable
internal fun ProfileSheetContent(
    state: ProfileUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSelectService: (PluginEntry) -> Unit,
    onAddService: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AccountCard(state, onSignIn, onSignOut)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(Res.string.profile_services_title),
                style = AppTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.onSurface)
            Text(
                stringResource(Res.string.profile_services_caption),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.onSurfaceVariant)
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(appPanelBrush())) {
            state.services.forEach { service ->
                ServiceRow(service, onClick = { onSelectService(service.plugin) })
            }
            AddServiceRow(onAddService)
        }
    }
}

@Composable
private fun AccountCard(state: ProfileUiState, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(appPanelBrush())
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        ProfileAvatar(state.account, size = 56.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                state.account?.name ?: stringResource(Res.string.profile_signed_out),
                style = AppTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(
                state.activeServiceName ?: stringResource(Res.string.profile_no_service),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        if (state.canSignIn) {
            MillenniumButton(
                onClick = if (state.isSignedIn) onSignOut else onSignIn,
                loading = state.isAuthBusy,
                style = if (state.isSignedIn) MillenniumButtonStyle.Secondary else MillenniumButtonStyle.Primary) {
                Text(
                    stringResource(if (state.isSignedIn) Res.string.plugin_action_logout else Res.string.plugin_action_login),
                    style = AppTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ServiceRow(service: ProfileService, onClick: () -> Unit) {
    SheetRow(onClick) {
        ServiceLogo(service, 36.dp, RoundedCornerShape(10.dp))
        Text(
            service.plugin.name,
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.bodyLarge,
            color = AppTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        if (service.isActive) {
            AppIcon(
                imageVector = Iconsax.IconsaxCheckCircle,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = AppTheme.colors.primary)
        } else {
            MillenniumButton(onClick = onClick, style = MillenniumButtonStyle.Secondary) {
                Text(
                    stringResource(if (service.signsIn) Res.string.plugin_action_login else Res.string.profile_use_service),
                    style = AppTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AddServiceRow(onClick: () -> Unit) {
    SheetRow(onClick) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(appBevelBrush()),
            contentAlignment = Alignment.Center) {
            AppIcon(
                imageVector = Iconsax.IconsaxAdd,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = AppTheme.colors.onSurfaceVariant)
        }
        Text(
            stringResource(Res.string.profile_add_service),
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.bodyLarge,
            color = AppTheme.colors.onSurface)
    }
}

@Composable
private fun SheetRow(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .millenniumActionPointer()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content)
}
