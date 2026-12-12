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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.Image
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.spotube.spotube.core.ui.theming.engine.AppLayout
import org.spotube.spotube.core.ui.theming.engine.ThemeRuntime
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.ui.image.sampleCoverPixels
import org.spotube.spotube.modules.lyrics.LyricsUiState
import org.spotube.spotube.modules.settings.PlayerBackground
import org.spotube.spotube.modules.settings.UserSettingsSource
import org.spotube.spotube.modules.widget.WidgetPalette

/** What the phone "Now playing" screen paints behind its content. */
data class ExpandedPlayerUiState(
    val background: PlayerBackground = PlayerBackground.Plain,
    /** The current cover's color (ARGB) when [background] is [PlayerBackground.Cover] and it is known; null = plain look. */
    val coverColor: Int? = null,
)

/** The color of one cover, remembered with the cover it was taken from so a late result never tints the next track. */
private data class CoverColor(val cover: Any?, val argb: Int?)

class ExpandedPlayerViewModel(
    settings: UserSettingsSource,
    audioPlayerQueue: AudioPlayerQueue,
    themeRuntime: ThemeRuntime,
) : ViewModel() {
    private val coverColor = MutableStateFlow(CoverColor(null, null))

    val uiState: StateFlow<ExpandedPlayerUiState> = combine(
        settings.userSettings,
        audioPlayerQueue.currentQueueEntryFlow,
        coverColor,
        themeRuntime.precompiled.map { it.layout }.distinctUntilChanged(),
    ) { userSettings, entry, color, layout ->
        expandedPlayerUiState(playerBackgroundFor(userSettings.playerBackground, layout), entry?.artworkModel, color.cover, color.argb)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpandedPlayerUiState())

    /** Called when the cover [image] of [cover] (the queue entry's artwork model) has loaded. */
    fun onCoverLoaded(cover: Any?, image: Image) {
        if (uiState.value.background != PlayerBackground.Cover || coverColor.value.cover == cover) return
        viewModelScope.launch {
            val argb = withContext(Dispatchers.Default) {
                runCatching { sampleCoverPixels(image)?.let(WidgetPalette::dominantColor) }.getOrNull()
            }
            coverColor.value = CoverColor(cover, argb)
        }
    }
}

/** The Glass layout always tints the player with the cover; other themes follow the user's setting. */
internal fun playerBackgroundFor(setting: PlayerBackground, layout: AppLayout): PlayerBackground =
    if (layout == AppLayout.Glass) PlayerBackground.Cover else setting

/** Pure rule behind [ExpandedPlayerViewModel.uiState]: the cover tint only applies to the cover it was taken from. */
internal fun expandedPlayerUiState(
    background: PlayerBackground,
    currentCover: Any?,
    colorCover: Any?,
    colorArgb: Int?,
): ExpandedPlayerUiState = ExpandedPlayerUiState(
    background = background,
    coverColor = colorArgb.takeIf { background == PlayerBackground.Cover && currentCover != null && currentCover == colorCover },
)

/** What the lyrics section under the player shows. */
sealed interface ExpandedPlayerLyrics {
    data class Synced(val state: LyricsUiState) : ExpandedPlayerLyrics
    data class Plain(val text: String) : ExpandedPlayerLyrics
}

/** Synced lyrics win over plain text; nothing while loading or when the track has none. */
internal fun LyricsUiState.expandedPlayerLyrics(): ExpandedPlayerLyrics? = when {
    isLoading -> null
    !syncedLyrics.isNullOrEmpty() -> ExpandedPlayerLyrics.Synced(this)
    !plainLyrics.isNullOrBlank() -> ExpandedPlayerLyrics.Plain(plainLyrics.trim())
    else -> null
}
