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

import co.touchlab.kermit.Logger
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use
import org.koin.core.component.KoinComponent
import org.spotube.spotube.AppBuildInfo
import org.spotube.spotube.core.i18n.getString
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.network.github.GitHubClient
import org.spotube.spotube.core.network.github.GitHubTtl
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.openUrlInBrowser
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_update_error_checksum
import spotube.composeapp.generated.resources.app_update_error_download
import spotube.composeapp.generated.resources.app_update_error_install

data class AvailableAppUpdate(
    val tag: String,
    val releaseNotesMarkdown: String,
    /** The release page, opened where NOVA can't install the update itself. */
    val pageUrl: String,
    /** True when this platform downloads and installs the update in the app. */
    val installsInApp: Boolean)

/** Progress of an in-app update, shown in the update dialog. */
sealed interface AppUpdateInstallState {
    data object Idle : AppUpdateInstallState
    /** [fraction] is null while the size is unknown. */
    data class Downloading(val fraction: Float?) : AppUpdateInstallState
    /** Handed to the system installer (Android asks for confirmation; Windows NOVA closes). */
    data object Installing : AppUpdateInstallState
    data class Failed(val message: String) : AppUpdateInstallState
}

/**
 * Checks GitHub for a newer app release on startup (through [GitHubClient], so the release list is fetched at most
 * once a day, even across restarts) and exposes it for the UI to
 * surface via [org.spotube.spotube.modules.update.AppUpdateDialog]. This is an
 * app-scoped singleton (not a ViewModel) since the check runs once for the whole
 * process, independent of any screen's lifecycle.
 */
class AppUpdateService(
    private val settingsRepository: SettingsRepository,
    private val github: GitHubClient,
    httpClientFactory: HttpClientFactory,
    private val paths: Paths) : KoinComponent {
    private val logger = Logger.withTag("AppUpdateService")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }
    private val fileSystem = FileSystem.SYSTEM

    // No overall request timeout: an installer is tens of MB on a possibly slow connection. A stalled socket still fails.
    private val downloadClient = httpClientFactory.create {
        install(HttpTimeout) {
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 60_000
        }
        expectSuccess = false
    }

    private var download: UpdateDownload? = null
    private var installJob: Job? = null

    private val _availableUpdate = MutableStateFlow<AvailableAppUpdate?>(null)
    val availableUpdate: StateFlow<AvailableAppUpdate?> = _availableUpdate.asStateFlow()

    private val _installState = MutableStateFlow<AppUpdateInstallState>(AppUpdateInstallState.Idle)
    val installState: StateFlow<AppUpdateInstallState> = _installState.asStateFlow()

    init {
        scope.launch {
            checkForUpdate()
        }
    }

    private suspend fun checkForUpdate() {
        try {
            // Read directly from DataStore so the check honors persisted preferences,
            // rather than the repository StateFlow's default value during startup.
            val settings = settingsRepository.getCurrentSettings()
            if (!settings.autoCheckForUpdates) return

            val currentVersion = AppReleaseSelector.parseTag(AppBuildInfo.VERSION)
                ?: return logger.w { "Ignoring update check for invalid app version: ${AppBuildInfo.VERSION}" }

            val releases = json.decodeFromString<List<GitHubRelease>>(
                github.get(AppBuildInfo.RELEASES_API_URL, GitHubTtl.UPDATE_CHECK, background = true).successBody())

            val release = AppReleaseSelector.select(currentVersion, releases, settings.ignoredAppUpdateVersion)
            if (release != null) {
                download = AppUpdateAssets.pick(release, AppUpdatePlatform.assetName, AppUpdatePlatform.checksumsName)
                _availableUpdate.value = AvailableAppUpdate(
                    tag = release.tagName,
                    releaseNotesMarkdown = release.body.orEmpty(),
                    pageUrl = release.htmlUrl ?: "${AppBuildInfo.REPOSITORY_URL}/releases/tag/${release.tagName}",
                    installsInApp = download != null)
            }
        } catch (e: Exception) {
            logger.w(e) { "Failed to check for app updates" }
        }
    }

    /**
     * Downloads, verifies and installs the update where the platform supports it; otherwise (or with no matching
     * asset in the release) opens the release page.
     */
    fun update() {
        val update = _availableUpdate.value ?: return
        val target = download
        if (target == null) {
            openReleasePage()
            return
        }
        if (installJob?.isActive == true) return
        installJob = scope.launch {
            try {
                _installState.value = AppUpdateInstallState.Downloading(null)
                val file = try {
                    downloadVerified(target)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: UpdateException) {
                    throw e
                } catch (e: Exception) {
                    // Network / disk failures: report them as a download problem, not an installer one.
                    throw UpdateException(getString(Res.string.app_update_error_download), e)
                }
                _installState.value = AppUpdateInstallState.Installing
                AppUpdatePlatform.install(file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                logger.w(e) { "App update to ${update.tag} failed" }
                _installState.value = AppUpdateInstallState.Failed(e.message.orEmpty())
            } catch (e: Exception) {
                logger.w(e) { "App update to ${update.tag} failed" }
                _installState.value = AppUpdateInstallState.Failed(getString(Res.string.app_update_error_install))
            }
        }
    }

    /** The system installer rejected the update or the user cancelled its confirmation (Android). */
    fun onSystemInstallFailed() {
        if (_installState.value != AppUpdateInstallState.Installing) return
        scope.launch {
            _installState.value = AppUpdateInstallState.Failed(getString(Res.string.app_update_error_install))
        }
    }

    /** Fallback from the dialog, e.g. after a failed download. */
    fun openReleasePage() {
        val update = _availableUpdate.value ?: return
        runCatching { openUrlInBrowser(update.pageUrl) }
        dismissUpdate()
    }

    private suspend fun downloadVerified(target: UpdateDownload): Path {
        val sums = downloadClient.get(target.checksums.downloadUrl)
            .takeIf { it.status.isSuccess() }?.bodyAsText()
            ?: throw UpdateException(getString(Res.string.app_update_error_download))
        val expected = AppUpdateAssets.checksumFor(sums, target.asset.name)
            ?: throw UpdateException(getString(Res.string.app_update_error_checksum))

        val dir = paths.getApplicationCacheDirPath().toPath() / "updates"
        fileSystem.deleteRecursively(dir)
        fileSystem.createDirectories(dir)
        val file = dir / target.asset.name
        val actual = downloadClient.prepareGet(target.asset.downloadUrl).execute { response ->
            if (!response.status.isSuccess()) throw UpdateException(getString(Res.string.app_update_error_download))
            val total = target.asset.size.takeIf { it > 0 }
            val hashing = HashingSink.sha256(fileSystem.sink(file))
            hashing.buffer().use { out ->
                val channel = response.bodyAsChannel()
                val chunk = ByteArray(64 * 1024)
                var done = 0L
                var shownPercent = -1
                while (true) {
                    val n = channel.readAvailable(chunk, 0, chunk.size)
                    if (n < 0) break
                    done += n
                    // GitHub states the size; anything longer is not the asset we asked for.
                    if (total != null && done > total) throw UpdateException(getString(Res.string.app_update_error_checksum))
                    out.write(chunk, 0, n)
                    val percent = total?.let { (done * 100 / it).toInt() }
                    if (percent != null && percent != shownPercent) {
                        shownPercent = percent
                        _installState.value = AppUpdateInstallState.Downloading(percent / 100f)
                    }
                }
            }
            hashing.hash.hex()
        }
        if (actual != expected) {
            fileSystem.delete(file)
            throw UpdateException(getString(Res.string.app_update_error_checksum))
        }
        return file
    }

    fun ignoreUpdate() {
        val update = _availableUpdate.value ?: return
        _availableUpdate.value = null
        scope.launch {
            runCatching {
                val settings = settingsRepository.getCurrentSettings()
                settingsRepository.updateSettings(settings.copy(ignoredAppUpdateVersion = update.tag))
            }.onFailure { e ->
                logger.e(e) { "Failed to persist ignored app version" }
            }
        }
    }

    fun dismissUpdate() {
        installJob?.cancel()
        _installState.value = AppUpdateInstallState.Idle
        _availableUpdate.value = null
    }
}

/** A failure whose message is already user-facing. */
private class UpdateException(message: String, cause: Throwable? = null) : Exception(message, cause)
