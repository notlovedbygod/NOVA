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

package org.spotube.spotube.modules.startup

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.core.zipline.PluginServiceScope
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginEntry
import org.spotube.spotube.modules.plugin.PluginManagerStates
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class StartupGateTest {
    private val spotify = PluginEntry(
        name = "Spotify", version = "1.1.2", apiVersion = "0.1.0", description = "", author = "",
        capabilities = emptyList(), abilities = listOf(PluginAbility.METADATA), cookieDomains = emptyList(),
        contact = "", repository = "", bugs = "", license = "")
    private val withMetadata = PluginManagerStates.Data(listOf(spotify), mapOf(PluginAbility.METADATA to spotify))
    private val withoutMetadata = PluginManagerStates.Data(emptyList(), emptyMap())

    private val service = object : PluginService {
        override val pluginId = "spotify"
        override val loggedInFlow: StateFlow<Boolean> = MutableStateFlow(false)
        override suspend fun start() = Unit
        override suspend fun stop() = Unit
        override suspend fun <T> use(block: suspend PluginServiceScope.() -> T): T = error("unused")
    }

    @Test
    fun notReadyWhilePluginsLoad() {
        assertFalse(isStartupReady(PluginManagerStates.Loading, null, loggedIn = false))
    }

    @Test
    fun readyWithoutAMetadataPlugin() {
        assertTrue(isStartupReady(withoutMetadata, null, loggedIn = false))
    }

    @Test
    fun waitsForTheSelectedPluginToStartAndSignIn() {
        assertFalse(isStartupReady(withMetadata, null, loggedIn = false))
        assertFalse(isStartupReady(withMetadata, service, loggedIn = false))
        assertTrue(isStartupReady(withMetadata, service, loggedIn = true))
    }

    private fun TestScope.gate(signals: MutableStateFlow<Boolean>) = StartupGate(signals, backgroundScope, 3.seconds)

    @Test
    fun opensAsSoonAsReady() = runTest {
        val signals = MutableStateFlow(false)
        val gate = gate(signals)
        runCurrent()
        assertFalse(gate.ready.value)
        advanceTimeBy(500)
        signals.value = true
        runCurrent()
        assertTrue(gate.ready.value)
    }

    @Test
    fun opensAfterTheTimeLimitWhenNeverSignedIn() = runTest {
        val gate = gate(MutableStateFlow(false))
        advanceTimeBy(2_900)
        runCurrent()
        assertFalse(gate.ready.value)
        advanceTimeBy(200)
        runCurrent()
        assertTrue(gate.ready.value)
    }

    @Test
    fun staysOpenWhenSignedOutLater() = runTest {
        val signals = MutableStateFlow(true)
        val gate = gate(signals)
        runCurrent()
        assertTrue(gate.ready.value)
        signals.value = false
        runCurrent()
        assertTrue(gate.ready.value)
    }
}
