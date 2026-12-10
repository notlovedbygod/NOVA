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

package org.spotube.spotube.modules.plugin

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import net.swiftzer.semver.SemVer
import org.spotube.spotube.core.db.Database
import org.spotube.spotube.core.di.injectLogger
import org.koin.core.component.KoinComponent
import spotube.composeapp.generated.resources.Res

/**
 * A third-party Zipline plugin that ships inside the app package (as a reviewed `.smplug` resource) and is
 * installed through the normal [PluginManager] path on first launch, so it behaves exactly like a plugin the user
 * installed: visible in plugin management, removable, updatable.
 */
data class BundledPlugin(
    /** Compose resource path of the archive, e.g. `files/plugins/spotify.smplug`. */
    val resourcePath: String,
    /** May become the metadata service on a fresh install; only one bundled plugin should say so. */
    val defaultForMetadata: Boolean = false,
)

/** Plugins NOVA ships with. Their source, version and local patches are recorded in PLUGIN_INTEGRATION.md. */
val BUNDLED_PLUGINS = listOf(
    // First: on a fresh install it becomes the active metadata service. The others are only installed, ready to
    // pick (and sign in to) from the Profile.
    BundledPlugin(resourcePath = "files/plugins/spotify.smplug", defaultForMetadata = true),
    BundledPlugin(resourcePath = "files/plugins/youtube-music.smplug"),
    BundledPlugin(resourcePath = "files/plugins/soundcloud.smplug"),
)

/** What to do with one bundled plugin at start-up. */
sealed interface BundledPluginAction {
    /** Not installed and never seeded: install it; [selectForMetadata] when no metadata provider is chosen yet. */
    data class Install(val selectForMetadata: Boolean) : BundledPluginAction

    /** Installed, older than the bundled build, and the bundled build asks for no new permissions. */
    data object Upgrade : BundledPluginAction

    /** Nothing to do: already current, newer, removed by the user, or the update needs a permission review. */
    data object Skip : BundledPluginAction
}

/**
 * Pure decision for one bundled plugin. [seededVersion] is the version NOVA last installed or recorded for this
 * plugin id (null if never), [installed] the user's current copy (null if not installed). A plugin the user removed
 * after it was seeded is never reinstalled, and an update that adds capabilities or cookie domains is not applied
 * silently: the user gets it through the regular plugin update flow, which shows a permission review.
 */
fun decideBundledPluginAction(
    bundled: PluginEntry,
    installed: PluginEntry?,
    seededVersion: String?,
    metadataProviderSelected: Boolean,
    defaultForMetadata: Boolean = true,
): BundledPluginAction {
    if (installed == null) {
        if (seededVersion != null) return BundledPluginAction.Skip
        return BundledPluginAction.Install(
            selectForMetadata = defaultForMetadata && !metadataProviderSelected &&
                PluginAbility.METADATA in bundled.abilities)
    }
    val bundledVersion = bundled.version.toSemVerOrNull() ?: return BundledPluginAction.Skip
    val installedVersion = installed.version.toSemVerOrNull() ?: return BundledPluginAction.Skip
    if (bundledVersion <= installedVersion) return BundledPluginAction.Skip
    if (!bundled.permissionChangesSince(installed).isEmpty) return BundledPluginAction.Skip
    return BundledPluginAction.Upgrade
}

private fun String.toSemVerOrNull(): SemVer? = runCatching { SemVer.parse(this) }.getOrNull()

/**
 * Seeds [BUNDLED_PLUGINS] once the plugin state has loaded. Created at Koin start; failures are logged and never
 * block the app (the user can still install plugins manually).
 */
class BundledPluginInstaller(
    private val pluginManager: PluginManager,
    private val database: Database,
    private val readResource: suspend (String) -> ByteArray = { Res.readBytes(it) },
) : KoinComponent {
    private val logger by injectLogger<BundledPluginInstaller>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch { seedAll() }
    }

    suspend fun seedAll() {
        for (bundled in BUNDLED_PLUGINS) {
            try {
                seed(bundled)
            } catch (e: Exception) {
                logger.e(e) { "Could not seed bundled plugin ${bundled.resourcePath}" }
            }
        }
    }

    private suspend fun seed(bundled: BundledPlugin) {
        val state = pluginManager.state.filterIsInstance<PluginManagerStates.Data>().first()
        val bytes = readResource(bundled.resourcePath)
        val entry = pluginManager.readPluginEntry(bytes)
        val seeded = readSeeded()
        val action = decideBundledPluginAction(
            bundled = entry,
            installed = state.plugins.firstOrNull { it.id == entry.id },
            seededVersion = seeded[entry.id],
            metadataProviderSelected = PluginAbility.METADATA in state.selectedPlugins,
            defaultForMetadata = bundled.defaultForMetadata,
        )
        logger.i { "Bundled plugin ${entry.name} ${entry.version}: $action" }
        when (action) {
            is BundledPluginAction.Install -> {
                pluginManager.addPluginFromByteArray(bytes)
                if (action.selectForMetadata) pluginManager.selectInstalledPlugin(PluginAbility.METADATA, entry.id)
            }
            BundledPluginAction.Upgrade -> pluginManager.addPluginFromByteArray(bytes, allowReplacingInstalled = true)
            BundledPluginAction.Skip -> Unit
        }
        if (action != BundledPluginAction.Skip || state.plugins.any { it.id == entry.id }) {
            writeSeeded(seeded + (entry.id to entry.version))
        }
    }

    /**
     * True when the installed copy of [pluginId] is the build NOVA shipped ([version] is what NOVA seeded). Such a
     * copy is updated only with NOVA itself: the plugin's own update check points at its upstream releases, which
     * lack NOVA's patches. A copy the user installed from elsewhere (another version) updates normally.
     */
    suspend fun isNovaBuild(pluginId: String, version: String): Boolean = readSeeded()[pluginId] == version

    private suspend fun readSeeded(): Map<String, String> {
        val raw = database.settingsDataStore.data.first()[SEEDED_KEY] ?: return emptyMap()
        return runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    private suspend fun writeSeeded(value: Map<String, String>) {
        database.settingsDataStore.edit { it[SEEDED_KEY] = Json.encodeToString(value) }
    }

    private companion object {
        val SEEDED_KEY = stringPreferencesKey("nova_bundled_plugins_seeded")
    }
}
