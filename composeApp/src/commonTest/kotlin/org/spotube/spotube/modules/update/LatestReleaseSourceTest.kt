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

package org.spotube.spotube.modules.update

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LatestReleaseSourceTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val repo = "https://github.com/owner/NOVA"

    private fun source(version: String) =
        """{"name":"NOVA","apps":[{"name":"NOVA","versions":[{"version":"$version","size":1}]}],"news":[]}"""

    @Test
    fun rebuildsTheLatestReleaseWithFixedAssetLinks() {
        val release = assertNotNull(LatestReleaseSource.parse(json, source("1.0.5"), repo, listOf("app.apk", "SUMS.txt")))
        assertEquals("v1.0.5", release.tagName)
        assertEquals("$repo/releases/tag/v1.0.5", release.htmlUrl)
        assertEquals(
            listOf("$repo/releases/download/v1.0.5/app.apk", "$repo/releases/download/v1.0.5/SUMS.txt"),
            release.assets.map { it.downloadUrl })
        val picked = assertNotNull(AppUpdateAssets.pick(release, "app.apk", "SUMS.txt"))
        assertEquals("app.apk", picked.asset.name)
    }

    @Test
    fun isOfferedOverAnOlderInstall() {
        val release = assertNotNull(LatestReleaseSource.parse(json, source("1.0.5"), repo, emptyList()))
        val current = assertNotNull(AppReleaseSelector.parseTag("1.0.3"))
        assertEquals("v1.0.5", AppReleaseSelector.select(current, listOf(release), null)?.tagName)
    }

    @Test
    fun ignoresSourcesWithoutAUsableVersion() {
        assertNull(LatestReleaseSource.parse(json, source("not-a-version"), repo, emptyList()))
        assertNull(LatestReleaseSource.parse(json, """{"apps":[]}""", repo, emptyList()))
    }
}
