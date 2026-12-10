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

import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseGenre
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseSection
import org.spotube.spotube.modules.settings.UserSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class HomeSectionLayoutTest {
    private fun section(id: String?, title: String = "Row $id") =
        MetadataBrowseSection(title = title, items = emptyList(), moreLink = id?.let { "spotify:section:$it" })

    private val a = section("a")
    private val b = section("b")
    private val c = section("c")
    private val plain = section(null, title = "No link")

    private fun List<MetadataBrowseSection>.keys() = map { it.homeSectionKey() }

    @Test
    fun keyIsTheMoreLinkOrTheTitle() {
        assertEquals("spotify:section:a", a.homeSectionKey())
        assertEquals("title:No link", plain.homeSectionKey())
        assertEquals("title:Blank", MetadataBrowseSection("Blank", items = emptyList(), moreLink = " ").homeSectionKey())
    }

    @Test
    fun emptySettingsKeepThePluginOrder() {
        val sections = listOf(a, b, c)
        assertSame(sections, arrangeHomeSections(sections, emptyList(), emptyList()))
    }

    @Test
    fun savedOrderComesFirstAndNewRowsFollow() {
        val arranged = arrangeHomeSections(listOf(a, b, c, plain), listOf(c.homeSectionKey(), a.homeSectionKey()), emptyList())
        assertEquals(listOf(c, a, b, plain).keys(), arranged.keys())
    }

    @Test
    fun hiddenRowsAreDroppedAndUnknownKeysIgnored() {
        val arranged = arrangeHomeSections(
            listOf(a, b, c), listOf("spotify:section:gone", b.homeSectionKey()), listOf(a.homeSectionKey(), "gone"))
        assertEquals(listOf(b, c).keys(), arranged.keys())
    }

    @Test
    fun settingsPageListsShownAndHidden() {
        val layout = homeSectionsLayout(listOf(a, b, c, a), listOf(c.homeSectionKey()), listOf(b.homeSectionKey()))
        assertEquals(listOf("spotify:section:c", "spotify:section:a"), layout.shown.map { it.key })
        assertEquals(listOf(HomeSectionEntry("spotify:section:b", "Row b")), layout.hidden)
    }

    @Test
    fun moveReordersByKey() {
        val keys = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), moveHomeSection(keys, "a", "c"))
        assertEquals(listOf("d", "a", "b", "c"), moveHomeSection(keys, "d", "a"))
        assertEquals(keys, moveHomeSection(keys, "a", "header:hidden"))
        assertEquals(keys, moveHomeSection(keys, "a", "a"))
    }

    @Test
    fun homeStateAppliesSettingsToTheFirstChipOnly() {
        val genres = listOf(MetadataBrowseGenre("home", "All"), MetadataBrowseGenre("music", "Music"))
        val state = HomeScreenState.Data.Loaded(
            featuredItems = emptyList(),
            genres = genres,
            selectedGenreId = "music",
            browseSections = mapOf("home" to listOf(a, b, c), "music" to listOf(a, b)),
            paginationStrategies = emptyMap())
        val settings = UserSettings(
            homeSectionOrder = listOf(c.homeSectionKey()), hiddenHomeSections = listOf(b.homeSectionKey()))
        val arranged = state.arrangedFor(settings) as HomeScreenState.Data.Loaded
        assertEquals(listOf(c, a).keys(), arranged.browseSections.getValue("home")!!.keys())
        assertEquals(listOf(a, b).keys(), arranged.browseSections.getValue("music")!!.keys())
        assertEquals("music", arranged.selectedGenreId)

        val noChips = state.arrangedFor(settings.copy(showHomeGenres = false)) as HomeScreenState.Data.Loaded
        assertEquals(emptyList(), noChips.genres)
        assertEquals("home", noChips.selectedGenreId)
    }
}
