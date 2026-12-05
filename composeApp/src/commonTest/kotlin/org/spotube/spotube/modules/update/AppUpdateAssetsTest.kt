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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppUpdateAssetsTest {
    private val apk = GitHubReleaseAsset("NOVA-android-release.apk", 50_000_000, "https://example.invalid/apk")
    private val sums = GitHubReleaseAsset("SHA256SUMS-android.txt", 120, "https://example.invalid/sums")
    private val release = GitHubRelease(tagName = "v1.0.2", assets = listOf(sums, apk))

    @Test
    fun picksAssetAndChecksums() {
        assertEquals(
            UpdateDownload(apk, sums),
            AppUpdateAssets.pick(release, "NOVA-android-release.apk", "SHA256SUMS-android.txt"))
    }

    @Test
    fun noDownloadWhenPlatformHasNoAssetOrReleaseLacksOne() {
        assertNull(AppUpdateAssets.pick(release, null, null))
        assertNull(AppUpdateAssets.pick(release, "NOVA-windows-x86_64-setup.exe", "SHA256SUMS-windows.txt"))
        assertNull(AppUpdateAssets.pick(release.copy(assets = listOf(apk)), apk.name, sums.name))
    }

    @Test
    fun readsChecksumForFile() {
        val hash = "A".repeat(64)
        val text = """
            ${"0".repeat(64)}  NOVA-android-debug.apk
            $hash *NOVA-android-release.apk
        """.trimIndent()
        assertEquals("a".repeat(64), AppUpdateAssets.checksumFor(text, "NOVA-android-release.apk"))
    }

    @Test
    fun rejectsMissingOrMalformedChecksum() {
        assertNull(AppUpdateAssets.checksumFor("abc  NOVA-android-release.apk", "NOVA-android-release.apk"))
        assertNull(AppUpdateAssets.checksumFor("${"g".repeat(64)}  NOVA-android-release.apk", "NOVA-android-release.apk"))
        assertNull(AppUpdateAssets.checksumFor("${"0".repeat(64)}  other.apk", "NOVA-android-release.apk"))
        // A name that only ends with the asked one must not match.
        assertNull(AppUpdateAssets.checksumFor("${"0".repeat(64)}  x-NOVA-android-release.apk", "NOVA-android-release.apk"))
    }
}
