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

import kotlin.test.Test
import kotlin.test.assertEquals

class BundledPluginActionTest {
    private fun spotify(
        version: String = "1.1.0",
        capabilities: List<PluginCapability> = listOf(
            PluginCapability.NETWORK_REQUESTS, PluginCapability.PERSISTENT_STORAGE, PluginCapability.WEBVIEW),
        cookieDomains: List<String> = listOf("spotify.com"),
    ) = PluginEntry(
        name = "Spotify", version = version, apiVersion = "0.1.0", description = "", author = "Sonic Liberation",
        capabilities = capabilities, abilities = listOf(PluginAbility.METADATA), cookieDomains = cookieDomains,
        contact = "", repository = "", bugs = "", license = "AGPL-3.0-or-later")

    @Test
    fun freshInstallInstallsAndSelectsForMetadata() {
        assertEquals(
            BundledPluginAction.Install(selectForMetadata = true),
            decideBundledPluginAction(spotify(), installed = null, seededVersion = null, metadataProviderSelected = false))
    }

    @Test
    fun neverOverridesAnExistingMetadataChoice() {
        assertEquals(
            BundledPluginAction.Install(selectForMetadata = false),
            decideBundledPluginAction(spotify(), installed = null, seededVersion = null, metadataProviderSelected = true))
    }

    @Test
    fun aPluginTheUserRemovedIsNotReinstalled() {
        assertEquals(
            BundledPluginAction.Skip,
            decideBundledPluginAction(spotify(), installed = null, seededVersion = "1.1.0", metadataProviderSelected = false))
    }

    @Test
    fun sameOrNewerInstalledCopyIsLeftAlone() {
        assertEquals(BundledPluginAction.Skip, decideBundledPluginAction(spotify(), spotify(), "1.1.0", true))
        assertEquals(BundledPluginAction.Skip, decideBundledPluginAction(spotify(), spotify("1.2.0"), "1.1.0", true))
    }

    @Test
    fun olderInstalledCopyIsUpgradedWhenPermissionsDoNotGrow() {
        assertEquals(BundledPluginAction.Upgrade, decideBundledPluginAction(spotify("1.2.0"), spotify("1.1.0"), "1.1.0", true))
    }

    @Test
    fun upgradeThatAddsPermissionsIsNotAppliedSilently() {
        val wider = spotify("1.2.0", cookieDomains = listOf("spotify.com", "*.spotify.com"))
        assertEquals(BundledPluginAction.Skip, decideBundledPluginAction(wider, spotify("1.1.0"), "1.1.0", true))
        val moreCaps = spotify("1.2.0", capabilities = PluginCapability.entries.toList())
        assertEquals(BundledPluginAction.Skip, decideBundledPluginAction(moreCaps, spotify("1.1.0"), "1.1.0", true))
    }

    @Test
    fun unparsableVersionsAreSkipped() {
        assertEquals(BundledPluginAction.Skip, decideBundledPluginAction(spotify("dev"), spotify("1.0.0"), null, true))
    }

    @Test
    fun onlyTheDefaultBundledPluginIsSelected() {
        assertEquals(
            BundledPluginAction.Install(selectForMetadata = false),
            decideBundledPluginAction(
                spotify(), installed = null, seededVersion = null, metadataProviderSelected = false,
                defaultForMetadata = false))
    }
}
