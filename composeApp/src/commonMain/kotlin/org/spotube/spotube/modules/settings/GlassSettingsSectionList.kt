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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.ChevronRight
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.theme.millenniumActionPointer
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appPanelBrush

/**
 * Glass layout: how the settings sections are grouped, like a messenger's settings page. Phones leave Blacklist out
 * (it lives inside Playback there); the desktop sidebar shows it.
 */
internal val GlassSettingsGroups: List<List<SettingsTab>> = listOf(
    listOf(SettingsTab.Plugins),
    listOf(SettingsTab.Appearance, SettingsTab.Playback, SettingsTab.Blacklist, SettingsTab.LanguageRegion, SettingsTab.GroupJam),
    listOf(SettingsTab.Downloads, SettingsTab.Caching, SettingsTab.Backup, SettingsTab.Desktop),
    listOf(SettingsTab.Support, SettingsTab.About),
)

/** Glass layout: every section's icon sits on its own coloured tile. */
internal fun SettingsTab.glassTileColor(): Color = when (this) {
    SettingsTab.Plugins -> Color(0xFF34C759)
    SettingsTab.Appearance -> Color(0xFFAF52DE)
    SettingsTab.Playback -> Color(0xFFFF2D55)
    SettingsTab.Blacklist -> Color(0xFF8E8E93)
    SettingsTab.LanguageRegion -> Color(0xFF007AFF)
    SettingsTab.GroupJam -> Color(0xFFFF9500)
    SettingsTab.Downloads -> Color(0xFF32ADE6)
    SettingsTab.Backup -> Color(0xFF5AC8FA)
    SettingsTab.Caching -> Color(0xFF5856D6)
    SettingsTab.Desktop -> Color(0xFF30B0C7)
    SettingsTab.Support -> Color(0xFFFF3B30)
    SettingsTab.About -> Color(0xFF8E8E93)
}

/**
 * Glass layout version of [SettingsSectionList]: [header] (the profile) on top, then rounded groups of rows with a
 * coloured icon tile, the title and a chevron. Only sections in [tabs] are shown; empty groups disappear.
 */
@Composable
internal fun GlassSettingsSectionList(
    tabs: List<SettingsTab>,
    contentPadding: PaddingValues,
    onOpen: (SettingsTab) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val groups = glassGroupsOf(tabs)
    LazyColumn(modifier = modifier.fillMaxWidth().widthIn(max = 1280.dp), contentPadding = contentPadding) {
        item { header() }
        groups.forEach { group ->
            item {
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(appPanelBrush())
                ) {
                    group.forEachIndexed { index, tab ->
                        GlassSettingsRow(tab, showDivider = index < group.lastIndex, onClick = { onOpen(tab) })
                    }
                }
            }
        }
    }
}

internal fun glassGroupsOf(tabs: List<SettingsTab>): List<List<SettingsTab>> =
    GlassSettingsGroups.map { group -> group.filter { it in tabs } }.filter { it.isNotEmpty() }

/**
 * Glass layout, large screens: the settings dialog's sidebar as the same rounded groups with coloured tiles, compact
 * rows and the open section highlighted (no chevrons: the page opens beside it).
 */
@Composable
internal fun GlassSettingsSidebar(
    tabs: List<SettingsTab>,
    selectedTab: SettingsTab,
    onSelect: (SettingsTab) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
) {
    val groups = glassGroupsOf(tabs)
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 16.dp)) {
        item {
            Text(
                title,
                style = AppTheme.typography.titleLarge,
                color = AppTheme.colors.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp).padding(top = 4.dp, bottom = 4.dp)
            )
        }
        groups.forEach { group ->
            item {
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(appPanelBrush())) {
                    group.forEachIndexed { index, tab ->
                        GlassSettingsRow(
                            tab,
                            showDivider = index < group.lastIndex,
                            onClick = { onSelect(tab) },
                            selected = tab == selectedTab,
                            compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSettingsRow(
    tab: SettingsTab,
    showDivider: Boolean,
    onClick: () -> Unit,
    selected: Boolean = false,
    compact: Boolean = false,
) {
    val title = stringResource(tab.titleRes)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (selected) AppTheme.colors.primary.copy(alpha = 0.18f) else Color.Transparent)
            .millenniumActionPointer()
            .clickable(onClickLabel = title, role = Role.Button, onClick = onClick)
            .padding(start = if (compact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(if (compact) 26.dp else 30.dp).clip(RoundedCornerShape(if (compact) 7.dp else 8.dp))
                .background(tab.glassTileColor()),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (compact) 15.dp else 18.dp))
        }
        Column(Modifier.weight(1f).padding(start = if (compact) 10.dp else 14.dp)) {
            Row(Modifier.height(if (compact) 40.dp else 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = if (compact) AppTheme.typography.bodyMedium else AppTheme.typography.bodyLarge,
                    color = AppTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!compact) {
                    AppIcon(
                        imageVector = FeatherIcons.ChevronRight,
                        contentDescription = null,
                        tint = AppTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(end = 12.dp).size(18.dp)
                    )
                }
            }
            if (showDivider) Box(Modifier.fillMaxWidth().height(0.7.dp).background(AppTheme.colors.outlineVariant))
        }
    }
}
