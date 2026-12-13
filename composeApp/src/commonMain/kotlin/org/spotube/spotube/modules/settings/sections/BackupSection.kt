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

package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.spotube.modules.settings.BACKUP_FILE_EXTENSION
import org.spotube.spotube.modules.settings.BACKUP_FILE_NAME
import org.spotube.spotube.modules.settings.BackupStatus
import org.spotube.spotube.modules.settings.BackupViewModel
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxDocumentDownload
import org.spotube.spotube.resources.iconsax.IconsaxImportArrow2
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.backup_export_subtitle
import spotube.composeapp.generated.resources.backup_export_title
import spotube.composeapp.generated.resources.backup_restore_confirm_action
import spotube.composeapp.generated.resources.backup_restore_confirm_message
import spotube.composeapp.generated.resources.backup_restore_confirm_title
import spotube.composeapp.generated.resources.backup_restore_subtitle
import spotube.composeapp.generated.resources.backup_restore_title
import spotube.composeapp.generated.resources.backup_status_export_failed
import spotube.composeapp.generated.resources.backup_status_exported
import spotube.composeapp.generated.resources.backup_status_newer
import spotube.composeapp.generated.resources.backup_status_not_backup
import spotube.composeapp.generated.resources.backup_status_restored
import spotube.composeapp.generated.resources.backup_status_too_large
import spotube.composeapp.generated.resources.backup_status_working
import spotube.composeapp.generated.resources.common_cancel
import spotube.composeapp.generated.resources.settings_section_backup

/** Backup: save settings, on-device playlists and history to a file, and restore them from one. */
internal fun LazyListScope.backupSection(includeHeader: Boolean = true) {
    if (includeHeader) settingsSectionHeader(Res.string.settings_section_backup)
    settingsSectionCard(items = listOf({ ExportItem() }, { RestoreItem() }))
}

@Composable
private fun ExportItem(viewModel: BackupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saver = rememberFileSaverLauncher(dialogSettings = FileKitDialogSettings.createDefault()) { file -> viewModel.export(file) }
    val title = stringResource(Res.string.backup_export_title)
    SettingCardItem(
        title = title,
        subtitle = statusText(state.status, export = true) ?: stringResource(Res.string.backup_export_subtitle),
        icon = { SettingsItemIcon(imageVector = Iconsax.IconsaxDocumentDownload, contentDescription = title) },
        onClick = { saver.launch(suggestedName = BACKUP_FILE_NAME, extension = BACKUP_FILE_EXTENSION) })
}

@Composable
private fun RestoreItem(viewModel: BackupViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val picker = rememberFilePickerLauncher(type = FileKitType.File(extensions = listOf(BACKUP_FILE_EXTENSION))) { file ->
        viewModel.onPicked(file)
    }
    val title = stringResource(Res.string.backup_restore_title)
    SettingCardItem(
        title = title,
        subtitle = statusText(state.status, export = false) ?: stringResource(Res.string.backup_restore_subtitle),
        icon = { SettingsItemIcon(imageVector = Iconsax.IconsaxImportArrow2, contentDescription = title) },
        onClick = { picker.launch() })
    val pending = state.pending ?: return
    MillenniumAlertDialog(
        visible = true,
        onDismissRequest = viewModel::dismissRestore,
        title = { Text(stringResource(Res.string.backup_restore_confirm_title)) },
        description = {
            Text(stringResource(Res.string.backup_restore_confirm_message, pending.dateLabel, pending.playlists, pending.plays))
        }) {
        MillenniumButton(onClick = viewModel::dismissRestore, style = MillenniumButtonStyle.Secondary) {
            Text(stringResource(Res.string.common_cancel))
        }
        MillenniumButton(onClick = viewModel::confirmRestore) {
            Text(stringResource(Res.string.backup_restore_confirm_action))
        }
    }
}

/** The status line of the item it belongs to (export or restore), or null to show the item's own description. */
@Composable
private fun statusText(status: BackupStatus, export: Boolean): String? {
    val res = when (status) {
        BackupStatus.Idle -> null
        BackupStatus.Working -> Res.string.backup_status_working
        BackupStatus.Exported -> Res.string.backup_status_exported.takeIf { export }
        BackupStatus.ExportFailed -> Res.string.backup_status_export_failed.takeIf { export }
        BackupStatus.Restored -> Res.string.backup_status_restored.takeIf { !export }
        BackupStatus.NotABackup -> Res.string.backup_status_not_backup.takeIf { !export }
        BackupStatus.NewerFormat -> Res.string.backup_status_newer.takeIf { !export }
        BackupStatus.TooLarge -> Res.string.backup_status_too_large.takeIf { !export }
    }
    return res?.let { stringResource(it) }
}
