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

package org.spotube.spotube.modules.home

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.jam.JamRole
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.modules.blacklist.BlacklistRepository
import org.spotube.spotube.modules.library.history.ListeningHistoryRepository
import org.spotube.spotube.modules.library.local.indexByReferencePath
import org.spotube.spotube.modules.library.local_tracks.media.LocalMediaLibraryCoordinator
import org.spotube.spotube.modules.saved_tracks.SavedTracksRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseGenre
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseItem
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseSection
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.spotube.core.di.injectLogger
import org.spotube.spotube.modules.plugin.PluginManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.UserSettingsSource
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.spotube.spotube.core.i18n.getString
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.common_unknown_error

sealed interface HomeScreenState {
    data object Loading : HomeScreenState

    sealed interface Data : HomeScreenState {
        val featuredItems: List<MetadataBrowseItem>
        val genres: List<MetadataBrowseGenre>
        val selectedGenreId: String?
        val browseSections: Map<String, List<MetadataBrowseSection>?>
        val paginationStrategies: Map<String, PaginationStrategy?>

        data class Loaded(
            override val featuredItems: List<MetadataBrowseItem>,
            override val genres: List<MetadataBrowseGenre>,
            override val selectedGenreId: String?,
            override val browseSections: Map<String, List<MetadataBrowseSection>?>,
            override val paginationStrategies: Map<String, PaginationStrategy?>) : Data {
            fun toLoadingMore(): LoadingMore = LoadingMore(
                featuredItems = featuredItems,
                genres = genres,
                selectedGenreId = selectedGenreId,
                browseSections = browseSections,
                paginationStrategies = paginationStrategies)
        }

        data class LoadingMore(
            override val featuredItems: List<MetadataBrowseItem>,
            override val genres: List<MetadataBrowseGenre>,
            override val selectedGenreId: String?,
            override val browseSections: Map<String, List<MetadataBrowseSection>?>,
            override val paginationStrategies: Map<String, PaginationStrategy?>) : Data
    }

    data class Error(val message: String) : HomeScreenState
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeScreenViewModel(
    private val repository: HomeScreenRepository,
    private val pluginManager: PluginManager,
    settingsSource: UserSettingsSource,
    private val history: ListeningHistoryRepository,
    private val savedTracks: SavedTracksRepository,
    private val blacklist: BlacklistRepository,
    private val localMedia: LocalMediaLibraryCoordinator,
    private val queue: AudioPlayerQueue,
    private val jam: JamRoomService,
) : ViewModel(), KoinComponent {
    private val logger by injectLogger<HomeScreenViewModel>()

    private val wave = MutableStateFlow(WaveState.Idle)
    val waveState = wave.asStateFlow()

    fun startWave() {
        if (wave.value == WaveState.Loading) return
        wave.value = WaveState.Loading
        viewModelScope.launch {
            try {
                if (jam.role.value == JamRole.Guest) {
                    wave.value = WaveState.Guest
                    return@launch
                }
                val plugin = pluginManager.selectedMetadataPlugin.value
                val blockedTracks = blacklist.blacklistedTracks.first().mapTo(mutableSetOf()) { it.id }
                val blockedArtists = blacklist.blacklistedArtists.first().mapTo(mutableSetOf()) { it.id }
                val local = localMedia.cacheState.value.folders.flatMap { it.tracks }
                val index = local.indexByReferencePath()
                val recent = history.history.first().mapNotNull { play ->
                    when (val entry = play.entry) {
                        is QueueEntry.LocalTrack -> index[entry.url]?.let { entry.copy(url = it.path, coverBytes = it.coverBytes) }
                        is QueueEntry.StreamingTrack -> if (plugin == null) null else entry.copy(url = "", addedBy = "")
                    }
                }
                val library = local.shuffled().take(25).map {
                    QueueEntry.LocalTrack(it.name, it.artists, it.durationMs, it.album, it.coverBytes, it.path)
                }
                val familiar = waveSeeds(recent, library, blockedTracks, blockedArtists)
                val seeds = if (plugin == null) familiar else supplementWaveSeeds(familiar) {
                    val saved = savedTracks.getSavedTracks()?.items.orEmpty().map { QueueEntry.StreamingTrack(it, "") }
                    waveSeeds(emptyList(), saved, blockedTracks, blockedArtists)
                }
                if (seeds.isEmpty()) {
                    wave.value = WaveState.Empty
                    return@launch
                }
                val ids = seeds.filterIsInstance<QueueEntry.StreamingTrack>().take(5).map { it.track.id }
                val discoveries = if (plugin == null || ids.isEmpty()) emptyList() else try {
                    withTimeoutOrNull(5_000) {
                        pluginManager.withScope {
                            plugin.use { metadataTrackAPI.recommendationsBasedOnTracks(ids, limit = 20) }
                        }
                    }.orEmpty().map { QueueEntry.StreamingTrack(it, "") }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.w(e) { "Wave recommendations unavailable, playing familiar tracks" }
                    emptyList()
                }
                val fresh = waveSeeds(emptyList(), discoveries, blockedTracks, blockedArtists)
                if (jam.role.value == JamRole.Guest) wave.value = WaveState.Guest
                else if (pluginManager.selectedMetadataPlugin.value !== plugin) wave.value = WaveState.Failed
                else {
                    queue.loadWave(waveMix(seeds, fresh))
                    wave.value = WaveState.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(e) { "Failed to start My Wave" }
                wave.value = WaveState.Failed
            } finally {
                wave.compareAndSet(WaveState.Loading, WaveState.Idle)
            }
        }
    }

    private val state = MutableStateFlow<HomeScreenState>(HomeScreenState.Loading)

    /** What Home shows: the loaded data with the user's section order, hidden rows and switches applied. */
    val uiState: StateFlow<HomeScreenState> = combine(state, settingsSource.userSettings) { current, settings ->
        current.arrangedFor(settings)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, state.value.arrangedFor(settingsSource.userSettings.value))

    /** Which optional shortcuts the phone header shows (Support is always there). */
    val headerButtons: StateFlow<HomeHeaderButtons> = settingsSource.userSettings
        .map { HomeHeaderButtons(jam = it.showHomeJamButton) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeHeaderButtons())

    init {
        viewModelScope.launch {
            pluginManager.selectedMetadataPlugin
                .filterNotNull()
                .flatMapLatest { it.loggedInFlow }
                .distinctUntilChanged().collect {
                    loadInitialData()
                }
        }
    }

    private suspend fun loadInitialData() = runCatching {
        state.value = HomeScreenState.Loading
        val featuredItems = repository.featuredItems() ?: emptyList()
        val genres = repository.genres() ?: emptyList()
        val firstGenreId = genres.firstOrNull()?.id
        val browseSections = mutableMapOf<String, List<MetadataBrowseSection>?>()
        val paginationStrategies = mutableMapOf<String, PaginationStrategy?>()
        if (firstGenreId != null) {
            val result = repository.list(firstGenreId)
            browseSections[firstGenreId] = result?.items ?: emptyList()
            paginationStrategies[firstGenreId] = result?.nextPagination
        }
        state.value = HomeScreenState.Data.Loaded(
            featuredItems = featuredItems,
            genres = genres,
            selectedGenreId = firstGenreId,
            browseSections = browseSections,
            paginationStrategies = paginationStrategies)
    }.onFailure { e ->
        logger.e(e) { "Failed to load home screen data" }
        state.value = HomeScreenState.Error(e.message ?: getString(Res.string.common_unknown_error))
    }

    fun selectGenre(genreId: String) {
        val currentState = state.value
        if (currentState is HomeScreenState.Data) {
            state.value = when (currentState) {
                is HomeScreenState.Data.Loaded -> currentState.copy(selectedGenreId = genreId)
                is HomeScreenState.Data.LoadingMore -> currentState.copy(selectedGenreId = genreId)
            }
            if (currentState.browseSections[genreId] == null) {
                viewModelScope.launch {
                    val result = repository.list(genreId)
                    val current = state.value
                    if (current is HomeScreenState.Data) {
                        state.value = HomeScreenState.Data.Loaded(
                            featuredItems = current.featuredItems,
                            genres = current.genres,
                            selectedGenreId = genreId,
                            browseSections = current.browseSections + (genreId to (result?.items ?: emptyList())),
                            paginationStrategies = current.paginationStrategies + (genreId to result?.nextPagination))
                    }
                }
            }
        }
    }

    suspend fun loadMoreData() = runCatching {
        val currentState = state.value
        if (currentState is HomeScreenState.Data.Loaded) {
            val genreId = currentState.selectedGenreId ?: return@runCatching
            val pagination = currentState.paginationStrategies[genreId] ?: return@runCatching
            state.value = currentState.toLoadingMore()
            val result = repository.list(genreId, pagination)
            val existingSections = currentState.browseSections[genreId] ?: emptyList()
            state.value = HomeScreenState.Data.Loaded(
                featuredItems = currentState.featuredItems,
                genres = currentState.genres,
                selectedGenreId = genreId,
                browseSections = currentState.browseSections + (genreId to (existingSections + (result?.items ?: emptyList()))),
                paginationStrategies = currentState.paginationStrategies + (genreId to result?.nextPagination))
        }
    }.onFailure { e ->
        logger.e(e) { "Failed to load more home screen data" }
        state.value = HomeScreenState.Error(e.message ?: getString(Res.string.common_unknown_error))
    }

    fun refresh() {
        viewModelScope.launch {
            repository.invalidateCaches()
            loadInitialData()
        }
    }
}

data class HomeHeaderButtons(val jam: Boolean = false)

/**
 * Applies the Home settings: the user's order and hidden rows to the first chip ("All", the plugin's own Home;
 * other chips are category pages with their own rows), and the carousel / chips switches.
 */
internal fun HomeScreenState.arrangedFor(settings: UserSettings): HomeScreenState {
    if (this !is HomeScreenState.Data) return this
    val homeGenreId = genres.firstOrNull()?.id
    val sections = browseSections.mapValues { (genreId, list) ->
        if (genreId == homeGenreId && list != null) {
            arrangeHomeSections(list, settings.homeSectionOrder, settings.hiddenHomeSections)
        } else list
    }
    val featured = if (settings.showHomeCarousel) featuredItems else emptyList()
    val shownGenres = if (settings.showHomeGenres) genres else emptyList()
    // With the chips hidden there is no way back from a category page, so Home shows its own rows.
    val selected = if (settings.showHomeGenres) selectedGenreId else homeGenreId
    return when (this) {
        is HomeScreenState.Data.Loaded ->
            copy(featuredItems = featured, genres = shownGenres, selectedGenreId = selected, browseSections = sections)
        is HomeScreenState.Data.LoadingMore ->
            copy(featuredItems = featured, genres = shownGenres, selectedGenreId = selected, browseSections = sections)
    }
}
