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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseSection
import org.spotube.spotube.core.di.injectLogger
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.UserSettingsStore
import org.koin.core.component.KoinComponent

/** Where the Home rows come from: still loading, unavailable (no plugin / signed out / error) or loaded. */
enum class HomeSectionsSource { Loading, Unavailable, Loaded }

data class HomeSectionsUiState(
    val source: HomeSectionsSource = HomeSectionsSource.Loading,
    val shown: List<HomeSectionEntry> = emptyList(),
    val hidden: List<HomeSectionEntry> = emptyList(),
    val showCarousel: Boolean = true,
    val showGenres: Boolean = true,
    val showDevicesButton: Boolean = false,
    val showJamButton: Boolean = false,
    /** Whether anything differs from the plugin's default arrangement. */
    val customized: Boolean = false,
)

/** Settings → Appearance → Home screen: order, hide and bring back the rows of Home's first ("All") chip. */
class HomeSectionsViewModel(
    private val repository: HomeScreenRepository,
    private val settingsStore: UserSettingsStore,
) : ViewModel(), KoinComponent {
    private val logger by injectLogger<HomeSectionsViewModel>()

    private val sections = MutableStateFlow<List<MetadataBrowseSection>?>(null)
    private val sourceState = MutableStateFlow(HomeSectionsSource.Loading)

    /** Shown-row keys while a drag is in progress; committed to settings when the drag ends. */
    private val dragBuffer = MutableStateFlow<List<String>?>(null)

    val uiState: StateFlow<HomeSectionsUiState> =
        combine(sections, sourceState, settingsStore.userSettings, dragBuffer) { rows, source, settings, buffer ->
            val layout = homeSectionsLayout(rows.orEmpty(), settings.homeSectionOrder, settings.hiddenHomeSections)
            val shown = buffer?.let { keys ->
                val byKey = layout.shown.associateBy { it.key }
                keys.mapNotNull { byKey[it] }
            } ?: layout.shown
            HomeSectionsUiState(
                source = source,
                shown = shown,
                hidden = layout.hidden,
                showCarousel = settings.showHomeCarousel,
                showGenres = settings.showHomeGenres,
                showDevicesButton = settings.showHomeDevicesButton,
                showJamButton = settings.showHomeJamButton,
                customized = settings.homeSectionOrder.isNotEmpty() || settings.hiddenHomeSections.isNotEmpty() ||
                    !settings.showHomeCarousel || !settings.showHomeGenres ||
                    settings.showHomeDevicesButton || settings.showHomeJamButton,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeSectionsUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            sourceState.value = HomeSectionsSource.Loading
            runCatching {
                val homeGenreId = repository.genres()?.firstOrNull()?.id
                homeGenreId?.let { repository.list(it)?.items }
            }.onSuccess { rows ->
                sections.value = rows
                sourceState.value = if (rows.isNullOrEmpty()) HomeSectionsSource.Unavailable else HomeSectionsSource.Loaded
            }.onFailure { e ->
                logger.e(e) { "Failed to load Home sections" }
                sourceState.value = HomeSectionsSource.Unavailable
            }
        }
    }

    fun onMove(fromKey: String, toKey: String) {
        val keys = dragBuffer.value ?: uiState.value.shown.map { it.key }
        dragBuffer.value = moveHomeSection(keys, fromKey, toKey)
    }

    fun onDragStop() {
        val keys = dragBuffer.value ?: return
        // Hidden rows keep a place (at the end) so bringing one back doesn't reshuffle the others.
        update { copy(homeSectionOrder = (keys + hiddenHomeSections).distinct()) }
        dragBuffer.value = null
    }

    fun hide(key: String) = update {
        // The full current order is kept, so the row comes back at the same place.
        val order = arrangeHomeSections(sections.value.orEmpty(), homeSectionOrder, emptySet())
            .map { it.homeSectionKey() }.distinct()
        copy(homeSectionOrder = order, hiddenHomeSections = (hiddenHomeSections + key).distinct())
    }

    fun show(key: String) = update { copy(hiddenHomeSections = hiddenHomeSections - key) }

    fun setShowCarousel(show: Boolean) = update { copy(showHomeCarousel = show) }

    fun setShowGenres(show: Boolean) = update { copy(showHomeGenres = show) }

    fun setShowDevicesButton(show: Boolean) = update { copy(showHomeDevicesButton = show) }

    fun setShowJamButton(show: Boolean) = update { copy(showHomeJamButton = show) }

    fun reset() = update {
        copy(
            homeSectionOrder = emptyList(), hiddenHomeSections = emptyList(), showHomeCarousel = true, showHomeGenres = true,
            showHomeDevicesButton = false, showHomeJamButton = false)
    }

    private fun update(transform: UserSettings.() -> UserSettings) {
        viewModelScope.launch { settingsStore.updateSettings(settingsStore.userSettings.value.transform()) }
    }
}
