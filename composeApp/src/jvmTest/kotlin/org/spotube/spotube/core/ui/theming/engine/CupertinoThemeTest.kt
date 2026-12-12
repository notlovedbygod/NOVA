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

import org.spotube.millennium.theme.MillenniumColorSchemes
import org.spotube.millennium.theme.MillenniumDarkThemeComponents
import org.spotube.millennium.theme.MillenniumPalette
import org.spotube.millennium.theme.resolve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class CupertinoThemeTest {
    private val theme = BuiltInThemes.loadCupertino("build/tmp/builtin-cache")

    private fun compile(params: Map<String, String>, dark: Boolean, compact: Boolean = false) = compileTheme(
        doc = theme.doc, assets = theme.assets, parameters = params, env = ThemeEnv(dark, compact),
        baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, dark),
        baseComponents = MillenniumDarkThemeComponents, parseProblems = theme.problems,
    )

    @Test
    fun everyAccentRadiusAndDensityCompilesWithoutWarningsInBothAppearances() {
        assertEquals(emptySet(), theme.problems)
        for (accent in listOf("pink", "blue", "indigo", "purple", "orange", "green", "teal"))
            for (radius in listOf("6", "12", "20"))
                for (density in listOf("compact", "comfortable", "spacious"))
                    for (material in listOf("solid", "glass"))
                    for (dark in listOf(true, false))
                        for (compact in listOf(true, false)) {
                            val params = mapOf("accent" to accent, "radius" to radius, "density" to density, "material" to material)
                            assertEquals(emptyList(), compile(params, dark, compact).problems, "$params dark=$dark compact=$compact")
                        }
    }

    @Test
    fun isSeparateFromNovaAndSelectable() {
        assertEquals(true, BuiltInThemes.isBuiltIn(BuiltInThemes.CUPERTINO_ID))
        val repo = ThemePackageRepository("build/tmp/cupertino-test-data", "build/tmp/builtin-cache")
        assertSame(repo.cupertino, repo.themeFor(BuiltInThemes.CUPERTINO_ID, emptyList()))
        assertSame(repo.nova, repo.themeFor(null, emptyList()))
        val nova = BuiltInThemes.loadNova("build/tmp/builtin-cache")
        val novaAccent = compileTheme(
            doc = nova.doc, assets = nova.assets, parameters = emptyMap(), env = ThemeEnv(true, true),
            baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, true),
            baseComponents = MillenniumDarkThemeComponents, parseProblems = nova.problems,
        ).colors.background
        assertEquals(false, novaAccent == compile(emptyMap(), dark = true, compact = true).colors.background)
    }

    @Test
    fun blurIsOnlyThereWithLiquidGlass() {
        // Solid (the default) must not ask for any blur: the shell then adds no haze layer at all.
        assertNull(compile(emptyMap(), dark = true).appGlass)
        assertNull(compile(mapOf("material" to "solid"), dark = false).appGlass)
        assertEquals(true, (compile(mapOf("material" to "glass"), dark = true).appGlass?.blurRadius?.value ?: 0f) > 0f)
        // Other built-in themes never blur.
        val nova = BuiltInThemes.loadNova("build/tmp/builtin-cache")
        assertNull(compileTheme(
            doc = nova.doc, assets = nova.assets, parameters = emptyMap(), env = ThemeEnv(true, true),
            baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, true),
            baseComponents = MillenniumDarkThemeComponents, parseProblems = nova.problems,
        ).appGlass)
    }

    @Test
    fun isFlatForPerformance() {
        assertEquals(false, compile(emptyMap(), dark = true).interaction.enabled)
    }
}
