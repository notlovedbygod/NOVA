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

package org.spotube.spotube.modules.update

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumProgress
import org.spotube.spotube.core.ui.theming.AppTheme
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_update_action_background
import spotube.composeapp.generated.resources.app_update_action_open_page
import spotube.composeapp.generated.resources.app_update_dialog_full_notes
import spotube.composeapp.generated.resources.app_update_dialog_no_notes
import spotube.composeapp.generated.resources.app_update_dialog_subtitle
import spotube.composeapp.generated.resources.app_update_dialog_version
import spotube.composeapp.generated.resources.app_update_dialog_whats_new
import spotube.composeapp.generated.resources.app_update_downloading
import spotube.composeapp.generated.resources.app_update_downloading_percent
import spotube.composeapp.generated.resources.app_update_installing
import spotube.composeapp.generated.resources.app_update_ready
import spotube.composeapp.generated.resources.app_update_ready_on_exit
import spotube.composeapp.generated.resources.app_update_action_later
import spotube.composeapp.generated.resources.app_update_action_install
import spotube.composeapp.generated.resources.app_update_action_restart
import spotube.composeapp.generated.resources.common_cancel
import spotube.composeapp.generated.resources.common_close
import spotube.composeapp.generated.resources.common_retry
import spotube.composeapp.generated.resources.spotube_logo
import spotube.composeapp.generated.resources.update_action_ignore
import spotube.composeapp.generated.resources.update_action_update

/**
 * Prompts the user that a newer NOVA release is available: logo, versions and a few highlights (the full notes are a
 * link away), then the in-app download/install progress ([installState]). [onUpdate] downloads and installs where the
 * platform can (Android, Windows), otherwise opens the release page; [onOpenPage] is the manual fallback;
 * [onShowNotes] opens the full notes; [onIgnore] persistently silences this release tag; [onBackground] hides the dialog
 * while the download goes on.
 */
@Composable
fun AppUpdateDialog(
    update: AvailableAppUpdate,
    installState: AppUpdateInstallState,
    onDismiss: () -> Unit,
    onBackground: () -> Unit,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    onUpdate: () -> Unit,
    onOpenPage: () -> Unit,
    onShowNotes: () -> Unit) {
    MillenniumAlertDialog(
        visible = true,
        // Closing during a download keeps it going; only the Cancel button stops it.
        // A downloaded update stays ready when the dialog is closed.
        onDismissRequest = when (installState) {
            is AppUpdateInstallState.Downloading -> onBackground
            is AppUpdateInstallState.Ready -> onLater
            else -> onDismiss
        },
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        title = { UpdateHeader(update) },
        content = {
            when (installState) {
                AppUpdateInstallState.Idle -> Highlights(update, onShowNotes)
                is AppUpdateInstallState.Downloading -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val fraction = installState.fraction
                    BodyText(
                        if (fraction == null) stringResource(Res.string.app_update_downloading)
                        else stringResource(Res.string.app_update_downloading_percent, "${(fraction * 100).toInt()}%"))
                    if (fraction != null) {
                        MillenniumProgress(progress = fraction, modifier = Modifier.fillMaxWidth())
                    }
                }
                is AppUpdateInstallState.Ready -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BodyText(stringResource(
                        if (update.installsOnExit) Res.string.app_update_ready_on_exit else Res.string.app_update_ready))
                    Highlights(update, onShowNotes)
                }
                AppUpdateInstallState.Installing -> BodyText(stringResource(Res.string.app_update_installing))
                is AppUpdateInstallState.Failed -> BodyText(installState.message)
            }
        }) {
        when (installState) {
            AppUpdateInstallState.Idle -> {
                MillenniumButton(onClick = onIgnore, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.update_action_ignore))
                }
                MillenniumButton(onClick = onUpdate) {
                    Text(stringResource(
                        if (update.installsInApp) Res.string.update_action_update else Res.string.app_update_action_open_page))
                }
            }
            is AppUpdateInstallState.Downloading -> {
                MillenniumButton(onClick = onDismiss, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.common_cancel))
                }
                MillenniumButton(onClick = onBackground) {
                    Text(stringResource(Res.string.app_update_action_background))
                }
            }
            is AppUpdateInstallState.Ready -> {
                MillenniumButton(onClick = onLater, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.app_update_action_later))
                }
                MillenniumButton(onClick = onUpdate) {
                    Text(stringResource(
                        if (update.installsOnExit) Res.string.app_update_action_restart else Res.string.app_update_action_install))
                }
            }
            AppUpdateInstallState.Installing -> {
                MillenniumButton(onClick = onDismiss, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.common_close))
                }
            }
            is AppUpdateInstallState.Failed -> {
                MillenniumButton(onClick = onOpenPage, style = MillenniumButtonStyle.Secondary) {
                    Text(stringResource(Res.string.app_update_action_open_page))
                }
                MillenniumButton(onClick = onUpdate) {
                    Text(stringResource(Res.string.common_retry))
                }
            }
        }
    }
}

@Composable
private fun UpdateHeader(update: AvailableAppUpdate) {
    Row(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(Res.drawable.spotube_logo),
            contentDescription = null, // decorative: the name is the text next to it
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(Res.string.app_update_dialog_version, update.version),
                style = AppTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = AppTheme.colors.onSurface)
            Text(
                stringResource(Res.string.app_update_dialog_subtitle, update.currentVersion),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun Highlights(update: AvailableAppUpdate, onShowNotes: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (update.highlights.isEmpty()) {
            BodyText(stringResource(Res.string.app_update_dialog_no_notes))
        } else {
            Text(
                stringResource(Res.string.app_update_dialog_whats_new),
                style = AppTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AppTheme.colors.primary)
            update.highlights.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BodyText("•")
                    BodyText(line)
                }
            }
        }
        Text(
            stringResource(Res.string.app_update_dialog_full_notes),
            style = AppTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = AppTheme.colors.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onShowNotes)
                .padding(vertical = 4.dp))
    }
}

@Composable
private fun BodyText(text: String) {
    Text(text, style = AppTheme.typography.bodyMedium, color = AppTheme.colors.onSurface)
}
