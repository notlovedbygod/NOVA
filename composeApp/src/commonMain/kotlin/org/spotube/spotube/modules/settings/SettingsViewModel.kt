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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.spotube.spotube.AppBuildInfo
import org.spotube.spotube.PlatformType
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.getPlatform
import org.spotube.spotube.modules.update.AppUpdateCheckState
import org.spotube.spotube.modules.update.AppUpdateService

interface SettingsProvider {
    val settingsState: StateFlow<UserSettings?>
}

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val paths: Paths,
    private val appUpdateService: AppUpdateService
) : ViewModel(), SettingsProvider {
    override val settingsState = repository.userSettings

    /** What Settings → About shows: version, build number and platform. */
    val appVersion = AppVersionInfo(
        version = AppBuildInfo.VERSION,
        build = AppBuildInfo.BUILD_NUMBER.toString(),
        platform = when (getPlatform().type) {
            PlatformType.Android -> "Android"
            PlatformType.IOS -> "iOS"
            PlatformType.Windows -> "Windows"
            PlatformType.Linux -> "Linux"
            PlatformType.MacOS -> "macOS"
            PlatformType.Unknown -> "—"
        })

    val appUpdateCheck: StateFlow<AppUpdateCheckState> = appUpdateService.checkState

    /** Manual check; a newer release opens the app-wide update dialog. */
    fun checkForAppUpdates() = appUpdateService.checkNow()

    fun downloadFolderPath(settings: UserSettings): String = settings.downloadFolderPath(paths)

    fun updateSettings(transform: UserSettings.() -> UserSettings) {
        viewModelScope.launch {
            // Get current state, apply transform, and save
            val currentSettings = settingsState.value ?: return@launch
            val newSettings = currentSettings.transform()
            repository.updateSettings(newSettings)
        }
    }
}

data class AppVersionInfo(val version: String, val build: String, val platform: String)
