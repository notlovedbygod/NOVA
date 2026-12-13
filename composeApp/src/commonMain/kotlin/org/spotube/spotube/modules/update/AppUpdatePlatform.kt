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

/** What a platform can do with an app update. */
internal expect object AppUpdatePlatform {
    /**
     * Release asset this platform downloads and installs itself (as named by the release workflow), or null to
     * open the release page instead (iOS, macOS, Linux).
     */
    val assetName: String?

    /** The release's checksum file that lists [assetName]. */
    val checksumsName: String?

    /**
     * Hands a downloaded, checksum-verified file to the system installer. Android shows its install confirmation;
     * Windows starts the setup and quits NOVA so it can replace the files. Throws when that can't start.
     */
    suspend fun install(file: Path)

    /**
     * Called when a download starts so it can go on while NOVA is in the background. Android starts a foreground
     * service (progress notification, cancel, "tap to install"); elsewhere the process keeps running anyway.
     */
    fun onDownloadStarted()

    /** Whether a downloaded update can be installed quietly when NOVA quits ([installOnExit]). */
    val installsOnExit: Boolean

    /** Arranges for [file] to be installed quietly when NOVA quits. Only called where [installsOnExit]. */
    fun installOnExit(file: Path)

    /** Whether this platform can tell a metered (mobile) connection apart; only then is "Wi-Fi only" offered. */
    val detectsMeteredNetwork: Boolean

    /** The active connection is metered (mobile data, hotspot). False where it can't be told. */
    fun isOnMeteredNetwork(): Boolean
}

/**
 * The update dialog is hidden only while a download the user sent to the background is running; it comes back on its
 * own once that download ends (install, failure or cancel). Pure, so it is unit-testable.
 */
internal fun isAppUpdateDialogShown(
    update: AvailableAppUpdate?,
    state: AppUpdateInstallState,
    sentToBackground: Boolean): Boolean =
    update != null &&
        !(sentToBackground && (state is AppUpdateInstallState.Downloading || state is AppUpdateInstallState.Ready))

/** The parts of a release a platform needs, picked from the GitHub release JSON. Pure, so it is unit-testable. */
internal data class UpdateDownload(val asset: GitHubReleaseAsset, val checksums: GitHubReleaseAsset)

internal object AppUpdateAssets {
    fun pick(release: GitHubRelease, assetName: String?, checksumsName: String?): UpdateDownload? {
        if (assetName == null || checksumsName == null) return null
        val asset = release.assets.firstOrNull { it.name == assetName } ?: return null
        val checksums = release.assets.firstOrNull { it.name == checksumsName } ?: return null
        return UpdateDownload(asset, checksums)
    }

    /** Reads the SHA-256 for [fileName] from `sha256sum`-style text ("<hex>  <name>", optional `*` before the name). */
    fun checksumFor(sums: String, fileName: String): String? = sums.lineSequence()
        .map { it.trim() }
        .mapNotNull { line ->
            val hash = line.substringBefore(' ', "")
            val name = line.substringAfter(' ', "").trim().removePrefix("*")
            if (name == fileName && hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                hash.lowercase()
            } else null
        }
        .firstOrNull()
}

/**
 * Whether the automatic path downloads an update by itself. On a metered connection with "Wi-Fi only" on, it doesn't:
 * the update dialog offers it instead, and the user's own tap on Update always downloads. Pure, so it is unit-testable.
 */
internal fun shouldDownloadInBackground(autoDownload: Boolean, installsInApp: Boolean, wifiOnly: Boolean, metered: Boolean) =
    autoDownload && installsInApp && !(wifiOnly && metered)
