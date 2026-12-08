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

package org.spotube.spotube.modules.shell


import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.AppIcon
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid

import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.engine.AppComponents
import org.spotube.spotube.core.ui.theming.engine.AppState
import org.spotube.spotube.core.ui.theming.engine.PlayersSlots
import org.spotube.millennium.composables.MillenniumSnackbarHost
import org.spotube.millennium.composables.MillenniumSnackbarHostState
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.millennium.composables.MillenniumModalBottomSheet
import org.spotube.millennium.composables.MillenniumCard
import com.composeunstyled.SheetDetent
import com.composeunstyled.rememberModalBottomSheetState

import com.composeunstyled.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.jam.JamRole
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.modules.downloads.DownloadProgressIcon
import org.spotube.spotube.modules.downloads.DownloadStatus
import org.spotube.spotube.modules.downloads.DownloadsViewModel
import org.spotube.spotube.modules.lyrics.LyricsViewModel
import org.spotube.spotube.modules.saved_tracks.SAVED_TRACKS_COLLECTION_ID
import org.spotube.spotube.modules.saved_tracks.SavedTracksViewModel
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.Iconsax3DotsMore
import org.spotube.spotube.resources.iconsax.IconsaxCd
import org.spotube.spotube.resources.iconsax.IconsaxCheckCircle
import org.spotube.spotube.resources.iconsax.IconsaxCloseSquare
import org.spotube.spotube.resources.iconsax.IconsaxDirectboxReceive
import org.spotube.spotube.resources.iconsax.IconsaxRefreshRight
import org.spotube.spotube.resources.iconsax.InconsaxClock
import org.spotube.spotube.resources.iconsax.SwapHorizontal2
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.milliseconds
import org.spotube.spotube.core.i18n.getString
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.downloads_status_cancelled
import spotube.composeapp.generated.resources.downloads_status_downloading
import spotube.composeapp.generated.resources.downloads_status_failed
import spotube.composeapp.generated.resources.downloads_status_failed_error
import spotube.composeapp.generated.resources.downloads_status_queued
import spotube.composeapp.generated.resources.player_alternative_source
import spotube.composeapp.generated.resources.player_download
import spotube.composeapp.generated.resources.player_download_already_downloaded
import spotube.composeapp.generated.resources.player_download_completed
import spotube.composeapp.generated.resources.player_download_in_progress
import spotube.composeapp.generated.resources.player_download_retrying
import spotube.composeapp.generated.resources.player_download_started
import spotube.composeapp.generated.resources.player_download_status_downloaded
import spotube.composeapp.generated.resources.player_go_to_album
import spotube.composeapp.generated.resources.player_sleep_timer
import spotube.composeapp.generated.resources.player_track_details

// The expanded player on small screens
// on the top left it has a angle/chevron down that can be used to collapse the player back to the
// floating player
// on the top right it has a three dots for options
// The top bar can be used to swipe down and close the player back to the floating player. It should
// follow the user's finger while swiping down and should have a nice animation when collapsing back
// to the floating player
// On the middle the album art stays rounded, centered and takes up most of the space
// Below the album art, on the left the song title and artists are shown and on the right the like
// button is shown
// below that we have the playback controls and the progress bar, which should be similar to the
// large player but with a different layout to fit the smaller screen
// And at the very end we will have the volume slider
@Composable
fun AppExpandedPlayer(
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onCollapse: () -> Unit = {},
    onQueue: () -> Unit = {},
    onAlternativeSource: () -> Unit = {},
    onExpandLyrics: () -> Unit = {},
    onDownloadTrack: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onSleepTimer: () -> Unit = {},
    audioPlayer: AudioPlayerInterface = koinInject(),
    audioPlayerQueue: AudioPlayerQueue = koinInject(),
    playerOptionsViewModel: PlayerOptionsViewModel = koinViewModel(),
    savedTracksViewModel: SavedTracksViewModel = koinViewModel<SavedTracksViewModel>(
        key = SAVED_TRACKS_COLLECTION_ID,
        parameters = { parametersOf() }
    )
) {
    val playerUiState = rememberPlayerUiState(audioPlayer, audioPlayerQueue)
    val jamRoomService: JamRoomService = koinInject()
    val isJamGuest by jamRoomService.role
        .map { it == JamRole.Guest }
        .collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()
    val downloadsViewModel: DownloadsViewModel = koinViewModel()
    val navigationCommands: NavigationCommands = koinInject()
    val currentEntry by audioPlayerQueue.currentQueueEntryFlow.collectAsStateWithLifecycle()
    val playerOptionsUiState by playerOptionsViewModel.uiState.collectAsStateWithLifecycle()
    val currentTrack = remember(currentEntry) {
        (currentEntry as? QueueEntry.StreamingTrack)?.track
    }
    val downloads by downloadsViewModel.downloads.collectAsStateWithLifecycle()
    val currentDownload = remember(currentTrack, downloads) {
        currentTrack?.let { t ->
            downloads.firstOrNull { it.track?.id == t.id }
        }
    }
    val snackbarHostState = remember { MillenniumSnackbarHostState() }
    var previousDownloadStatus by remember(currentTrack?.id) {
        mutableStateOf(currentDownload?.status)
    }
    val albumArtModifier =
        rememberSharedAlbumArtModifier(sharedTransitionScope, animatedVisibilityScope)
    val expandedPlayerViewModel: ExpandedPlayerViewModel = koinViewModel()
    val expandedPlayerUiState by expandedPlayerViewModel.uiState.collectAsStateWithLifecycle()
    val lyricsViewModel: LyricsViewModel = koinViewModel()
    val lyricsUiState by lyricsViewModel.uiState.collectAsStateWithLifecycle()
    val moreOptionsSheetState = rememberModalBottomSheetState(
        initialDetent = SheetDetent.FullyExpanded
    )

    PlayerOptionDialogs(viewModel = playerOptionsViewModel)


    fun onPlayPause() {
        scope.launch {
            if (playerUiState.isPlaying) {
                audioPlayer.pause()
            } else {
                audioPlayer.play()
            }
        }
    }

    fun onSkipPrevious() {
        if (isJamGuest) return
        scope.launch { audioPlayer.skipToPrevious() }
    }

    fun onSkipNext() {
        if (isJamGuest) return
        scope.launch { audioPlayer.skipToNext() }
    }

    fun onShuffleToggle() {
        if (isJamGuest) return
        scope.launch { audioPlayer.shuffle(!playerUiState.isShuffling) }
    }

    fun onLoopToggle() {
        if (isJamGuest) return
        scope.launch { audioPlayer.loop(playerUiState.loopState.next()) }
    }

    fun onSeek(progress: Float) {
        val durationMillis = playerUiState.seekDuration.inWholeMilliseconds
        if (durationMillis <= 0L) return
        scope.launch { audioPlayer.seekTo((durationMillis * progress.coerceIn(0f, 1f)).toLong().milliseconds) }
    }

    LaunchedEffect(moreOptionsSheetState.bottomSheetState.currentDetent) {
        if (moreOptionsSheetState.bottomSheetState.currentDetent == SheetDetent.Hidden) {
            playerOptionsViewModel.dismissMoreOptionsSheet()
        }
    }

    LaunchedEffect(playerOptionsUiState.isMoreOptionsSheetOpen) {
        if (playerOptionsUiState.isMoreOptionsSheetOpen) {
            moreOptionsSheetState.animateTo(SheetDetent.FullyExpanded)
        }
    }

    LaunchedEffect(currentTrack?.id, currentDownload?.status) {
        val status = currentDownload?.status ?: return@LaunchedEffect
        if (status == previousDownloadStatus) return@LaunchedEffect
        previousDownloadStatus = status
        when (status) {
            DownloadStatus.Completed -> snackbarHostState.showSnackbar(
                getString(Res.string.player_download_completed, currentTrack?.title.orEmpty())
            )
            is DownloadStatus.Failed -> snackbarHostState.showSnackbar(
                getString(Res.string.downloads_status_failed_error, currentDownload.errorMessage ?: status.error)
            )
            else -> Unit
        }
    }

    Box(modifier = modifier.fillMaxSize().appBackground()) {
        if (playerOptionsUiState.isMoreOptionsSheetOpen) {
            MillenniumModalBottomSheet(
                state = moreOptionsSheetState,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                contentSpacing = 4.dp
            ) {
                // Grid of Options
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        OptionTile(
                            icon = Iconsax.SwapHorizontal2,
                            label = stringResource(Res.string.player_alternative_source),
                            onClick = {
                                playerOptionsViewModel.dismissMoreOptionsSheet()
                                onAlternativeSource()
                            })
                    }
                    item {
                        val download = currentDownload
                        val status = download?.status
                        val statusLabel = when (status) {
                            is DownloadStatus.Completed -> stringResource(Res.string.player_download_status_downloaded)
                            is DownloadStatus.Failed -> if (download.errorMessage != null) {
                                stringResource(Res.string.downloads_status_failed_error, download.errorMessage)
                            } else stringResource(Res.string.downloads_status_failed)
                            is DownloadStatus.Cancelled -> stringResource(Res.string.downloads_status_cancelled)
                            is DownloadStatus.Queued -> stringResource(Res.string.downloads_status_queued)
                            is DownloadStatus.Downloading -> stringResource(
                                Res.string.downloads_status_downloading,
                                (download.progress.coerceIn(0f, 1f) * 100).toInt()
                            )
                            null -> stringResource(Res.string.player_download)
                        }
                        DownloadOptionTile(
                            track = currentTrack,
                            status = status,
                            statusLabel = statusLabel,
                            onClick = {
                                when (status) {
                                    DownloadStatus.Completed -> scope.launch {
                                        snackbarHostState.showSnackbar(getString(Res.string.player_download_already_downloaded))
                                    }

                                    is DownloadStatus.Failed, DownloadStatus.Cancelled -> {
                                        downloadsViewModel.retry(download.id)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(getString(Res.string.player_download_retrying))
                                        }
                                    }

                                    is DownloadStatus.Downloading, DownloadStatus.Queued -> scope.launch {
                                        snackbarHostState.showSnackbar(getString(Res.string.player_download_in_progress))
                                    }

                                    null -> {
                                        val track = currentTrack
                                        if (track != null) {
                                            downloadsViewModel.downloadTrack(track)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = getString(Res.string.player_download_started, track.title)
                                                )
                                            }
                                        }
                                    }
                                }
                                onDownloadTrack()
                            }
                        )
                    }
                    item {
                        OptionTile(
                            icon = Iconsax.InconsaxClock,
                            label = stringResource(Res.string.player_sleep_timer),
                            onClick = {
                                playerOptionsViewModel.dismissMoreOptionsSheet()
                                playerOptionsViewModel.showSleepTimerDialog()
                                onSleepTimer()
                            })
                    }
                    item {
                        OptionTile(
                            icon = Iconsax.IconsaxCd,
                            label = stringResource(Res.string.player_go_to_album),
                            onClick = {
                                playerOptionsViewModel.dismissMoreOptionsSheet()
                                val albumId = currentTrack?.album?.id
                                if (albumId != null) {
                                    navigationCommands.navigateTo(Routes.Album(albumId))
                                    onCollapse()
                                }
                                onGoToAlbum()
                            })
                    }
                    item {
                        OptionTile(
                            icon = Iconsax.Iconsax3DotsMore,
                            label = stringResource(Res.string.player_track_details),
                            onClick = {
                                playerOptionsViewModel.dismissMoreOptionsSheet()
                                playerOptionsViewModel.showTrackDetails()
                            })
                    }
                }
            }
        }

        ExpandedPlayerContent(
            playerUiState = playerUiState,
            coverColor = expandedPlayerUiState.coverColor,
            lyrics = lyricsUiState.expandedPlayerLyrics(),
            controlsEnabled = !isJamGuest,
            albumArtModifier = albumArtModifier,
            onCollapse = onCollapse,
            onQueue = onQueue,
            onMoreOptions = playerOptionsViewModel::showMoreOptionsSheet,
            onPlayPause = ::onPlayPause,
            onSkipPrevious = ::onSkipPrevious,
            onSkipNext = ::onSkipNext,
            onShuffleToggle = ::onShuffleToggle,
            onLoopToggle = ::onLoopToggle,
            onSeek = ::onSeek,
            onArtistClick = { artistId ->
                navigationCommands.navigateTo(Routes.Artist(artistId))
                // The page opens beneath the player, so get out of the way
                onCollapse()
            },
            onCoverLoaded = expandedPlayerViewModel::onCoverLoaded,
            onExpandLyrics = onExpandLyrics,
            onLyricLineClick = lyricsViewModel::seekToLine,
            heartButton = {
                PlayerHeartButton(
                    audioPlayerQueue = audioPlayerQueue,
                    savedTracksViewModel = savedTracksViewModel,
                    style = MillenniumIconButtonStyle.Quiet
                )
            }
        )

        MillenniumSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun rememberSharedAlbumArtModifier(
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return Modifier

    with(sharedTransitionScope) {
        return Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = "player_album_art"),
            animatedVisibilityScope = animatedVisibilityScope
        )
    }
}

@Composable
private fun OptionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tile = AppComponents.slot(PlayersSlots.ExpandedPlayerOptionTile)[AppState.Default]
    MillenniumCard(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        contentPadding = tile.contentPadding
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppIcon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(tile.iconSize),
                    tint = tile.iconTint
                )
                Spacer(modifier = Modifier.height(tile.spacing))
                Text(
                    text = label,
                    style = tile.labelStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DownloadOptionTile(
    track: MetadataTrack?,
    status: DownloadStatus?,
    statusLabel: String,
    onClick: () -> Unit
) {
    val tile = AppComponents.slot(PlayersSlots.ExpandedPlayerOptionTile)[AppState.Default]
    val icon = when (status) {
        DownloadStatus.Completed -> Iconsax.IconsaxCheckCircle
        is DownloadStatus.Failed -> Iconsax.IconsaxCloseSquare
        DownloadStatus.Cancelled -> Iconsax.IconsaxRefreshRight
        DownloadStatus.Queued -> Iconsax.InconsaxClock
        DownloadStatus.Downloading, null -> Iconsax.IconsaxDirectboxReceive
    }
    val statusTint = when (status) {
        DownloadStatus.Completed -> AppTheme.colors.primary
        is DownloadStatus.Failed -> AppTheme.colors.error
        else -> tile.iconTint
    }

    MillenniumCard(
        modifier = Modifier.aspectRatio(1f).clickable(onClick = onClick),
        contentPadding = tile.contentPadding
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (status is DownloadStatus.Downloading) {
                    DownloadProgressIcon(
                        track = track,
                        icon = icon,
                        contentDescription = statusLabel,
                        modifier = Modifier.size(tile.iconSize),
                        size = tile.iconSize,
                        tint = statusTint,
                        progressTint = AppTheme.colors.primary
                    )
                } else {
                    AppIcon(
                        imageVector = icon,
                        contentDescription = statusLabel,
                        modifier = Modifier.size(tile.iconSize),
                        tint = statusTint
                    )
                }
                Spacer(modifier = Modifier.height(tile.spacing))
                Text(
                    text = statusLabel,
                    style = tile.labelStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (status is DownloadStatus.Failed) AppTheme.colors.error else AppTheme.colors.onSurface
                )
            }
        }
    }
}
