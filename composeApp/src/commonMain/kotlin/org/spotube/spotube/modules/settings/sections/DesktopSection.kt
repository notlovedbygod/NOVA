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
import spotube.composeapp.generated.resources.*
import org.spotube.spotube.modules.settings.SettingsViewModel
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.components.SwitchSettingCard
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxImportArrow2
import org.spotube.spotube.resources.iconsax.LineDiscord
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.composeunstyled.Text
import org.spotube.spotube.core.shortcuts.SHORTCUT_ROWS
import org.spotube.spotube.core.shortcuts.ShortcutAction
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.settings.components.SettingCardItem

internal fun LazyListScope.desktopSection(
    settings: UserSettings,
    settingsViewModel: SettingsViewModel,
    includeHeader: Boolean = true) {
    if (includeHeader) {
        settingsSectionHeader(Res.string.settings_section_desktop)
    }
    settingsSectionCard(
        items = listOf(
            {
                SwitchSettingCard(
                    title = stringResource(Res.string.settings_desktop_minimize_title),
                    subtitle = stringResource(Res.string.settings_desktop_minimize_subtitle),
                    icon = {
                        SettingsItemIcon(
                            Iconsax.IconsaxImportArrow2,
                            stringResource(Res.string.settings_desktop_minimize_title)
                        )
                    },
                    checked = settings.minimizeToTray,
                    onCheckedChange = { enabled ->
                        settingsViewModel.updateSettings {
                            copy(minimizeToTray = enabled)
                        }
                    }
                )
            },
            {
                SwitchSettingCard(
                    title = stringResource(Res.string.settings_desktop_discord_title),
                    subtitle = stringResource(Res.string.settings_desktop_discord_subtitle),
                    icon = {
                        SettingsItemIcon(
                            Iconsax.LineDiscord,
                            stringResource(Res.string.settings_desktop_discord_title)
                        )
                    },
                    checked = settings.discordRichPresence,
                    onCheckedChange = { enabled ->
                        settingsViewModel.updateSettings {
                            copy(discordRichPresence = enabled)
                        }
                    }
                )
            })
    )
    settingsSectionHeader(Res.string.settings_shortcuts_title)
    settingsSectionCard(
        items = SHORTCUT_ROWS.map { (action, bindings) ->
            {
                val space = stringResource(Res.string.shortcut_key_space)
                SettingCardItem(
                    title = stringResource(action.title),
                    trailingContent = {
                        Text(
                            text = bindings.joinToString("  /  ") { it.label(space) },
                            style = AppTheme.typography.labelMedium)
                    })
            }
        })
}

private val ShortcutAction.title: StringResource
    get() = when (this) {
        ShortcutAction.PlayPause -> Res.string.shortcut_play_pause
        ShortcutAction.Next -> Res.string.shortcut_next
        ShortcutAction.Previous -> Res.string.shortcut_previous
        ShortcutAction.SeekForward -> Res.string.shortcut_seek_forward
        ShortcutAction.SeekBackward -> Res.string.shortcut_seek_backward
        ShortcutAction.VolumeUp -> Res.string.shortcut_volume_up
        ShortcutAction.VolumeDown -> Res.string.shortcut_volume_down
        ShortcutAction.ToggleShuffle -> Res.string.shortcut_toggle_shuffle
        ShortcutAction.ToggleLoop -> Res.string.shortcut_toggle_loop
        ShortcutAction.OpenSettings -> Res.string.shortcut_open_settings
        ShortcutAction.OpenSearch -> Res.string.shortcut_open_search
        ShortcutAction.OpenHome -> Res.string.shortcut_open_home
        ShortcutAction.OpenLibrary -> Res.string.shortcut_open_library
        ShortcutAction.OpenLyrics -> Res.string.shortcut_open_lyrics
        ShortcutAction.Back -> Res.string.shortcut_back
    }
