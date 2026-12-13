/*
 * Copyright (C) 2026 NOVA contributors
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

package org.spotube.spotube.core.ui.theming.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.spotube.millennium.theme.MillenniumColorSchemes
import org.spotube.millennium.theme.MillenniumDarkThemeComponents
import org.spotube.millennium.theme.MillenniumPalette
import org.spotube.millennium.theme.resolve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class NovaThemeTest {
    private val theme = BuiltInThemes.loadNova("build/tmp/builtin-cache")

    private fun compile(params: Map<String, String>, dark: Boolean, compact: Boolean = false) = compileTheme(
        doc = theme.doc, assets = theme.assets, parameters = params, env = ThemeEnv(dark, compact),
        baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, dark),
        baseComponents = MillenniumDarkThemeComponents, parseProblems = theme.problems,
    )

    @Test
    fun everyAccentRadiusAndDensityCompilesWithoutWarningsInBothAppearances() {
        assertEquals(emptySet(), theme.problems)
        for (accent in listOf("aurora", "ember", "lagoon", "bloom", "sky"))
            for (radius in listOf("4", "12", "20"))
                for (density in listOf("compact", "comfortable", "spacious"))
                    for (dark in listOf(true, false))
                        for (compact in listOf(true, false)) {
                            val params = mapOf("accent" to accent, "radius" to radius, "density" to density)
                            // A typo in any property name, Millennium or in-house slot, shows up as a problem.
                            assertEquals(emptyList(), compile(params, dark, compact).problems, "$params dark=$dark compact=$compact")
                        }
    }

    @Test
    fun accentDrivesTheAccentToken() {
        val aurora = compile(mapOf("accent" to "aurora"), dark = true).colors.accent
        val ember = compile(mapOf("accent" to "ember"), dark = true).colors.accent
        assertEquals(false, aurora == ember)
    }

    @Test
    fun isFlatForPerformance() {
        val compiled = compile(emptyMap(), dark = true)
        assertEquals(false, compiled.interaction.enabled)
    }

    @Test
    fun novaIsTheDefaultSelection() {
        assertEquals(BuiltInThemes.NOVA_ID, BuiltInThemes.DEFAULT_ID)
        assertEquals(true, BuiltInThemes.isBuiltIn(BuiltInThemes.NOVA_ID))
        val repo = ThemePackageRepository("build/tmp/nova-test-data", "build/tmp/builtin-cache")
        assertSame(repo.nova, repo.themeFor(null, emptyList()))
        assertSame(repo.nova, repo.themeFor(BuiltInThemes.NOVA_ID, emptyList()))
        // The removed Millennium and Modern looks, legacy palette ids and missing installed themes all fall back to NOVA.
        for (gone in listOf(BuiltInThemes.MODERN_ID, BuiltInThemes.MILLENNIUM_ID, "builtin:blue", "not-installed")) {
            assertSame(repo.nova, repo.themeFor(gone, emptyList()), gone)
        }
    }

    @Test
    fun deepMergeOverridesLeavesAndKeepsSiblings() {
        val base = Json.parseToJsonElement("""{"a":{"x":1,"y":{"z":2}},"b":3}""").jsonObject
        val over = Json.parseToJsonElement("""{"a":{"y":{"z":5,"w":6}},"c":7}""").jsonObject
        val merged = deepMerge(base, over)
        assertEquals(JsonPrimitive(1), merged["a"]!!.jsonObject["x"])
        assertEquals(JsonObject(mapOf("z" to JsonPrimitive(5), "w" to JsonPrimitive(6))), merged["a"]!!.jsonObject["y"])
        assertEquals(JsonPrimitive(3), merged["b"])
        assertEquals(JsonPrimitive(7), merged["c"])
    }
}
