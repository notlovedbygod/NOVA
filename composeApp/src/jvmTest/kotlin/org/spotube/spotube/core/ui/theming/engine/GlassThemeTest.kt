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

class GlassThemeTest {
    private val theme = BuiltInThemes.loadGlass("build/tmp/builtin-cache")

    private fun compile(params: Map<String, String>, dark: Boolean, compact: Boolean = false) = compileTheme(
        doc = theme.doc, assets = theme.assets, parameters = params, env = ThemeEnv(dark, compact),
        baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, dark),
        baseComponents = MillenniumDarkThemeComponents, parseProblems = theme.problems,
    )

    @Test
    fun everyAccentRadiusAndDensityCompilesWithoutWarningsInBothAppearances() {
        assertEquals(emptySet(), theme.problems)
        for (accent in listOf("blue", "violet", "pink", "orange", "green", "teal"))
            for (radius in listOf("8", "14", "22"))
                for (density in listOf("compact", "comfortable", "spacious"))
                    for (blur in listOf("blur", "solid"))
                    for (dark in listOf(true, false))
                        for (compact in listOf(true, false)) {
                            val params = mapOf("accent" to accent, "radius" to radius, "density" to density, "blur" to blur)
                            assertEquals(emptyList(), compile(params, dark, compact).problems, "$params dark=$dark compact=$compact")
                        }
    }

    @Test
    fun isSeparateFromNovaAndSelectable() {
        assertEquals(true, BuiltInThemes.isBuiltIn(BuiltInThemes.GLASS_ID))
        val repo = ThemePackageRepository("build/tmp/glass-test-data", "build/tmp/builtin-cache")
        assertSame(repo.glass, repo.themeFor(BuiltInThemes.GLASS_ID, emptyList()))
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
    fun asksForTheGlassLayoutAndBlursOnlyWhenBlurred() {
        val blurred = compile(emptyMap(), dark = true)
        assertEquals(AppLayout.Glass, blurred.appLayout)
        assertEquals(true, blurred.appGlass?.blurs)
        // "Solid" keeps the capsules (the tint becomes a plain fill) but must not ask for any blur.
        val solid = compile(mapOf("blur" to "solid"), dark = false)
        assertEquals(AppLayout.Glass, solid.appLayout)
        assertEquals(false, solid.appGlass?.blurs)
        assertEquals(true, (solid.appGlass?.tint?.alpha ?: 0f) > 0.9f)
        // Other built-in themes keep the classic layout and never blur.
        val nova = BuiltInThemes.loadNova("build/tmp/builtin-cache")
        val novaCompiled = compileTheme(
            doc = nova.doc, assets = nova.assets, parameters = emptyMap(), env = ThemeEnv(true, true),
            baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, true),
            baseComponents = MillenniumDarkThemeComponents, parseProblems = nova.problems,
        )
        assertNull(novaCompiled.appGlass)
        assertEquals(AppLayout.Classic, novaCompiled.appLayout)
    }

    @Test
    fun unknownLayoutIsReportedAndFallsBackToClassic() {
        val doc = """{"schema":"1.6.0","id":"x","name":"X","version":"1.0.0","author":"a","tokens":{"app":{"layout":"tiles"}}}"""
        val loaded = requireNotNull(loadTheme(ThemePackage(doc, emptyMap()), "build/tmp/builtin-cache", mutableSetOf()))
        val compiled = compileTheme(
            doc = loaded.doc, assets = loaded.assets, parameters = emptyMap(), env = ThemeEnv(false, true),
            baseColors = MillenniumColorSchemes().resolve(MillenniumPalette.Blue, false),
            baseComponents = MillenniumDarkThemeComponents, parseProblems = loaded.problems,
        )
        assertEquals(AppLayout.Classic, compiled.appLayout)
        assertEquals(true, compiled.problems.any { "tokens.app.layout" in it })
    }

    @Test
    fun isFlatForPerformance() {
        assertEquals(false, compile(emptyMap(), dark = true).interaction.enabled)
    }
}
