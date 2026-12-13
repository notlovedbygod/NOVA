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

package org.spotube.spotube.modules.settings

import org.spotube.plugin_interfaces.plugin_apis.audio.AudioFormat
import org.spotube.plugin_interfaces.plugin_apis.audio.AudioQuality
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.spotube.millennium.theme.MillenniumPalette
import org.spotube.spotube.core.paths.Paths

@Serializable
enum class Theme {
    LIGHT, DARK, SYSTEM
}

/** Background of the phone "Now playing" screen: the app background, or a tint taken from the cover. */
@Serializable
enum class PlayerBackground {
    Plain, Cover
}

@Serializable
enum class DownloadFolderLocation {
    PUBLIC,
    APP_DATA,
    APP_CACHE
}

@Serializable
data class UserSettings(
    // Language and Region
    // Stored under a new name: the old "language" field was persisted as EN for everyone while
    // it had no effect, so reading it would force English on existing users.
    @SerialName("appLanguage")
    val language: SupportedLanguages = SupportedLanguages.SYSTEM,
    val country: CountryCode = CountryCode.BD,

    // Appearance
    val theme: Theme = Theme.SYSTEM,
    val palette: MillenniumPalette = MillenniumPalette.Blue,
    /**
     * Selected theme: `builtin:nova`, `builtin:glass` or the id of an installed theme package. Null and anything else
     * (the removed `builtin:millennium` / `builtin:modern`, older `builtin:blue/orange/lime` values) mean NOVA.
     */
    val selectedThemeId: String? = null,
    /** The user's values for each theme's parameters, keyed `"<themeId>.<parameter>"`; absent means the theme's default. */
    val themeParameters: Map<String, String> = emptyMap(),

    // Home screen (Settings → Appearance → Home screen)
    /** Keys of Home rows (see `homeSectionKey`) in the order the user arranged; rows not listed follow in plugin order. */
    val homeSectionOrder: List<String> = emptyList(),
    /** Keys of Home rows the user hid. */
    val hiddenHomeSections: List<String> = emptyList(),
    val showHomeCarousel: Boolean = true,
    val showHomeGenres: Boolean = true,
    /** Phone Home header: optional shortcuts next to the always-shown Support button (off by default). */
    val showHomeDevicesButton: Boolean = false,
    val showHomeJamButton: Boolean = false,
    val playerBackground: PlayerBackground = PlayerBackground.Plain,

    // Playback
    val streamingMusicFormat: AudioFormat = defaultStreamingMusicFormat(),
    val streamingMusicQuality: AudioQuality = AudioQuality.Lossy(bitrate = 256_000),
    val enableMusicCaching: Boolean = true,
    val cacheFolder: String? = null,
    val cacheSizeLimitMB: Long = -1L,
    val enableEndlessPlayback: Boolean = true,
    /** Keep a list of played tracks on this device (Library → Recently played). */
    val saveListeningHistory: Boolean = true,
    val playbackProxyServerPort: Int = 14769,

    // Remote Control (LAN)
    val allowRemoteControl: Boolean = false,
    val allowedRemoteDevices: List<String> = emptyList(),
    val remoteControlDeviceName: String = "",
    val remoteControlDeviceId: String = "",

    // Group Jam
    val jamParticipantName: String = "",
    /** Room server (https://github.com/team-spotube/jam-server); self-hosters point this at their own deployment. */
    val jamServerUrl: String = DEFAULT_JAM_SERVER_URL,
    val lastJamCode: String = "",
    /** Random per-install secret behind this device's jam identities (see `jamParticipantKey`). */
    val jamDeviceKey: String = "",

    // Downloads
    val overloadedDownloadFolder: String? = null, // When null, uses downloadFolderLocation
    val downloadFolderLocation: DownloadFolderLocation = DownloadFolderLocation.PUBLIC,
    val localMediaFolders: List<String> = emptyList(),
    val localMediaFolderBookmarks: Map<String, String> = emptyMap(),
    val downloadMusicFormat: AudioFormat = AudioFormat(
        codec = "aac",
        container = "mp4",
        qualities = listOf(
            AudioQuality.Lossy(bitrate = 44_000),
            AudioQuality.Lossy(bitrate = 96_000),
            AudioQuality.Lossy(bitrate = 128_000),
            AudioQuality.Lossy(bitrate = 256_000))
    ),
    val downloadMusicQuality: AudioQuality = AudioQuality.Lossy(bitrate = 256_000),

    // Desktop
    val minimizeToTray: Boolean = false,
    val discordRichPresence: Boolean = true,

    // Updates
    val autoCheckForUpdates: Boolean = true,
    /** Download a found app update in the background and offer Install / Restart (Android, Windows). */
    val autoDownloadUpdates: Boolean = true,
    /** Android: automatic update downloads wait for an unmetered connection (Wi-Fi). */
    val updateOnWifiOnly: Boolean = true,
    val ignoredAppUpdateVersion: String? = null,
    val ignoredPluginUpdateVersions: Map<String, String> = emptyMap(),
    /** Theme id -> the update version the user chose to ignore. */
    val ignoredThemeUpdateVersions: Map<String, String> = emptyMap(),

    // Support
    val supportRemindersEnabled: Boolean = true,
    val lastSupportReminderEpochMs: Long = 0L)

/** Resolves the selected download location, while preserving older custom-folder settings. */
fun UserSettings.downloadFolderPath(paths: Paths): String =
    overloadedDownloadFolder?.takeIf(String::isNotBlank) ?: when (downloadFolderLocation) {
        DownloadFolderLocation.PUBLIC -> paths.getUserDownloadsDirPath()
        DownloadFolderLocation.APP_DATA -> "${paths.getApplicationDataDirPath()}/downloads"
        DownloadFolderLocation.APP_CACHE -> "${paths.getApplicationCacheDirPath()}/downloads"
    }

/** The public Group Jam room server. */
const val DEFAULT_JAM_SERVER_URL = "https://jam.spotube.cc"

/** Whether [url] can be a room server address (http(s), or ws(s) for self-hosters). */
internal fun isJamServerUrl(url: String): Boolean =
    Regex("^(https?|wss?)://[^\\s/?#]+(/\\S*)?$", RegexOption.IGNORE_CASE).matches(url.trim())

/** opus/webm on every platform: all of their players (ExoPlayer, VLC) can play it. */
internal fun defaultStreamingMusicFormat(): AudioFormat = AudioFormat(
    codec = "opus",
    container = "webm",
    qualities = listOf(
        AudioQuality.Lossy(bitrate = 44_000),
        AudioQuality.Lossy(bitrate = 96_000),
        AudioQuality.Lossy(bitrate = 128_000),
        AudioQuality.Lossy(bitrate = 256_000)))
