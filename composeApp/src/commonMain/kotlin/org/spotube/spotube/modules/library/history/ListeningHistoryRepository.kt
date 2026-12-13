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


package org.spotube.spotube.modules.library.history

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import org.spotube.spotube.core.db.DatabaseKeys

/**
 * The listening history as one JSON document in its own DataStore, newest play first. A corrupt file reads as an
 * empty history; the next recorded play rewrites it. Nothing here leaves the device.
 */
class ListeningHistoryRepository(private val store: DataStore<Preferences>) {
    private val json = Json { ignoreUnknownKeys = true }

    val history: Flow<List<ListeningHistoryEntry>> = store.data
        .map { prefs -> decode(prefs[DatabaseKeys.LISTENING_HISTORY_STATE_KEY]) }
        .catch { emit(emptyList()) }

    suspend fun record(play: ListeningHistoryEntry) {
        store.edit { prefs ->
            val current = decode(prefs[DatabaseKeys.LISTENING_HISTORY_STATE_KEY])
            prefs[DatabaseKeys.LISTENING_HISTORY_STATE_KEY] = json.encodeToString(appendPlay(current, play))
        }
    }

    /** Adds plays from a backup to this device's history (see [mergeHistory]). */
    suspend fun mergeFromBackup(plays: List<ListeningHistoryEntry>) {
        store.edit { prefs ->
            val current = decode(prefs[DatabaseKeys.LISTENING_HISTORY_STATE_KEY])
            prefs[DatabaseKeys.LISTENING_HISTORY_STATE_KEY] = json.encodeToString(mergeHistory(current, plays))
        }
    }

    suspend fun clear() {
        store.edit { prefs -> prefs.remove(DatabaseKeys.LISTENING_HISTORY_STATE_KEY) }
    }

    private fun decode(raw: String?): List<ListeningHistoryEntry> = raw
        ?.let { runCatching { json.decodeFromString<List<ListeningHistoryEntry>>(it) }.getOrNull() }
        .orEmpty()
}
