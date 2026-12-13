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

package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.modules.update.AppUpdateCheckState
import org.spotube.spotube.resources.iconsax.IconsaxInformation
import org.spotube.spotube.resources.iconsax.IconsaxRefreshRight
import org.spotube.spotube.modules.settings.SettingsViewModel
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.components.SwitchSettingCard
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxRefreshArrow2
import org.jetbrains.compose.resources.stringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.settings_about_check_available
import spotube.composeapp.generated.resources.settings_about_check_checking
import spotube.composeapp.generated.resources.settings_about_check_failed
import spotube.composeapp.generated.resources.settings_about_check_idle
import spotube.composeapp.generated.resources.settings_about_check_title
import spotube.composeapp.generated.resources.settings_about_check_up_to_date
import spotube.composeapp.generated.resources.settings_about_version_subtitle
import spotube.composeapp.generated.resources.settings_about_version_title
import spotube.composeapp.generated.resources.settings_section_updates
import spotube.composeapp.generated.resources.settings_updates_auto_check_subtitle
import spotube.composeapp.generated.resources.settings_updates_auto_check_title
import spotube.composeapp.generated.resources.settings_auto_download_updates_subtitle
import spotube.composeapp.generated.resources.settings_auto_download_updates_title
import spotube.composeapp.generated.resources.settings_update_wifi_only_subtitle
import spotube.composeapp.generated.resources.settings_update_wifi_only_title
import org.spotube.spotube.modules.update.AppUpdatePlatform
import androidx.compose.runtime.Composable
import org.spotube.spotube.resources.iconsax.IconsaxImportArrow2

internal fun LazyListScope.updatesSection(
    settings: UserSettings,
    settingsViewModel: SettingsViewModel,
    includeHeader: Boolean = true) {
    if (includeHeader) {
        settingsSectionHeader(Res.string.settings_section_updates)
    }
    settingsSectionCard(
        items = listOfNotNull<@Composable () -> Unit>({
            val info = settingsViewModel.appVersion
            SettingCardItem(
                title = stringResource(Res.string.settings_about_version_title),
                subtitle = stringResource(Res.string.settings_about_version_subtitle, info.version, info.build, info.platform),
                icon = {
                    SettingsItemIcon(Iconsax.IconsaxInformation, stringResource(Res.string.settings_about_version_title))
                })
        }, {
            val check by settingsViewModel.appUpdateCheck.collectAsStateWithLifecycle()
            val state = check
            SettingCardItem(
                enabled = state != AppUpdateCheckState.Checking,
                title = stringResource(Res.string.settings_about_check_title),
                subtitle = when (state) {
                    AppUpdateCheckState.Idle -> stringResource(Res.string.settings_about_check_idle)
                    AppUpdateCheckState.Checking -> stringResource(Res.string.settings_about_check_checking)
                    AppUpdateCheckState.UpToDate -> stringResource(Res.string.settings_about_check_up_to_date)
                    is AppUpdateCheckState.Available -> stringResource(Res.string.settings_about_check_available, state.tag)
                    AppUpdateCheckState.Failed -> stringResource(Res.string.settings_about_check_failed)
                },
                icon = {
                    SettingsItemIcon(Iconsax.IconsaxRefreshRight, stringResource(Res.string.settings_about_check_title))
                },
                onClick = settingsViewModel::checkForAppUpdates)
        }, {
            SwitchSettingCard(
                title = stringResource(Res.string.settings_updates_auto_check_title),
                subtitle = stringResource(Res.string.settings_updates_auto_check_subtitle),
                icon = {
                    SettingsItemIcon(
                        Iconsax.IconsaxRefreshArrow2,
                        stringResource(Res.string.settings_updates_auto_check_title)
                    )
                },
                checked = settings.autoCheckForUpdates,
                onCheckedChange = { enabled ->
                    settingsViewModel.updateSettings {
                        copy(autoCheckForUpdates = enabled)
                    }
                }
            )
        }, if (AppUpdatePlatform.assetName == null) null else ({
            SwitchSettingCard(
                title = stringResource(Res.string.settings_auto_download_updates_title),
                subtitle = stringResource(Res.string.settings_auto_download_updates_subtitle),
                icon = {
                    SettingsItemIcon(
                        Iconsax.IconsaxImportArrow2,
                        stringResource(Res.string.settings_auto_download_updates_title))
                },
                checked = settings.autoDownloadUpdates,
                onCheckedChange = { enabled ->
                    settingsViewModel.updateSettings { copy(autoDownloadUpdates = enabled) }
                })
        }), if (!AppUpdatePlatform.detectsMeteredNetwork || !settings.autoDownloadUpdates) null else ({
            SwitchSettingCard(
                title = stringResource(Res.string.settings_update_wifi_only_title),
                subtitle = stringResource(Res.string.settings_update_wifi_only_subtitle),
                icon = {
                    SettingsItemIcon(
                        Iconsax.IconsaxImportArrow2,
                        stringResource(Res.string.settings_update_wifi_only_title))
                },
                checked = settings.updateOnWifiOnly,
                onCheckedChange = { enabled ->
                    settingsViewModel.updateSettings { copy(updateOnWifiOnly = enabled) }
                })
        }))
    )
}

