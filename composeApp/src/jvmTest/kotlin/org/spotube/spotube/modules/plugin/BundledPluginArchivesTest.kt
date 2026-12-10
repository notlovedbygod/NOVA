package org.spotube.spotube.modules.plugin

import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every archive in [BUNDLED_PLUGINS] is a metadata plugin whose API this app accepts; only Spotify is the default. */
class BundledPluginArchivesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val resources = File("src/commonMain/composeResources")

    @Test
    fun bundledArchivesAreCompatibleMetadataPlugins() {
        val (appMajor, appMinor) = PLUGIN_API_VERSION.split('.').map(String::toInt)
        for (bundled in BUNDLED_PLUGINS) {
            val entry = ZipFile(File(resources, bundled.resourcePath)).use { zip ->
                json.decodeFromString<PluginEntry>(zip.getInputStream(zip.getEntry("plugin.json")).reader().readText())
            }
            val (major, minor) = entry.apiVersion.split('.').map(String::toInt)
            assertEquals(appMajor, major, "${entry.name}: API ${entry.apiVersion}")
            assertTrue(minor <= appMinor, "${entry.name}: API ${entry.apiVersion} is newer than $PLUGIN_API_VERSION")
            assertTrue(PluginAbility.METADATA in entry.abilities, "${entry.name} is not a metadata plugin")
        }
        assertEquals(listOf("files/plugins/spotify.smplug"), BUNDLED_PLUGINS.filter { it.defaultForMetadata }.map { it.resourcePath })
    }
}
