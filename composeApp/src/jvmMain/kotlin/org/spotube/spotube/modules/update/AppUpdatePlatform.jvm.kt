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

    /** Set once an installer was started, so the exit hook doesn't start it a second time. */
    private val installerStarted = java.util.concurrent.atomic.AtomicBoolean(false)

    /** Restarts into the new version: quiet setup (no wizard), NOVA opens again when it's done. */
    actual suspend fun install(file: Path) {
        check(isWindows) { "In-app install is only supported on Windows" }
        startQuietSetup(file, relaunch = true)?.waitFor()
        exitProcess(0)
    }

    actual val installsOnExit: Boolean = isWindows

    /** Quiet setup without relaunch when NOVA quits (any way that ends the process normally), like Discord. */
    actual fun installOnExit(file: Path) {
        Runtime.getRuntime().addShutdownHook(Thread {
            runCatching { startQuietSetup(file, relaunch = false) }
        })
    }

    /**
     * electron-builder's NSIS setup: `/S` runs it without the wizard into the existing install folder, `--updated`
     * marks it as an update, `--force-run` opens NOVA afterwards. Started through the shell (`start`) so Windows can
     * still show its UAC prompt if the install folder needs elevation (a plain launch fails with error 740).
     */
    private fun startQuietSetup(file: Path, relaunch: Boolean): Process? {
        if (!installerStarted.compareAndSet(false, true)) return null
        val args = buildList {
            addAll(listOf("cmd", "/c", "start", "\"\"", file.toString(), "--updated", "/S"))
            if (relaunch) add("--force-run")
        }
        return ProcessBuilder(args).redirectErrorStream(true).start()
    }

    actual fun onDownloadStarted() = Unit // The desktop app keeps running with its window hidden or minimized.

    actual val detectsMeteredNetwork: Boolean = false

    actual fun isOnMeteredNetwork(): Boolean = false
}
