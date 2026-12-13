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

package org.spotube.spotube.core.backup

import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.library.history.ListeningHistoryEntry
import org.spotube.spotube.modules.library.history.mergeHistory
import org.spotube.spotube.modules.library.local.LocalPlaylist
import org.spotube.spotube.modules.settings.UserSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NovaBackupTest {
    private fun play(name: String, at: Long) =
        ListeningHistoryEntry(at, QueueEntry.LocalTrack(name, listOf("A"), 1000, null, url = "file:///$name"))

    @Test
    fun exportNeverContainsTheDeviceSecret() {
        val exported = settingsForExport(UserSettings(jamDeviceKey = "secret", lastJamCode = "ABCDEF"))
        assertEquals("", exported.jamDeviceKey)
        assertEquals("ABCDEF", exported.lastJamCode)
        assertEquals(false, encodeBackup(NovaBackup(settings = exported)).contains("secret"))
    }

    @Test
    fun restoreKeepsWhatBelongsToThisDevice() {
        val current = UserSettings(
            jamDeviceKey = "mine", remoteControlDeviceId = "dev", remoteControlDeviceName = "Phone",
            allowedRemoteDevices = listOf("tv"), cacheFolder = "/here", overloadedDownloadFolder = "/dl",
            localMediaFolders = listOf("/music"))
        val imported = UserSettings(
            jamDeviceKey = "", remoteControlDeviceId = "other", remoteControlDeviceName = "PC",
            allowedRemoteDevices = emptyList(), cacheFolder = "/there", overloadedDownloadFolder = null,
            localMediaFolders = listOf("C:/Music"), lastJamCode = "QWERTY")
        val applied = settingsFromBackup(imported, current)
        assertEquals("mine", applied.jamDeviceKey)
        assertEquals("dev", applied.remoteControlDeviceId)
        assertEquals("Phone", applied.remoteControlDeviceName)
        assertEquals(listOf("tv"), applied.allowedRemoteDevices)
        assertEquals("/here", applied.cacheFolder)
        assertEquals("/dl", applied.overloadedDownloadFolder)
        assertEquals(listOf("/music"), applied.localMediaFolders)
        assertEquals("QWERTY", applied.lastJamCode)
    }

    @Test
    fun roundTrips() {
        val backup = NovaBackup(
            createdAtEpochMs = 42,
            settings = UserSettings(lastJamCode = "ZZZZZZ"),
            localPlaylists = listOf(LocalPlaylist(id = "local:1", name = "Mix", trackPaths = listOf("/a.mp3"))),
            history = listOf(play("a", 10)))
        val read = decodeBackup(encodeBackup(backup).encodeToByteArray())
        assertEquals(BackupReadResult.Ok(backup), read)
    }

    @Test
    fun rejectsWhatIsNotABackup() {
        assertIs<BackupReadResult.NotABackup>(decodeBackup("not json".encodeToByteArray()))
        assertIs<BackupReadResult.NotABackup>(decodeBackup("""{"app":"Other"}""".encodeToByteArray()))
        assertIs<BackupReadResult.NewerFormat>(decodeBackup("""{"app":"NOVA","format":99}""".encodeToByteArray()))
        assertIs<BackupReadResult.TooLarge>(decodeBackup(ByteArray(BACKUP_MAX_BYTES + 1)))
    }

    @Test
    fun historyMergeIsNewestFirstWithoutDuplicates() {
        val merged = mergeHistory(listOf(play("a", 30), play("b", 10)), listOf(play("a", 30), play("c", 20)), limit = 10)
        assertEquals(listOf(30L, 20L, 10L), merged.map { it.playedAtEpochMs })
        assertEquals(2, mergeHistory(listOf(play("a", 3), play("b", 2), play("c", 1)), emptyList(), limit = 2).size)
    }
}
