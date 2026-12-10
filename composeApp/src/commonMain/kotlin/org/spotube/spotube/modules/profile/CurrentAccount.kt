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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import org.koin.core.component.KoinComponent
import org.spotube.plugin_interfaces.plugin_apis.metadata.user.MetadataUser
import org.spotube.spotube.core.di.injectLogger
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.modules.plugin.PluginManager

/** The signed-in account of the active music service, as the app shows it. */
data class ProfileAccount(val name: String, val avatarUrl: String?)

/** Display name, else username; null when the service gives neither. The avatar is its largest picture. */
internal fun MetadataUser.toProfileAccount(): ProfileAccount? {
    val name = displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: username.trim().takeIf { it.isNotEmpty() }
        ?: return null
    return ProfileAccount(name, thumbnails.maxByOrNull { it.width.toLong() * it.height }?.url)
}

/**
 * The account signed in to the selected metadata service, or null when signed out, when no service is selected
 * or when the service can't say. Asked once per sign-in, not polled.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CurrentAccount(private val pluginManager: PluginManager, scope: CoroutineScope) : KoinComponent {
    private val logger by injectLogger<CurrentAccount>()

    val account: StateFlow<ProfileAccount?> = pluginManager.selectedMetadataPlugin
        .flatMapLatest { service ->
            service?.loggedInFlow?.mapLatest { loggedIn -> if (loggedIn) load(service) else null } ?: flowOf(null)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private suspend fun load(service: PluginService): ProfileAccount? = try {
        pluginManager.withScope { service.use { metadataUserAPI.getUser("") } }?.toProfileAccount()
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        logger.w(e) { "Could not read the signed-in account" }
        null
    }
}
