/*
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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.PluginManagerStates
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Whether the app can show its screens: the plugin list is loaded and either no metadata plugin is selected, or the
 * selected one is running and signed in (its saved session restored, the token renewed if it was about to expire).
 */
internal fun isStartupReady(state: PluginManagerStates, service: PluginService?, loggedIn: Boolean): Boolean {
    if (state !is PluginManagerStates.Data) return false
    if (state.selectedPlugins[PluginAbility.METADATA] == null) return true
    return service != null && loggedIn
}

/**
 * Holds the launch screen until [signals] first says ready, at most [timeout]: with no saved sign-in the plugin never
 * reports one, and the app must not wait forever. Once ready it stays ready for the life of the process, so coming
 * back from the background never shows the launch screen again.
 */
class StartupGate(signals: Flow<Boolean>, scope: CoroutineScope, timeout: Duration = DEFAULT_TIMEOUT) {
    val ready: StateFlow<Boolean> = flow {
        withTimeoutOrNull(timeout) { signals.first { it } }
        emit(true)
    }.stateIn(scope, SharingStarted.Eagerly, false)

    companion object {
        val DEFAULT_TIMEOUT = 3.seconds

        @OptIn(ExperimentalCoroutinesApi::class)
        fun signals(pluginManager: PluginManager): Flow<Boolean> {
            val service = pluginManager.selectedMetadataPlugin
            val loggedIn = service.flatMapLatest { it?.loggedInFlow ?: flowOf(false) }
            return combine(pluginManager.state, service, loggedIn, ::isStartupReady)
        }
    }
}
