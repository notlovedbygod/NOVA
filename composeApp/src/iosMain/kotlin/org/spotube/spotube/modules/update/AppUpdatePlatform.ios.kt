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

package org.spotube.spotube.modules.update

import okio.Path

/** iOS apps can't install other builds of themselves: updates come through AltStore / SideStore sources. */
internal actual object AppUpdatePlatform {
    actual val assetName: String? = null
    actual val checksumsName: String? = null

    actual suspend fun install(file: Path) {
        throw UnsupportedOperationException("iOS updates come from AltStore / SideStore")
    }

    actual val installsOnExit: Boolean = false

    actual fun installOnExit(file: Path) = Unit

    actual fun onDownloadStarted() = Unit // iOS never downloads updates in the app.

    actual val detectsMeteredNetwork: Boolean = false

    actual fun isOnMeteredNetwork(): Boolean = false
}
