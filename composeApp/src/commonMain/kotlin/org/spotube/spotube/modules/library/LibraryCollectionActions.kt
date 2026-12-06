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

package org.spotube.spotube.modules.library

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.spotube.spotube.core.i18n.getString
import org.spotube.spotube.core.ui.message.AppMessages
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.library_remove_failed
import spotube.composeapp.generated.resources.library_removed

/**
 * Library actions that cards start and that must outlive them: removing a card's collection
 * also removes the card. The library tabs reload from the saved-id flows on their own.
 */
class LibraryCollectionActions(
    private val libraryRepository: LibraryRepository,
    private val messages: AppMessages
) {
    private val logger = Logger.withTag("LibraryCollectionActions")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val savedPlaylistIds: StateFlow<Set<String>> get() = libraryRepository.savedPlaylistIdsFlow
    val savedAlbumIds: StateFlow<Set<String>> get() = libraryRepository.savedAlbumIdsFlow

    fun removePlaylist(id: String, title: String) =
        remove(title) { libraryRepository.removeSavedPlaylists(listOf(id)) }

    fun removeAlbum(id: String, title: String) =
        remove(title) { libraryRepository.removeSavedAlbums(listOf(id)) }

    private fun remove(title: String, action: suspend () -> Unit) {
        scope.launch {
            val message = runCatching { action() }.fold(
                onSuccess = { getString(Res.string.library_removed, title) },
                onFailure = { e ->
                    logger.e(e) { "Failed to remove $title from the library" }
                    getString(Res.string.library_remove_failed, title)
                }
            )
            messages.post(message)
        }
    }
}
