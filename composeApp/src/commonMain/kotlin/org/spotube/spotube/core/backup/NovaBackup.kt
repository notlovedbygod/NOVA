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

package org.spotube.spotube.core.backup

import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.spotube.spotube.modules.library.history.ListeningHistoryEntry
import org.spotube.spotube.modules.library.history.ListeningHistoryRepository
import org.spotube.spotube.modules.library.local.LocalPlaylist
import org.spotube.spotube.modules.library.local.LocalPlaylistRepository
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.UserSettings
import kotlin.time.Clock

const val BACKUP_FORMAT = 1
const val BACKUP_MAX_BYTES = 32 * 1024 * 1024

/** One backup file: the user's settings, on-device playlists and listening history. Nothing secret. */
@Serializable
data class NovaBackup(
    val app: String = "NOVA",
    val format: Int = BACKUP_FORMAT,
    val createdAtEpochMs: Long = 0,
    val settings: UserSettings = UserSettings(),
    val localPlaylists: List<LocalPlaylist> = emptyList(),
    val history: List<ListeningHistoryEntry> = emptyList())

sealed interface BackupReadResult {
    data class Ok(val backup: NovaBackup) : BackupReadResult
    data object TooLarge : BackupReadResult
    data object NotABackup : BackupReadResult
    /** Made by a newer NOVA whose format this one doesn't know. */
    data object NewerFormat : BackupReadResult
}

private val backupJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

/** The per-install secret is never written to a file. */
fun settingsForExport(settings: UserSettings): UserSettings = settings.copy(jamDeviceKey = "")

/**
 * The settings to apply from a backup: everything from [imported] except what belongs to this device (its identity,
 * paired devices and folders, which don't exist on another device).
 */
fun settingsFromBackup(imported: UserSettings, current: UserSettings): UserSettings = imported.copy(
    jamDeviceKey = current.jamDeviceKey,
    remoteControlDeviceId = current.remoteControlDeviceId,
    remoteControlDeviceName = current.remoteControlDeviceName,
    allowedRemoteDevices = current.allowedRemoteDevices,
    cacheFolder = current.cacheFolder,
    overloadedDownloadFolder = current.overloadedDownloadFolder,
    localMediaFolders = current.localMediaFolders,
    localMediaFolderBookmarks = current.localMediaFolderBookmarks)

fun encodeBackup(backup: NovaBackup): String = backupJson.encodeToString(backup)

fun decodeBackup(bytes: ByteArray): BackupReadResult {
    if (bytes.size > BACKUP_MAX_BYTES) return BackupReadResult.TooLarge
    val backup = runCatching { backupJson.decodeFromString<NovaBackup>(bytes.decodeToString()) }.getOrNull()
        ?: return BackupReadResult.NotABackup
    return when {
        backup.app != "NOVA" -> BackupReadResult.NotABackup
        backup.format > BACKUP_FORMAT -> BackupReadResult.NewerFormat
        else -> BackupReadResult.Ok(backup)
    }
}

/** Reads the stores into a backup and applies one back. Koin single. */
class BackupService(
    private val settings: SettingsRepository,
    private val playlists: LocalPlaylistRepository,
    private val history: ListeningHistoryRepository) {

    suspend fun export(): ByteArray = encodeBackup(
        NovaBackup(
            createdAtEpochMs = Clock.System.now().toEpochMilliseconds(),
            settings = settingsForExport(settings.getCurrentSettings()),
            localPlaylists = playlists.playlistsFlow.first(),
            history = history.history.first())).encodeToByteArray()

    suspend fun restore(backup: NovaBackup) {
        settings.updateSettings(settingsFromBackup(backup.settings, settings.getCurrentSettings()))
        playlists.mergeFromBackup(backup.localPlaylists)
        history.mergeFromBackup(backup.history)
    }
}
