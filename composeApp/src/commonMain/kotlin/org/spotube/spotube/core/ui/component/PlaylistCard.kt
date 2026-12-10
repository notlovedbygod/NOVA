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

package org.spotube.spotube.core.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.plugin_interfaces.plugin_apis.metadata.playlist.MetadataPlaylist
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.playback.CollectionPlaybackHelper
import org.spotube.spotube.core.remote.CollectionPlaybackKey
import org.spotube.spotube.core.remote.PlaybackDestinationAction
import org.spotube.spotube.core.remote.RemoteCollectionType
import org.spotube.spotube.core.remote.RemotePlaybackController
import org.spotube.spotube.core.ui.component.cards.PlayableCard
import kotlinx.coroutines.launch
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.ui.component.AdaptiveMenuItem
import org.spotube.spotube.modules.library.LibraryCollectionActions
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxAddSquare
import org.spotube.spotube.resources.iconsax.IconsaxNext
import org.spotube.spotube.resources.iconsax.IconsaxTrash
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.library_remove_from_library
import spotube.composeapp.generated.resources.player_add_to_queue_content_description
import spotube.composeapp.generated.resources.track_options_play_next
import org.koin.compose.koinInject

@Composable
fun PlaylistCard(
    playlist: MetadataPlaylist,
    modifier: Modifier = Modifier,
    audioPlayerQueue: AudioPlayerQueue = koinInject(),
    playbackHelper: CollectionPlaybackHelper = koinInject(),
    navigationCommands: NavigationCommands = koinInject(),
    remotePlaybackController: RemotePlaybackController = koinInject(),
    libraryActions: LibraryCollectionActions = koinInject(),
    audioPlayer: AudioPlayerInterface = koinInject(),
    listMode: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val currentCollectionEntry by audioPlayerQueue.currentCollectionEntryFlow.collectAsStateWithLifecycle()
    val busyCollections by remotePlaybackController.busyCollections.collectAsStateWithLifecycle()

    val savedIds by libraryActions.savedPlaylistIds.collectAsStateWithLifecycle()
    val playerState by audioPlayer.playerStateFlow.collectAsStateWithLifecycle()
    val isCurrent = currentCollectionEntry?.id == playlist.id
    val menuItems = listOfNotNull(
        AdaptiveMenuItem(
            icon = Iconsax.IconsaxNext,
            label = stringResource(Res.string.track_options_play_next),
            onClick = { remotePlaybackController.requestCollectionPlayNext(RemoteCollectionType.Playlist, playlist.id, playlist.title) }
        ),
        AdaptiveMenuItem(
            icon = Iconsax.IconsaxAddSquare,
            label = stringResource(Res.string.player_add_to_queue_content_description),
            onClick = { remotePlaybackController.requestCollectionAddToQueue(RemoteCollectionType.Playlist, playlist.id, playlist.title) }
        ),
        if (playlist.id in savedIds) AdaptiveMenuItem(
            icon = Iconsax.IconsaxTrash,
            label = stringResource(Res.string.library_remove_from_library),
            onClick = { libraryActions.removePlaylist(playlist.id, playlist.title) },
            dividerBefore = true
        ) else null
    )

    PlayableCard(
        title = playlist.title,
        subtitle = playlist.description,
        imageURL = playlist.thumbnails.firstOrNull()?.url,
        isPlaying = isCurrent && playerState == PlayerState.PLAYING,
        onClick = {
            navigationCommands.navigateTo(Routes.Playlist(playlist.id))
        },
        onPlay = {
            remotePlaybackController.requestCollectionPlay(
                RemoteCollectionType.Playlist,
                playlist.id,
                playlist.title
            )
        },
        onAddToQueue = {
            remotePlaybackController.requestCollectionAddToQueue(
                RemoteCollectionType.Playlist,
                playlist.id,
                playlist.title
            )
        },
        modifier = modifier,
        sharedElementKey = "playlist_art_${playlist.id}",
        listMode = listMode,
        menuItems = menuItems,
        playLoading = CollectionPlaybackKey(RemoteCollectionType.Playlist, playlist.id, PlaybackDestinationAction.Play) in busyCollections,
        addToQueueLoading = CollectionPlaybackKey(RemoteCollectionType.Playlist, playlist.id, PlaybackDestinationAction.AddToQueue) in busyCollections
    )
}
