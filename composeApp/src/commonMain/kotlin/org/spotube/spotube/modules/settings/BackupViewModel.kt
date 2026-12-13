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

package org.spotube.spotube.modules.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.size
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.spotube.spotube.core.backup.BACKUP_MAX_BYTES
import org.spotube.spotube.core.backup.BackupReadResult
import org.spotube.spotube.core.backup.BackupService
import org.spotube.spotube.core.backup.NovaBackup
import org.spotube.spotube.core.backup.decodeBackup
import kotlin.time.Instant

enum class BackupStatus { Idle, Working, Exported, Restored, ExportFailed, NotABackup, NewerFormat, TooLarge }

/** A picked backup waiting for the user's yes, with what it holds. */
data class PendingRestore(val backup: NovaBackup, val dateLabel: String, val playlists: Int, val plays: Int)

data class BackupUiState(val status: BackupStatus = BackupStatus.Idle, val pending: PendingRestore? = null)

class BackupViewModel(private val service: BackupService) : ViewModel() {
    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    /** [file] is where the user chose to save; null = the save dialog was cancelled. */
    fun export(file: PlatformFile?) {
        file ?: return
        _uiState.update { it.copy(status = BackupStatus.Working) }
        viewModelScope.launch {
            val ok = runCatching { withContext(Dispatchers.Default) { file.write(service.export()) } }.isSuccess
            _uiState.update { it.copy(status = if (ok) BackupStatus.Exported else BackupStatus.ExportFailed) }
        }
    }

    fun onPicked(file: PlatformFile?) {
        file ?: return
        _uiState.update { it.copy(status = BackupStatus.Working) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                // Checked before reading, so a huge file is never loaded into memory.
                if (runCatching { file.size() }.getOrDefault(0L) > BACKUP_MAX_BYTES) BackupReadResult.TooLarge
                else runCatching { decodeBackup(file.readBytes()) }.getOrDefault(BackupReadResult.NotABackup)
            }
            _uiState.update {
                when (result) {
                    is BackupReadResult.Ok -> it.copy(status = BackupStatus.Idle, pending = result.backup.toPending())
                    BackupReadResult.NotABackup -> it.copy(status = BackupStatus.NotABackup)
                    BackupReadResult.NewerFormat -> it.copy(status = BackupStatus.NewerFormat)
                    BackupReadResult.TooLarge -> it.copy(status = BackupStatus.TooLarge)
                }
            }
        }
    }

    fun confirmRestore() {
        val pending = _uiState.value.pending ?: return
        _uiState.update { it.copy(status = BackupStatus.Working, pending = null) }
        viewModelScope.launch {
            service.restore(pending.backup)
            _uiState.update { it.copy(status = BackupStatus.Restored) }
        }
    }

    fun dismissRestore() {
        _uiState.update { it.copy(pending = null) }
    }
}

private fun NovaBackup.toPending(): PendingRestore {
    val date = Instant.fromEpochMilliseconds(createdAtEpochMs).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val label = "${date.day.toString().padStart(2, '0')}.${date.month.number.toString().padStart(2, '0')}.${date.year}"
    return PendingRestore(this, label, localPlaylists.size, history.size)
}

/** Suggested file name of a new backup. */
const val BACKUP_FILE_NAME = "nova-backup"
const val BACKUP_FILE_EXTENSION = "json"
