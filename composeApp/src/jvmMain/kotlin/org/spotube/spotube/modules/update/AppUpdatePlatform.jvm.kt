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
import kotlin.system.exitProcess

internal actual object AppUpdatePlatform {
    private val isWindows = System.getProperty("os.name").orEmpty().lowercase().startsWith("windows")

    // Only Windows ships an installer in the releases; macOS and Linux get the release page.
    actual val assetName: String? = if (isWindows) "NOVA-windows-x86_64-setup.exe" else null
    actual val checksumsName: String? = if (isWindows) "SHA256SUMS-windows.txt" else null

    /**
     * Starts the setup through the shell (`start`), so Windows shows its UAC prompt when the installer needs
     * elevation (a plain ProcessBuilder launch fails with error 740), then quits so the files can be replaced.
     */
    actual suspend fun install(file: Path) {
        check(isWindows) { "In-app install is only supported on Windows" }
        ProcessBuilder("cmd", "/c", "start", "\"\"", file.toString())
            .redirectErrorStream(true)
            .start()
            .waitFor()
        exitProcess(0)
    }

    actual fun onDownloadStarted() = Unit // The desktop app keeps running with its window hidden or minimized.
}
