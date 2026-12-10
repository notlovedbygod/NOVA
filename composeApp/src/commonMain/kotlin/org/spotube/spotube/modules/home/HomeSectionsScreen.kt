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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumCircularProgress
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.millennium.theme.millenniumSurface
import org.spotube.spotube.core.ui.component.ApplicationMainBar
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appPanelBrush
import org.spotube.spotube.modules.settings.components.SwitchSettingCard
import org.spotube.spotube.modules.settings.sections.SettingsSectionLabel
import org.spotube.spotube.modules.settings.sections.settingsSectionCard
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxDragHandle
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.home_sections_carousel
import spotube.composeapp.generated.resources.home_sections_header_buttons
import spotube.composeapp.generated.resources.home_sections_header_buttons_hint
import spotube.composeapp.generated.resources.devices_title
import spotube.composeapp.generated.resources.jam_screen_title
import spotube.composeapp.generated.resources.home_sections_genres
import spotube.composeapp.generated.resources.home_sections_hidden
import spotube.composeapp.generated.resources.home_sections_hide
import spotube.composeapp.generated.resources.home_sections_none_hidden
import spotube.composeapp.generated.resources.home_sections_reorder
import spotube.composeapp.generated.resources.home_sections_reset
import spotube.composeapp.generated.resources.home_sections_retry
import spotube.composeapp.generated.resources.home_sections_shown
import spotube.composeapp.generated.resources.home_sections_show
import spotube.composeapp.generated.resources.home_sections_unavailable
import spotube.composeapp.generated.resources.settings_home_sections_title

/** Settings → Appearance → Home screen. */
@Composable
fun HomeSectionsScreen(viewModel: HomeSectionsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        ApplicationMainBar(
            title = { Text(stringResource(Res.string.settings_home_sections_title)) },
            actions = {
                if (state.customized) {
                    MillenniumButton(onClick = viewModel::reset, style = MillenniumButtonStyle.Quiet) {
                        Text(stringResource(Res.string.home_sections_reset))
                    }
                }
            })
        HomeSectionsContent(
            state = state,
            modifier = Modifier.weight(1f),
            onMove = viewModel::onMove,
            onDragStop = viewModel::onDragStop,
            onHide = viewModel::hide,
            onShow = viewModel::show,
            onShowCarousel = viewModel::setShowCarousel,
            onShowGenres = viewModel::setShowGenres,
            onShowDevicesButton = viewModel::setShowDevicesButton,
            onShowJamButton = viewModel::setShowJamButton,
            onRetry = viewModel::load)
    }
}

@Composable
internal fun HomeSectionsContent(
    state: HomeSectionsUiState,
    modifier: Modifier = Modifier,
    onMove: (fromKey: String, toKey: String) -> Unit,
    onDragStop: () -> Unit,
    onHide: (String) -> Unit,
    onShow: (String) -> Unit,
    onShowCarousel: (Boolean) -> Unit,
    onShowGenres: (Boolean) -> Unit,
    onShowDevicesButton: (Boolean) -> Unit,
    onShowJamButton: (Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    val bottomInset = LocalAppShellBottomInset.current
    val listState = rememberLazyListState()
    // Only shown rows carry plain keys; headers and hidden rows have prefixed ones, which the view model ignores.
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        onMove(from.key.toString(), to.key.toString())
    }
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().align(Alignment.TopCenter),
            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp + bottomInset),
        ) {
            settingsSectionCard(
                items = listOf(
                    {
                        SwitchSettingCard(
                            title = stringResource(Res.string.home_sections_carousel),
                            checked = state.showCarousel,
                            onCheckedChange = onShowCarousel)
                    },
                    {
                        SwitchSettingCard(
                            title = stringResource(Res.string.home_sections_genres),
                            checked = state.showGenres,
                            onCheckedChange = onShowGenres)
                    },
                ))
            item(key = "header:buttons") { SettingsSectionLabel(Res.string.home_sections_header_buttons) }
            settingsSectionCard(
                items = listOf(
                    {
                        SwitchSettingCard(
                            title = stringResource(Res.string.devices_title),
                            subtitle = stringResource(Res.string.home_sections_header_buttons_hint),
                            checked = state.showDevicesButton,
                            onCheckedChange = onShowDevicesButton)
                    },
                    {
                        SwitchSettingCard(
                            title = stringResource(Res.string.jam_screen_title),
                            subtitle = stringResource(Res.string.home_sections_header_buttons_hint),
                            checked = state.showJamButton,
                            onCheckedChange = onShowJamButton)
                    },
                ))
            item(key = "header:shown") { SettingsSectionLabel(Res.string.home_sections_shown) }
            when (state.source) {
                HomeSectionsSource.Loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        MillenniumCircularProgress(size = 28.dp)
                    }
                }
                HomeSectionsSource.Unavailable -> item(key = "unavailable") {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(Res.string.home_sections_unavailable),
                            style = AppTheme.typography.bodyMedium.copy(color = AppTheme.colors.onSurfaceVariant))
                        MillenniumButton(onClick = onRetry, style = MillenniumButtonStyle.Secondary) {
                            Text(stringResource(Res.string.home_sections_retry))
                        }
                    }
                }
                HomeSectionsSource.Loaded -> {
                    items(state.shown, key = { it.key }) { entry ->
                        ReorderableItem(reorderState, key = entry.key) { isDragging ->
                            HomeSectionRow(
                                entry = entry,
                                reorderScope = this,
                                dragging = isDragging,
                                onDragStop = onDragStop,
                                action = stringResource(Res.string.home_sections_hide),
                                onAction = { onHide(entry.key) })
                        }
                    }
                    item(key = "header:hidden") { SettingsSectionLabel(Res.string.home_sections_hidden) }
                    if (state.hidden.isEmpty()) item(key = "hidden:none") {
                        Text(
                            stringResource(Res.string.home_sections_none_hidden),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            style = AppTheme.typography.bodyMedium.copy(color = AppTheme.colors.onSurfaceVariant))
                    }
                    items(state.hidden, key = { "hidden:${it.key}" }) { entry ->
                        HomeSectionRow(
                            entry = entry,
                            reorderScope = null,
                            dragging = false,
                            onDragStop = {},
                            action = stringResource(Res.string.home_sections_show),
                            onAction = { onShow(entry.key) },
                            dimmed = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionRow(
    entry: HomeSectionEntry,
    reorderScope: ReorderableCollectionItemScope?,
    dragging: Boolean,
    onDragStop: () -> Unit,
    action: String,
    onAction: () -> Unit,
    dimmed: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .millenniumSurface(
                background = appPanelBrush(),
                shape = AppTheme.shapes.medium,
                borderColor = if (dragging) AppTheme.colors.primary else MillenniumTheme.colors.border,
                borderWidth = 1.dp,
                shadowElevation = if (dragging) 8.dp else 0.dp)
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (reorderScope != null) {
            AppIcon(
                Iconsax.IconsaxDragHandle,
                contentDescription = stringResource(Res.string.home_sections_reorder),
                tint = AppTheme.colors.onSurfaceVariant,
                modifier = with(reorderScope) {
                    Modifier.size(32.dp).padding(4.dp).draggableHandle(onDragStopped = { onDragStop() })
                })
        }
        Text(
            entry.title,
            modifier = Modifier.weight(1f).padding(start = if (reorderScope == null) 8.dp else 0.dp)
                .alpha(if (dimmed) 0.6f else 1f),
            style = AppTheme.typography.bodyLarge.copy(color = AppTheme.colors.onSurface),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis)
        MillenniumButton(onClick = onAction, style = MillenniumButtonStyle.Quiet) { Text(action) }
    }
}
