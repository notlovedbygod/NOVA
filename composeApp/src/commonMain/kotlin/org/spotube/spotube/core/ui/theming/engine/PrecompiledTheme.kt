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

package org.spotube.spotube.core.ui.theming.engine

import org.spotube.spotube.modules.settings.UserSettings
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import org.spotube.millennium.theme.MillenniumColorSchemes
import org.spotube.millennium.theme.MillenniumDarkThemeComponents
import org.spotube.millennium.theme.MillenniumLightThemeComponents
import org.spotube.millennium.theme.MillenniumPalette
import org.spotube.millennium.theme.MillenniumThemeComponents
import org.spotube.millennium.theme.resolve
import org.spotube.spotube.core.ui.theming.compactModalBottomSheetTheme
import org.spotube.spotube.modules.settings.UserSettingsSource

/** The app's own tweaks on top of Millennium's stock components for one appearance. */
internal fun appBaseComponents(dark: Boolean): MillenniumThemeComponents =
    (if (dark) MillenniumDarkThemeComponents else MillenniumLightThemeComponents).let { base ->
        base.copy(
            topAppBarTheme = org.spotube.millennium.composables.MillenniumTopAppBarTheme(
                properties = base.topAppBarTheme.properties.copy(separatorColor = androidx.compose.ui.graphics.Color.Transparent)
            ),
            modalBottomSheetTheme = compactModalBottomSheetTheme(),
        )
    }

/**
 * A theme compiled once, for both appearances, when the selection (theme or palette) changes, never during
 * composition. [SpotubeTheme] only picks the right half.
 *
 * Themes that read live context (`ctx.player.*`, `ctx.env.compact`) report [needsLiveContext] and are re-evaluated by
 * `SpotubeTheme` when that context changes; every other theme never recompiles until it is replaced. Per-row
 * `ctx.item.*` variants are compiled on demand and cached ([forItem]).
 */
@Immutable
class PrecompiledTheme internal constructor(
    val loaded: LoadedTheme?,
    val palette: MillenniumPalette,
    /** The user's parameter values this was compiled with (by parameter name). */
    val parameters: Map<String, String>,
    private val light: CompiledTheme,
    private val dark: CompiledTheme,
) {
    val needsLiveContext: Boolean get() = loaded?.usesLiveContext == true
    /** The phone layout the theme asks for (the same in light and dark). */
    val layout: AppLayout get() = light.appLayout
    val usesItemContext: Boolean get() = loaded?.usesItemContext == true

    fun forAppearance(isDark: Boolean): CompiledTheme = if (isDark) dark else light

    /** Compiles with live facts (`ctx.*`); only used by themes that [needsLiveContext] or [usesItemContext]. */
    fun compileWith(isDark: Boolean, compact: Boolean, live: Map<String, Any?>, item: Map<String, Any?> = emptyMap()): CompiledTheme =
        compile(loaded, palette, parameters, isDark, ThemeEnv(isDark, compact, if (item.isEmpty()) live else live + ("item" to item)))

    private val itemCache = LinkedHashMap<Pair<Boolean, Map<String, Any?>>, CompiledTheme>()

    /** Per-row variant for `ctx.item.*`, memoized: rows with the same facts share one compiled theme. */
    fun forItem(isDark: Boolean, item: Map<String, Any?>, live: Map<String, Any?>, compact: Boolean): CompiledTheme {
        val key = isDark to (item + live + ("compact" to compact))
        itemCache.remove(key)?.let { cached ->
            // Re-insertion moves the entry to the newest position, keeping this map LRU-ordered.
            itemCache[key] = cached
            return cached
        }
        val compiled = compileWith(isDark, compact, live, item)
        itemCache[key] = compiled
        if (itemCache.size > 24) itemCache.remove(itemCache.keys.first())
        return compiled
    }

    companion object {
        private fun compile(loaded: LoadedTheme?, palette: MillenniumPalette, parameters: Map<String, String>, isDark: Boolean, env: ThemeEnv) = compileTheme(
            doc = loaded?.doc,
            assets = loaded?.assets ?: ThemeAssets.Empty,
            parameters = parameters,
            env = env,
            baseColors = MillenniumColorSchemes().resolve(palette, isDark),
            baseComponents = appBaseComponents(isDark),
            parseProblems = loaded?.problems.orEmpty(),
        )

        /** Compiles [loaded] (or the plain Millennium look for null) for [palette], light and dark. */
        fun create(loaded: LoadedTheme?, palette: MillenniumPalette, parameters: Map<String, String> = emptyMap()): PrecompiledTheme =
            PrecompiledTheme(
                loaded, palette, parameters,
                light = compile(loaded, palette, parameters, false, ThemeEnv(dark = false, compact = false)),
                dark = compile(loaded, palette, parameters, true, ThemeEnv(dark = true, compact = false)),
            )
    }
}

/** The stored `"<themeId>.<name>"` values of one theme, by parameter name. */
fun parametersFor(themeId: String?, all: Map<String, String>): Map<String, String> {
    if (themeId == null) return emptyMap()
    val prefix = "$themeId."
    return all.filterKeys { it.startsWith(prefix) }.mapKeys { it.key.removePrefix(prefix) }
}

/**
 * Owns the application of the selected theme: compiles it when the selection (theme id, palette or the installed
 * set) changes, off the main thread, and publishes the result. Nothing is compiled per recomposition or per screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ThemeRuntime(settings: UserSettingsSource, themes: ThemePackageRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** What decides the compiled result; anything else in settings is ignored (and never recompiles). */
    private data class Selection(val id: String?, val palette: MillenniumPalette, val parameters: Map<String, String>)

    /**
     * Compiled up front from the saved selection, so the first frame isn't the bare Millennium look (an installed
     * selection shows NOVA until the themes folder has been scanned, then switches). The flow below reuses it for an
     * unchanged selection instead of compiling the same theme a second time at start.
     */
    private val initial: PrecompiledTheme = selectionOf(settings.userSettings.value).let { selection ->
        PrecompiledTheme.create(themes.themeFor(selection.id, emptyList()), selection.palette, selection.parameters)
    }

    val precompiled: StateFlow<PrecompiledTheme> = combine(
        settings.userSettings.map(::selectionOf).distinctUntilChanged(),
        themes.installed,
    ) { selection, installed -> Pair(themes.themeFor(selection.id, installed), selection) }
        .distinctUntilChanged { a, b -> a.first === b.first && a.second == b.second }
        .mapLatest { (loaded, selection) ->
            if (loaded === initial.loaded && selection.palette == initial.palette && selection.parameters == initial.parameters) initial
            else PrecompiledTheme.create(loaded, selection.palette, selection.parameters)
        }
        .stateIn(scope, SharingStarted.Eagerly, initial)

    private companion object {
        fun selectionOf(settings: UserSettings): Selection {
            // A fresh install (no selection) and removed built-in looks (Millennium, Modern) show the default theme,
            // whose parameters are stored under its own id.
            val paramsId = settings.selectedThemeId
                ?.takeUnless { id -> id.startsWith("builtin:") && !BuiltInThemes.isBuiltIn(id) }
                ?: BuiltInThemes.DEFAULT_ID
            return Selection(settings.selectedThemeId, settings.palette, parametersFor(paramsId, settings.themeParameters))
        }
    }
}
