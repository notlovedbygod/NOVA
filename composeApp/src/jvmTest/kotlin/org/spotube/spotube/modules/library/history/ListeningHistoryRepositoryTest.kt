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

package org.spotube.spotube.modules.library.history

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.spotube.spotube.core.audioplayer.QueueEntry
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ListeningHistoryRepositoryTest {
    private fun file(): File = File(Files.createTempDirectory("listening-history-test").toFile(), "history.preferences_pb")

    private fun repository(file: File) =
        ListeningHistoryRepository(PreferenceDataStoreFactory.createWithPath(produceFile = { file.absolutePath.toPath() }))

    private fun play(name: String, at: Long) = ListeningHistoryEntry(
        at, QueueEntry.LocalTrack(name = name, artists = listOf("A"), duration = 1_000, album = null, url = "/m/$name"))

    @Test
    fun recordsNewestFirstAndClears() = runBlocking {
        val repository = repository(file())
        assertTrue(repository.history.first().isEmpty())
        repository.record(play("a", 1))
        repository.record(play("b", 2))
        assertEquals(listOf(2L, 1L), repository.history.first().map { it.playedAtEpochMs })
        repository.clear()
        assertTrue(repository.history.first().isEmpty())
    }

    @Test
    fun corruptFileReadsAsEmptyHistory() = runBlocking {
        val file = file()
        file.writeText("not protobuf")
        assertTrue(repository(file).history.first().isEmpty())
    }
}
