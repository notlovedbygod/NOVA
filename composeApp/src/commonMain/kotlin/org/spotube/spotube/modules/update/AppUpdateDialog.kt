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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import com.mikepenz.markdown.m3.Markdown
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumProgress
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_update_action_open_page
import spotube.composeapp.generated.resources.app_update_dialog_no_notes
import spotube.composeapp.generated.resources.app_update_dialog_title
import spotube.composeapp.generated.resources.app_update_downloading
import spotube.composeapp.generated.resources.app_update_downloading_percent
import spotube.composeapp.generated.resources.app_update_installing
import spotube.composeapp.generated.resources.common_cancel
import spotube.composeapp.generated.resources.common_close
import spotube.composeapp.generated.resources.common_retry
import spotube.composeapp.generated.resources.update_action_ignore
import spotube.composeapp.generated.resources.update_action_update

/**
 * Prompts the user that a newer NOVA release is available on GitHub and shows the in-app download/install progress
 * ([installState]). [onUpdate] downloads and installs where the platform can (Android, Windows), otherwise opens the
 * release page; [onOpenPage] is the manual fallback; [onIgnore] persistently silences this release tag.
 */
@Composable
fun AppUpdateDialog(
    update: AvailableAppUpdate,
    installState: AppUpdateInstallState,
    onDismiss: () -> Unit,
    onIgnore: () -> Unit,
    onUpdate: () -> Unit,
    onOpenPage: () -> Unit) {
    MillenniumAlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.app_update_dialog_title, update.tag)) },
        content = {
            when (installState) {
                AppUpdateInstallState.Idle -> ReleaseNotes(update)
                is AppUpdateInstallState.Downloading -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val fraction = installState.fraction
                    Text(
                        if (fraction == null) stringResource(Res.string.app_update_downloading)
                        else stringResource(Res.string.app_update_downloading_percent, "${(fraction * 100).toInt()}%"))
                    if (fraction != null) {
                        MillenniumProgress(progress = fraction, modifier = Modifier.fillMaxWidth())
                    }
                }
                AppUpdateInstallState.Installing -> Text(stringResource(Res.string.app_update_installing))
                is AppUpdateInstallState.Failed -> Text(installState.message)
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
private fun ReleaseNotes(update: AvailableAppUpdate) {
    if (update.releaseNotesMarkdown.isNotBlank()) {
        SelectionContainer {
            Markdown(content = update.releaseNotesMarkdown)
        }
    } else {
        Text(stringResource(Res.string.app_update_dialog_no_notes))
    }
}
