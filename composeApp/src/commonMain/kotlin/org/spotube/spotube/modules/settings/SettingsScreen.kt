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

package org.spotube.spotube.modules.settings


import com.composeunstyled.currentWindowWidthBreakpoint
import org.spotube.millennium.adaptive.WindowBreakpoints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import com.composeunstyled.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.PlatformType
import org.spotube.spotube.getPlatform
import org.spotube.spotube.core.discovery.rememberLocalNetworkPermissionRequester
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.ApplicationMainBar
import spotube.composeapp.generated.resources.*
import org.spotube.spotube.modules.settings.sections.appearanceSection
import org.spotube.spotube.modules.settings.sections.cacheSection
import org.spotube.spotube.modules.settings.sections.desktopSection
import org.spotube.spotube.modules.settings.sections.downloadsSection
import org.spotube.spotube.modules.settings.sections.jamSection
import org.spotube.spotube.modules.settings.sections.languageRegionSection
import org.spotube.spotube.modules.settings.sections.playbackSection
import org.spotube.spotube.modules.settings.sections.pluginsSection
import org.spotube.spotube.modules.settings.sections.supportSection
import org.spotube.spotube.modules.settings.sections.updatesSection
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import compose.icons.FeatherIcons
import compose.icons.feathericons.ChevronRight
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.isGlassLayout
import org.spotube.spotube.modules.profile.ProfileHero
import org.spotube.spotube.modules.profile.ProfileSheetHost
import org.spotube.spotube.modules.profile.ProfileViewModel
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.modules.settings.sections.SettingsItemIcon
import org.spotube.spotube.modules.settings.sections.settingsSectionCard
import org.spotube.spotube.resources.iconsax.ArrowLeft3
import org.spotube.spotube.resources.iconsax.Iconsax

/**
 * Minimum width of the settings content area required to show the settings as an
 * overlay dialog instead of a full-screen destination.
 */
private val SettingsDialogMinWidth = 720.dp

/**
 * On large screens settings is presented as a modal overlay so it does not sit next to
 * the main navigation sidebar. On smaller screens it stays a full-screen destination.
 */
@Composable
fun SettingsScreen(settingsViewModel: SettingsViewModel) {
    val navigatorCommands: NavigationCommands = koinInject()

    Box(modifier = Modifier.fillMaxSize()) {
        if (currentWindowWidthBreakpoint() isAtLeast WindowBreakpoints.Expanded) {
            SettingsDialog(
                settingsViewModel = settingsViewModel,
                onDismiss = { navigatorCommands.pop(Routes.Settings) })
        } else {
            CompactSettingsScreen(settingsViewModel = settingsViewModel)
        }
    }
}

/** Sections shown on the phone's settings list. Blacklist stays inside Playback there, as before. */
internal val CompactTabs = SettingsTab.entries.filter { it != SettingsTab.Blacklist }

/** Tabs that open their own existing screen instead of an in-place section page. */
private fun SettingsTab.route(): Routes? = when (this) {
    SettingsTab.Plugins -> Routes.Plugins
    SettingsTab.GroupJam -> Routes.JamSettings
    else -> null
}

/**
 * Phone settings: a short list of sections; tapping one opens it as its own page (or its own screen for Plugins and
 * Group Jam). Back from a section returns to the list.
 */
@Composable
private fun CompactSettingsScreen(settingsViewModel: SettingsViewModel) {
    val navigatorCommands = koinInject<NavigationCommands>()
    val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val shellBottomInset = LocalAppShellBottomInset.current
    val requestLocalNetworkPermission = rememberLocalNetworkPermissionRequester()
    val contentPadding = remember(shellBottomInset) {
        PaddingValues(top = 16.dp, bottom = 16.dp + shellBottomInset)
    }
    val isDesktopPlatform = remember {
        getPlatform().type.let { it == PlatformType.Windows || it == PlatformType.Linux || it == PlatformType.MacOS }
    }
    val tabs = remember(isDesktopPlatform) { CompactTabs.filter { it != SettingsTab.Desktop || isDesktopPlatform } }
    var openTabName by rememberSaveable { mutableStateOf<String?>(null) }
    val openTab = tabs.firstOrNull { it.name == openTabName }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = openTab != null,
        onBackCompleted = { openTabName = null })

    Column(modifier = Modifier.fillMaxSize()) {
        ApplicationMainBar(
            title = {
                if (openTab == null) {
                    Text(stringResource(Res.string.settings_screen_title))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MillenniumIconButton(
                            onClick = { openTabName = null },
                            style = MillenniumIconButtonStyle.Quiet) {
                            AppIcon(
                                imageVector = Iconsax.ArrowLeft3,
                                contentDescription = stringResource(Res.string.common_back))
                        }
                        Text(stringResource(openTab.titleRes))
                    }
                }
            },
            backButton = false)
        val onOpen: (SettingsTab) -> Unit = { tab -> tab.route()?.let(navigatorCommands::navigateTo) ?: run { openTabName = tab.name } }
        if (openTab == null && isGlassLayout) {
            val profileViewModel = koinViewModel<ProfileViewModel>()
            val profile by profileViewModel.uiState.collectAsStateWithLifecycle()
            GlassSettingsSectionList(
                tabs = tabs,
                contentPadding = contentPadding,
                onOpen = onOpen,
                modifier = Modifier.weight(1f),
                header = { ProfileHero(profile, onClick = profileViewModel::openSheet) })
            ProfileSheetHost(profile, profileViewModel, onAddService = { navigatorCommands.navigateTo(Routes.Plugins) })
        } else if (openTab == null) {
            SettingsSectionList(
                tabs = tabs,
                contentPadding = contentPadding,
                onOpen = onOpen,
                modifier = Modifier.weight(1f))
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                SettingsTabContent(
                    tab = openTab,
                    settings = settingsState,
                    settingsViewModel = settingsViewModel,
                    navigatorCommands = navigatorCommands,
                    requestLocalNetworkPermission = requestLocalNetworkPermission,
                    contentPadding = contentPadding)
            }
        }
    }
}

/** The phone's list of settings sections: icon, title, one-line summary and a chevron per row. */
@Composable
internal fun SettingsSectionList(
    tabs: List<SettingsTab>,
    contentPadding: PaddingValues,
    onOpen: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().widthIn(max = 1280.dp),
        contentPadding = contentPadding) {
        settingsSectionCard(
            items = tabs.map { tab ->
                {
                    SettingCardItem(
                        title = stringResource(tab.titleRes),
                        subtitle = stringResource(tab.subtitleRes),
                        icon = { SettingsItemIcon(tab.icon, stringResource(tab.titleRes)) },
                        trailingContent = {
                            AppIcon(
                                imageVector = FeatherIcons.ChevronRight,
                                contentDescription = stringResource(tab.titleRes),
                                tint = AppTheme.colors.onSurfaceVariant)
                        },
                        onClick = { onOpen(tab) })
                }
            })
    }
}
