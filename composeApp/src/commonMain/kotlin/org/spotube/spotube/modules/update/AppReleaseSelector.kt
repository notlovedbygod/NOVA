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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import net.swiftzer.semver.SemVer

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    val draft: Boolean = false,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GitHubReleaseAsset> = emptyList())

@Serializable
internal data class GitHubReleaseAsset(
    val name: String,
    val size: Long = 0,
    @SerialName("browser_download_url") val downloadUrl: String)

/**
 * Picks the release to offer from GitHub's release list using full SemVer 2.0.0 precedence
 * (pre-release identifiers compared field by field, build metadata ignored).
 *
 * Stable installs are only offered stable releases. Pre-release installs (e.g. `6.0.0-beta.1`)
 * are also offered newer pre-releases, which `releases/latest` would never return.
 */
internal object AppReleaseSelector {
    /** Parses a release tag such as `v6.0.0`, `V6.0.0-beta.2` or `6.0.0+build.7`; null if not SemVer. */
    fun parseTag(tag: String): SemVer? {
        val trimmed = tag.trim()
        val withoutPrefix = if (trimmed.startsWith('v') || trimmed.startsWith('V')) trimmed.drop(1) else trimmed
        return SemVer.parseOrNull(withoutPrefix)
    }

    fun select(currentVersion: SemVer, releases: List<GitHubRelease>, ignoredTag: String?): GitHubRelease? {
        val ignoredVersion = ignoredTag?.let(::parseTag)
        val includePreReleases = currentVersion.preRelease != null

        return releases.asSequence()
            .filterNot { it.draft }
            .mapNotNull { release -> parseTag(release.tagName)?.let { release to it } }
            .filter { (_, version) -> includePreReleases || version.preRelease == null }
            .maxWithOrNull(compareBy { it.second })
            ?.takeIf { (_, version) -> version > currentVersion }
            ?.takeIf { (_, version) -> ignoredVersion == null || version.compareTo(ignoredVersion) != 0 }
            ?.first
    }
}

/**
 * Fallback when the GitHub API can't be asked (its unauthenticated limit is 60 requests an hour per IP, and a mobile
 * carrier puts thousands of phones behind one IP): every NOVA release ships `altstore-source.json`, a github.com
 * download that the API limit doesn't cover. It names the latest version; the other assets have fixed names, so the
 * release is rebuilt from it without notes.
 */
internal object LatestReleaseSource {
    const val FILE_NAME = "altstore-source.json"
    const val MAX_BYTES = 64L * 1024

    @Serializable
    private data class Source(val apps: List<App> = emptyList())

    @Serializable
    private data class App(val versions: List<Version> = emptyList())

    @Serializable
    private data class Version(val version: String)

    fun url(repositoryUrl: String) = "$repositoryUrl/releases/latest/download/$FILE_NAME"

    /** The latest release described by [body], with download links for [assetNames]; null if it names no version. */
    fun parse(json: Json, body: String, repositoryUrl: String, assetNames: List<String>): GitHubRelease? {
        val version = json.decodeFromString<Source>(body).apps.firstOrNull()?.versions?.firstOrNull()?.version
            ?.takeIf { AppReleaseSelector.parseTag(it) != null } ?: return null
        val tag = "v${version.removePrefix("v").removePrefix("V")}"
        return GitHubRelease(
            tagName = tag,
            htmlUrl = "$repositoryUrl/releases/tag/$tag",
            assets = assetNames.map { GitHubReleaseAsset(it, downloadUrl = "$repositoryUrl/releases/download/$tag/$it") })
    }
}
