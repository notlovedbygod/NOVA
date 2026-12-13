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

import org.spotube.spotube.core.ui.theming.engine.BuiltInThemes
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeSelectionTest {
    @Test
    fun noSelectionMeansTheNovaDefault() {
        assertEquals(BuiltInThemes.NOVA_ID, normalizeSelectedThemeId(null, listOf("mine")))
    }

    @Test
    fun removedLegacyAndUnknownSelectionsMeanNova() {
        val gone = listOf(
            BuiltInThemes.MILLENNIUM_ID, BuiltInThemes.MODERN_ID,
            "builtin:blue", "builtin:orange", "builtin:lime", "gone-theme", "")
        for (id in gone) assertEquals(BuiltInThemes.NOVA_ID, normalizeSelectedThemeId(id, listOf("mine")), "'$id'")
    }

    @Test
    fun knownSelectionsAreKept() {
        assertEquals(BuiltInThemes.NOVA_ID, normalizeSelectedThemeId(BuiltInThemes.NOVA_ID, emptyList()))
        assertEquals(BuiltInThemes.GLASS_ID, normalizeSelectedThemeId(BuiltInThemes.GLASS_ID, emptyList()))
        assertEquals("mine", normalizeSelectedThemeId("mine", listOf("mine", "other")))
    }
}
