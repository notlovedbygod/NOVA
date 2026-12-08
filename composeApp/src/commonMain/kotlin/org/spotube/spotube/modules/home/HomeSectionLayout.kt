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

import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseSection

/**
 * The stable identity of a Home row, used for the user's order and hidden list. The Spotify plugin puts the section
 * URI (`spotify:section:...`) in [MetadataBrowseSection.moreLink]; plugins without one fall back to the title.
 */
internal fun MetadataBrowseSection.homeSectionKey(): String =
    moreLink?.takeIf { it.isNotBlank() } ?: "title:$title"

/**
 * Applies the user's arrangement: rows whose key is in [order] come first, in that order; rows the user never placed
 * follow in the plugin's order (so rows a plugin adds later show up at the end); rows in [hidden] are dropped.
 */
internal fun arrangeHomeSections(
    sections: List<MetadataBrowseSection>,
    order: List<String>,
    hidden: Collection<String>,
): List<MetadataBrowseSection> {
    if (order.isEmpty() && hidden.isEmpty()) return sections
    val hiddenKeys = hidden.toSet()
    val rank = order.withIndex().associate { (index, key) -> key to index }
    val visible = sections.filterNot { it.homeSectionKey() in hiddenKeys }
    val (placed, unplaced) = visible.partition { it.homeSectionKey() in rank }
    return placed.sortedBy { rank.getValue(it.homeSectionKey()) } + unplaced
}

/** One row as the Home sections settings page lists it. */
data class HomeSectionEntry(val key: String, val title: String)

data class HomeSectionsLayout(val shown: List<HomeSectionEntry>, val hidden: List<HomeSectionEntry>)

/** The settings page's two lists: shown rows in Home order, hidden ones in the plugin's order. Duplicate keys appear once. */
internal fun homeSectionsLayout(
    sections: List<MetadataBrowseSection>,
    order: List<String>,
    hidden: Collection<String>,
): HomeSectionsLayout {
    val unique = sections.distinctBy { it.homeSectionKey() }
    val hiddenKeys = hidden.toSet()
    fun MetadataBrowseSection.entry() = HomeSectionEntry(homeSectionKey(), title)
    return HomeSectionsLayout(
        shown = arrangeHomeSections(unique, order, hiddenKeys).map { it.entry() },
        hidden = unique.filter { it.homeSectionKey() in hiddenKeys }.map { it.entry() },
    )
}

/** [keys] with the row [fromKey] moved to where [toKey] is; unchanged when either key is missing. */
internal fun moveHomeSection(keys: List<String>, fromKey: String, toKey: String): List<String> {
    val from = keys.indexOf(fromKey)
    val to = keys.indexOf(toKey)
    if (from < 0 || to < 0 || from == to) return keys
    return keys.toMutableList().apply { add(to, removeAt(from)) }
}
