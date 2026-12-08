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

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.composeunstyled.LocalTextStyle
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumCard
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.millennium.composables.MillenniumSlider
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsLine
import org.spotube.spotube.core.audioplayer.LoopState
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.engine.AppComponents
import org.spotube.spotube.core.ui.theming.engine.AppState
import org.spotube.spotube.core.ui.theming.engine.PlayersSlots
import org.spotube.spotube.modules.lyrics.SyncedLyricsList
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.Iconsax3DotsMore
import org.spotube.spotube.resources.iconsax.IconsaxArrowDown4
import org.spotube.spotube.resources.iconsax.IconsaxArrowSquareUp
import org.spotube.spotube.resources.iconsax.IconsaxMusicFilter
import org.spotube.spotube.resources.iconsax.IconsaxNext
import org.spotube.spotube.resources.iconsax.IconsaxPause
import org.spotube.spotube.resources.iconsax.IconsaxPlay
import org.spotube.spotube.resources.iconsax.IconsaxPrevious
import org.spotube.spotube.resources.iconsax.IconsaxRepeatMusic
import org.spotube.spotube.resources.iconsax.IconsaxRepeateMusic
import org.spotube.spotube.resources.iconsax.IconsaxRepeateOne
import org.spotube.spotube.resources.iconsax.IconsaxShuffle
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.player_collapse_content_description
import spotube.composeapp.generated.resources.player_disable_shuffle_content_description
import spotube.composeapp.generated.resources.player_enable_shuffle_content_description
import spotube.composeapp.generated.resources.player_expand_lyrics_content_description
import spotube.composeapp.generated.resources.player_loop_mode_all
import spotube.composeapp.generated.resources.player_loop_mode_none
import spotube.composeapp.generated.resources.player_loop_mode_one
import spotube.composeapp.generated.resources.player_lyrics
import spotube.composeapp.generated.resources.player_next_content_description
import spotube.composeapp.generated.resources.player_now_playing
import spotube.composeapp.generated.resources.player_options_content_description
import spotube.composeapp.generated.resources.player_pause_content_description
import spotube.composeapp.generated.resources.player_play_content_description
import spotube.composeapp.generated.resources.player_previous_content_description
import spotube.composeapp.generated.resources.player_seek_label
import spotube.composeapp.generated.resources.queue_title

/** Size of the round play/pause button on the phone player. */
private val PlayButtonSize = 72.dp

/**
 * The phone "Now playing" screen without its view models: the first page fills exactly one screen (cover takes the
 * free height), and when the track has lyrics they follow below, reached by scrolling down. [coverColor] (ARGB) tints
 * the background and the lyrics card ("Cover colors" setting); null keeps the app background.
 */
@Composable
internal fun ExpandedPlayerContent(
    playerUiState: PlayerUiState,
    coverColor: Int?,
    lyrics: ExpandedPlayerLyrics?,
    controlsEnabled: Boolean,
    onCollapse: () -> Unit,
    onQueue: () -> Unit,
    onMoreOptions: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onShuffleToggle: () -> Unit,
    onLoopToggle: () -> Unit,
    onSeek: (Float) -> Unit,
    onArtistClick: (String) -> Unit,
    onCoverLoaded: (cover: Any?, image: coil3.Image) -> Unit,
    onExpandLyrics: () -> Unit,
    onLyricLineClick: (LyricsLine) -> Unit,
    heartButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    albumArtModifier: Modifier = Modifier,
    initialScroll: Int = 0,
) {
    val tint by animateColorAsState(coverColor?.let(::Color) ?: Color.Transparent)
    val root = AppComponents.slot(PlayersSlots.ExpandedPlayerRoot)[AppState.Default]
    val backdrop = if (tint.alpha > 0f) {
        Modifier.background(Brush.verticalGradient(listOf(tint.copy(alpha = tint.alpha * 0.6f), tint.copy(alpha = tint.alpha * 0.3f), Color.Transparent)))
    } else Modifier

    BoxWithConstraints(modifier.fillMaxSize().then(backdrop).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val pageHeight = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState(initialScroll))) {
            Column(Modifier.fillMaxWidth().height(pageHeight).padding(root.contentPadding)) {
                Spacer(Modifier.height(root.topSpacing))
                PlayerHeader(onCollapse, onQueue, onMoreOptions)
                PlayerCover(playerUiState, albumArtModifier, onCoverLoaded, Modifier.weight(1f))
                PlayerInfo(playerUiState, onArtistClick, heartButton)
                PlayerTransport(
                    playerUiState, controlsEnabled, onPlayPause, onSkipPrevious, onSkipNext,
                    onShuffleToggle, onLoopToggle, onSeek
                )
            }
            if (lyrics != null) {
                LyricsSection(
                    lyrics = lyrics,
                    tint = tint,
                    listHeight = pageHeight * 0.7f,
                    onExpand = onExpandLyrics,
                    onLineClick = onLyricLineClick,
                    modifier = Modifier.padding(root.contentPadding)
                )
            }
        }
    }
}

@Composable
private fun PlayerHeader(onCollapse: () -> Unit, onQueue: () -> Unit, onMoreOptions: () -> Unit) {
    val root = AppComponents.slot(PlayersSlots.ExpandedPlayerRoot)[AppState.Default]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        MillenniumIconButton(onClick = onCollapse, style = MillenniumIconButtonStyle.Quiet) {
            AppIcon(Iconsax.IconsaxArrowDown4, contentDescription = stringResource(Res.string.player_collapse_content_description))
        }
        // Balances the two buttons on the right so the title stays centred.
        Spacer(Modifier.size(40.dp))
        Text(
            text = stringResource(Res.string.player_now_playing),
            style = root.headerStyle,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        MillenniumIconButton(onClick = onQueue, style = MillenniumIconButtonStyle.Quiet) {
            AppIcon(Iconsax.IconsaxMusicFilter, contentDescription = stringResource(Res.string.queue_title))
        }
        MillenniumIconButton(onClick = onMoreOptions, style = MillenniumIconButtonStyle.Quiet) {
            AppIcon(Iconsax.Iconsax3DotsMore, contentDescription = stringResource(Res.string.player_options_content_description))
        }
    }
}

@Composable
private fun PlayerCover(
    playerUiState: PlayerUiState,
    albumArtModifier: Modifier,
    onCoverLoaded: (Any?, coil3.Image) -> Unit,
    modifier: Modifier,
) {
    val art = AppComponents.slot(PlayersSlots.ExpandedPlayerArtwork)[AppState.Default]
    val cover = playerUiState.coverModel
    // Spare height on tall phones goes mostly above the cover, so the cover stays close to the title under it.
    Box(modifier.fillMaxWidth().padding(art.padding), contentAlignment = BiasAlignment(0f, 0.4f)) {
        // Square, as wide as the theme allows, shrinking to the free height on short screens.
        Box(
            Modifier
                .fillMaxWidth(art.widthFraction)
                .aspectRatio(1f)
                .then(albumArtModifier)
                .clip(art.shape)
                .background(art.background)
        ) {
            AsyncImage(
                model = cover,
                contentDescription = playerUiState.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onSuccess = { onCoverLoaded(cover, it.result.image) }
            )
        }
    }
}

@Composable
private fun PlayerInfo(playerUiState: PlayerUiState, onArtistClick: (String) -> Unit, heartButton: @Composable () -> Unit) {
    val info = AppComponents.slot(PlayersSlots.ExpandedPlayerInfo)[AppState.Default]
    Row(Modifier.fillMaxWidth().padding(info.rowPadding), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = playerUiState.title, style = info.titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            PlayerArtistsText(
                artists = playerUiState.artistList,
                onArtistClick = onArtistClick,
                style = info.artistStyle,
                color = info.artistStyle.color
            )
        }
        heartButton()
    }
}

@Composable
private fun PlayerTransport(
    playerUiState: PlayerUiState,
    controlsEnabled: Boolean,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onShuffleToggle: () -> Unit,
    onLoopToggle: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    val transport = AppComponents.slot(PlayersSlots.ExpandedPlayerTransport)[AppState.Default]
    // A new track drops any half-finished drag, so the bar never keeps the previous track's position.
    var isSeeking by remember(playerUiState.currentQueueEntry) { mutableStateOf(false) }
    var seekProgress by remember(playerUiState.currentQueueEntry) { mutableFloatStateOf(0f) }
    Column(Modifier.padding(transport.seekPadding)) {
        MillenniumSlider(
            value = if (isSeeking) seekProgress else playerUiState.progress,
            onValueChange = {
                seekProgress = it
                isSeeking = true
            },
            onValueChangeFinished = {
                isSeeking = false
                onSeek(seekProgress)
            },
            enabled = playerUiState.seekDuration.inWholeMilliseconds > 0L,
            label = stringResource(Res.string.player_seek_label),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            Modifier.fillMaxWidth().padding(transport.timePadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = formatPlayerTime(playerUiState.position), style = transport.timeStyle)
            Text(text = formatPlayerTime(playerUiState.displayDuration), style = transport.timeStyle)
        }
        Row(
            Modifier.fillMaxWidth().padding(transport.controlsPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MillenniumIconButton(onClick = onShuffleToggle, enabled = controlsEnabled, style = MillenniumIconButtonStyle.Quiet) {
                AppIcon(
                    Iconsax.IconsaxShuffle,
                    contentDescription = stringResource(if (playerUiState.isShuffling) Res.string.player_disable_shuffle_content_description else Res.string.player_enable_shuffle_content_description),
                    tint = if (playerUiState.isShuffling) transport.activeTint else transport.inactiveTint
                )
            }
            MillenniumIconButton(onClick = onSkipPrevious, enabled = controlsEnabled, style = MillenniumIconButtonStyle.Quiet) {
                AppIcon(Iconsax.IconsaxPrevious, contentDescription = stringResource(Res.string.player_previous_content_description), size = 30.dp)
            }
            MillenniumIconButton(onClick = onPlayPause, style = MillenniumIconButtonStyle.Primary, modifier = Modifier.size(PlayButtonSize)) {
                AppIcon(
                    if (playerUiState.isPlaying) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                    contentDescription = stringResource(if (playerUiState.isPlaying) Res.string.player_pause_content_description else Res.string.player_play_content_description),
                    modifier = Modifier.size(transport.playIconSize),
                    tint = LocalTextStyle.current.color
                )
            }
            MillenniumIconButton(onClick = onSkipNext, enabled = controlsEnabled, style = MillenniumIconButtonStyle.Quiet) {
                AppIcon(Iconsax.IconsaxNext, contentDescription = stringResource(Res.string.player_next_content_description), size = 30.dp)
            }
            MillenniumIconButton(onClick = onLoopToggle, enabled = controlsEnabled, style = MillenniumIconButtonStyle.Quiet) {
                AppIcon(
                    imageVector = when (playerUiState.loopState) {
                        LoopState.NONE -> Iconsax.IconsaxRepeateMusic
                        LoopState.ONE -> Iconsax.IconsaxRepeateOne
                        LoopState.ALL -> Iconsax.IconsaxRepeatMusic
                    },
                    contentDescription = stringResource(when (playerUiState.loopState) { LoopState.NONE -> Res.string.player_loop_mode_none; LoopState.ONE -> Res.string.player_loop_mode_one; LoopState.ALL -> Res.string.player_loop_mode_all }),
                    tint = if (playerUiState.loopState == LoopState.NONE) transport.inactiveTint else transport.activeTint
                )
            }
        }
    }
}

/**
 * The lyrics below the first page. Synced lyrics follow playback (tap a line to seek) in a box of [listHeight];
 * plain lyrics are shown whole. With a cover [tint] the card is the theme surface mixed with the cover color, so the
 * theme's text colors stay readable in light and dark.
 */
@Composable
private fun LyricsSection(
    lyrics: ExpandedPlayerLyrics,
    tint: Color,
    listHeight: Dp,
    onExpand: () -> Unit,
    onLineClick: (LyricsLine) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slot = AppComponents.slot(PlayersSlots.ExpandedPlayerLyrics)[AppState.Default]
    val surface = AppTheme.colors.surfaceContainer
    MillenniumCard(
        modifier = modifier.fillMaxWidth().padding(slot.outerPadding),
        contentPadding = slot.contentPadding,
        contentSpacing = slot.contentSpacing,
        shadowElevation = slot.shadowElevation,
        background = if (tint.alpha > 0f) SolidColor(tint.copy(alpha = tint.alpha * 0.35f).compositeOver(surface)) else null
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = stringResource(Res.string.player_lyrics), style = slot.titleStyle, modifier = Modifier.weight(1f))
            MillenniumIconButton(onClick = onExpand, style = MillenniumIconButtonStyle.Quiet) {
                AppIcon(
                    Iconsax.IconsaxArrowSquareUp,
                    contentDescription = stringResource(Res.string.player_expand_lyrics_content_description),
                    tint = slot.iconTint
                )
            }
        }
        when (lyrics) {
            is ExpandedPlayerLyrics.Synced -> SyncedLyricsList(
                lines = lyrics.state.syncedLyrics.orEmpty(),
                currentIndex = lyrics.state.currentIndex,
                modifier = Modifier.fillMaxWidth().height(listHeight),
                onLineClick = onLineClick
            )
            is ExpandedPlayerLyrics.Plain -> Text(
                text = lyrics.text,
                style = AppTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}
