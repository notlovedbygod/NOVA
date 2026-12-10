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

package org.spotube.spotube.modules.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.Path
import org.spotube.spotube.core.webview.WebViewController
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginAuthState
import org.spotube.spotube.modules.plugin.PluginEntry
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.PluginManagerStates
import org.spotube.spotube.modules.plugin.authStateFlow

/** One installed music service (metadata plugin) in the profile sheet. */
data class ProfileService(val plugin: PluginEntry, val logoPath: Path?, val isActive: Boolean)

data class ProfileUiState(
    val account: ProfileAccount? = null,
    /** Name of the active service, null when none is selected. */
    val activeServiceName: String? = null,
    val services: List<ProfileService> = emptyList(),
    /** The active service has accounts: show Log in / Log out. */
    val canSignIn: Boolean = false,
    val isSignedIn: Boolean = false,
    val isAuthBusy: Boolean = false,
    val isSheetOpen: Boolean = false)

internal fun profileUiState(
    account: ProfileAccount?,
    plugins: List<PluginEntry>,
    active: PluginEntry?,
    auth: PluginAuthState,
    isAuthBusy: Boolean,
    isSheetOpen: Boolean,
    logoPath: (String) -> Path?,
): ProfileUiState = ProfileUiState(
    account = account.takeIf { auth.isLoggedIn },
    activeServiceName = active?.name,
    services = plugins.map { ProfileService(it, logoPath(it.id), isActive = it.id == active?.id) },
    canSignIn = active != null && auth.requiresAuth,
    isSignedIn = auth.requiresAuth && auth.isLoggedIn,
    isAuthBusy = isAuthBusy,
    isSheetOpen = isSheetOpen)

/** The Home header's account button and its profile sheet: who is signed in, and which service NOVA uses. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val pluginManager: PluginManager,
    private val webViewController: WebViewController,
    currentAccount: CurrentAccount,
) : ViewModel() {
    private val authBusy = MutableStateFlow(false)
    private val sheetOpen = MutableStateFlow(false)

    private val activePlugin = combine(pluginManager.state, pluginManager.metadataPlugins) { state, plugins ->
        (state as? PluginManagerStates.Data)?.selectedPlugins?.get(PluginAbility.METADATA) to plugins
    }

    private val authState = pluginManager.selectedMetadataPlugin
        .flatMapLatest { it?.authStateFlow() ?: flowOf(PluginAuthState()) }

    val uiState: StateFlow<ProfileUiState> = combine(
        currentAccount.account, activePlugin, authState, authBusy, sheetOpen,
    ) { account, (active, plugins), auth, busy, open ->
        profileUiState(account, plugins, active, auth, busy, open, pluginManager::logoPath)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun openSheet() = sheetOpen.update { true }

    fun closeSheet() = sheetOpen.update { false }

    fun selectService(plugin: PluginEntry) {
        if (uiState.value.services.any { it.isActive && it.plugin.id == plugin.id }) return
        pluginManager.setSelectedPlugin(PluginAbility.METADATA, plugin)
    }

    fun signIn() = runAuth { pluginManager.selectedMetadataPlugin.value?.use { coreAPI.login() } }

    fun signOut() {
        val pluginId = (pluginManager.state.value as? PluginManagerStates.Data)
            ?.selectedPlugins?.get(PluginAbility.METADATA)?.id
        runAuth {
            pluginManager.selectedMetadataPlugin.value?.use { coreAPI.logout() }
            webViewController.clearData(pluginId)
        }
    }

    /** Runs a sign-in/out in the plugin manager's scope (it outlives this sheet); one at a time. */
    private fun runAuth(block: suspend () -> Unit) {
        if (!authBusy.compareAndSet(expect = false, update = true)) return
        val task = pluginManager.launchTask { runCatching { block() } }
        viewModelScope.launch {
            try {
                task.join()
            } finally {
                authBusy.value = false
            }
        }
    }
}
