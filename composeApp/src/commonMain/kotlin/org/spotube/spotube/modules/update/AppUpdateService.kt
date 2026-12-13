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
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.Path.Companion.toPath
import okio.blackholeSink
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
import spotube.composeapp.generated.resources.app_update_summary_lang

data class AvailableAppUpdate(
    val tag: String,
    /** The new version without the tag's `v`, e.g. "1.0.3". */
    val version: String,
    /** The installed version. */
    val currentVersion: String,
    /** A few short lines on what's new, in the app's language when the release provides it. */
    val highlights: List<String>,
    /** The release page, opened where NOVA can't install the update itself. */
    val pageUrl: String,
    /** True when this platform downloads and installs the update in the app. */
    val installsInApp: Boolean,
    /** True when a downloaded update is installed quietly once NOVA quits (Windows). */
    val installsOnExit: Boolean = false)

/** Progress of an in-app update, shown in the update dialog. */
sealed interface AppUpdateInstallState {
    data object Idle : AppUpdateInstallState
    /** [fraction] is null while the size is unknown. */
    data class Downloading(val fraction: Float?) : AppUpdateInstallState
    /** Downloaded and verified in the background; installs when the user says so (or, on Windows, on exit). */
    data class Ready(val file: Path) : AppUpdateInstallState
    /** Handed to the system installer (Android asks for confirmation; Windows NOVA closes). */
    data object Installing : AppUpdateInstallState
    data class Failed(val message: String) : AppUpdateInstallState
}

/** Result of the manual "Check for updates" in Settings → About. */
sealed interface AppUpdateCheckState {
    data object Idle : AppUpdateCheckState
    data object Checking : AppUpdateCheckState
    data object UpToDate : AppUpdateCheckState
    /** The update dialog is showing (or was) for [tag]. */
    data class Available(val tag: String) : AppUpdateCheckState
    data object Failed : AppUpdateCheckState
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

    private val sentToBackground = MutableStateFlow(false)

    /** Whether the update dialog is on screen; see [isAppUpdateDialogShown]. */
    val dialogShown: StateFlow<Boolean> = combine(_availableUpdate, _installState, sentToBackground, ::isAppUpdateDialogShown)
        .stateIn(scope, SharingStarted.Eagerly, false)

    private val _checkState = MutableStateFlow<AppUpdateCheckState>(AppUpdateCheckState.Idle)
    val checkState: StateFlow<AppUpdateCheckState> = _checkState.asStateFlow()
    private var checkJob: Job? = null

    private val updatesDir get() = paths.getApplicationCacheDirPath().toPath() / "updates"

    init {
        scope.launch {
            try {
                // Read directly from DataStore so the check honors persisted preferences,
                // rather than the repository StateFlow's default value during startup.
                val settings = settingsRepository.getCurrentSettings()
                val update = if (settings.autoCheckForUpdates) {
                    findUpdate(manual = false, ignoredTag = settings.ignoredAppUpdateVersion)
                } else null
                // Nothing newer: an installer left from an earlier update is no longer needed. A newer one is kept,
                // so a postponed update isn't downloaded again on every start.
                if (update == null) clearDownloads()
                else if (shouldDownloadInBackground(settings.autoDownloadUpdates, update.installsInApp,
                        settings.updateOnWifiOnly, AppUpdatePlatform.isOnMeteredNetwork())) downloadInBackground()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "Failed to check for app updates" }
            }
        }
    }

    /**
     * The user asked: asks GitHub again (past the daily cache) and also offers a release they once ignored. Works with
     * automatic checks turned off.
     */
    fun checkNow() {
        if (checkJob?.isActive == true) return
        checkJob = scope.launch {
            _checkState.value = AppUpdateCheckState.Checking
            _checkState.value = try {
                findUpdate(manual = true, ignoredTag = null)
                    ?.let {
                        sentToBackground.value = false
                        AppUpdateCheckState.Available(it.tag)
                    }
                    ?: AppUpdateCheckState.UpToDate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "Manual app update check failed" }
                AppUpdateCheckState.Failed
            }
        }
    }

    /** Publishes the newest applicable release (if any) to [availableUpdate] and returns it. */
    private suspend fun findUpdate(manual: Boolean, ignoredTag: String?): AvailableAppUpdate? {
        val currentVersion = AppReleaseSelector.parseTag(AppBuildInfo.VERSION)
            ?: run {
                logger.w { "Ignoring update check for invalid app version: ${AppBuildInfo.VERSION}" }
                return null
            }
        val (releases, current) = fetchReleases(manual)
        val release = AppReleaseSelector.select(currentVersion, releases, ignoredTag)
            // An old cached list must not be reported as "you have the latest version".
            ?: if (current) return null else error("GitHub could not be reached; the cached release list is out of date")
        // A download already running for this release keeps its state.
        if (installJob?.isActive == true && _availableUpdate.value?.tag == release.tagName) return _availableUpdate.value
        download = AppUpdateAssets.pick(release, AppUpdatePlatform.assetName, AppUpdatePlatform.checksumsName)
        val update = AvailableAppUpdate(
            tag = release.tagName,
            version = release.tagName.removePrefix("v").removePrefix("V"),
            currentVersion = AppBuildInfo.VERSION,
            highlights = AppReleaseNotes.highlights(release.body.orEmpty(), getString(Res.string.app_update_summary_lang)),
            pageUrl = release.htmlUrl ?: "${AppBuildInfo.REPOSITORY_URL}/releases/tag/${release.tagName}",
            installsInApp = download != null,
            installsOnExit = download != null && AppUpdatePlatform.installsOnExit)
        _availableUpdate.value = update
        return update
    }

    /**
     * The release list and whether it is current. The API list comes first (it carries the notes); when GitHub only
     * served an expired copy or failed (rate limit, network), the latest release is read from [LatestReleaseSource].
     * An expired copy is the last resort.
     */
    private suspend fun fetchReleases(manual: Boolean): Pair<List<GitHubRelease>, Boolean> {
        val api = try {
            github.get(
                AppBuildInfo.RELEASES_API_URL,
                if (manual) GitHubTtl.RELEASES else GitHubTtl.UPDATE_CHECK,
                force = manual,
                background = !manual)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(e) { "GitHub release list unavailable" }
            null
        }
        if (api != null && api.isSuccess && !api.stale) return json.decodeFromString<List<GitHubRelease>>(api.body) to true

        val latest = try {
            val body = github.download(LatestReleaseSource.url(AppBuildInfo.REPOSITORY_URL), LatestReleaseSource.MAX_BYTES)
            LatestReleaseSource.parse(json, body.decodeToString(), AppBuildInfo.REPOSITORY_URL,
                listOfNotNull(AppUpdatePlatform.assetName, AppUpdatePlatform.checksumsName))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(e) { "Latest release source unavailable" }
            null
        }
        if (latest != null) return listOf(latest) to true
        return json.decodeFromString<List<GitHubRelease>>(api?.successBody() ?: error("GitHub could not be reached")) to false
    }

    /**
     * Downloads, verifies and installs the update where the platform supports it; otherwise (or with no matching
     * asset in the release) opens the release page. An update already downloaded in the background installs at once.
     */
    fun update() {
        val update = _availableUpdate.value ?: return
        val target = download
        if (target == null) {
            openReleasePage()
            return
        }
        if (installJob?.isActive == true) return
        sentToBackground.value = false
        val ready = _installState.value as? AppUpdateInstallState.Ready
        installJob = scope.launch {
            runUpdateStep(update) {
                val file = ready?.file ?: fetch(target)
                _installState.value = AppUpdateInstallState.Installing
                AppUpdatePlatform.install(file)
            }
        }
    }

    /**
     * The automatic path: downloads the update quietly (Android shows its progress notification), then offers it with
     * the dialog's Install / Restart. On Windows it is also installed quietly when NOVA quits.
     */
    private fun downloadInBackground() {
        val update = _availableUpdate.value ?: return
        val target = download ?: return
        if (installJob?.isActive == true) return
        sentToBackground.value = true
        installJob = scope.launch {
            runUpdateStep(update) {
                val file = fetch(target)
                if (update.installsOnExit) AppUpdatePlatform.installOnExit(file)
                _installState.value = AppUpdateInstallState.Ready(file)
                sentToBackground.value = false
            }
        }
    }

    /** Downloads and verifies [target], reporting progress; network and disk failures become a download error. */
    private suspend fun fetch(target: UpdateDownload): Path {
        _installState.value = AppUpdateInstallState.Downloading(null)
        AppUpdatePlatform.onDownloadStarted()
        return try {
            downloadVerified(target)
        } catch (e: CancellationException) {
            throw e
        } catch (e: UpdateException) {
            throw e
        } catch (e: Exception) {
            throw UpdateException(getString(Res.string.app_update_error_download), e)
        }
    }

    private suspend fun runUpdateStep(update: AvailableAppUpdate, step: suspend () -> Unit) {
        try {
            step()
        } catch (e: CancellationException) {
            throw e
        } catch (e: UpdateException) {
            logger.w(e) { "App update to ${update.tag} failed" }
            sentToBackground.value = false
            _installState.value = AppUpdateInstallState.Failed(e.message.orEmpty())
        } catch (e: Exception) {
            logger.w(e) { "App update to ${update.tag} failed" }
            sentToBackground.value = false
            _installState.value = AppUpdateInstallState.Failed(getString(Res.string.app_update_error_install))
        }
    }

    private fun clearDownloads() {
        runCatching { fileSystem.deleteRecursively(updatesDir) }
            .onFailure { logger.w(it) { "Couldn't clear old update downloads" } }
    }

    /** Hides a downloaded update's dialog; it stays ready (and installs on exit where the platform does that). */
    fun later() {
        if (_installState.value is AppUpdateInstallState.Ready) sentToBackground.value = true
    }

    /** Hides the dialog while the download goes on; it comes back when the download ends. */
    fun continueInBackground() {
        if (_installState.value is AppUpdateInstallState.Downloading) sentToBackground.value = true
    }

    /** Brings the dialog back, e.g. from the download notification. */
    fun showDialog() {
        sentToBackground.value = false
    }

    /** Stops a running download but keeps the update on offer (the notification's Cancel). */
    fun cancelDownload() {
        if (_installState.value !is AppUpdateInstallState.Downloading) return
        val job = installJob ?: return
        scope.launch {
            // Joined first so a last progress update from the download can't land after Idle.
            job.cancelAndJoin()
            _installState.value = AppUpdateInstallState.Idle
        }
    }

    /** The system installer rejected the update or the user cancelled its confirmation (Android). */
    fun onSystemInstallFailed() {
        if (_installState.value != AppUpdateInstallState.Installing) return
        scope.launch {
            _installState.value = AppUpdateInstallState.Failed(getString(Res.string.app_update_error_install))
        }
    }

    /** The full release notes, without closing the dialog. */
    fun openReleaseNotes() {
        val update = _availableUpdate.value ?: return
        runCatching { openUrlInBrowser(update.pageUrl) }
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

        // One folder per build (named by its checksum), so a newer release never reuses an older installer.
        val dir = updatesDir / expected.take(16)
        val file = dir / target.asset.name
        // Downloaded on an earlier start and postponed: use it again if it is still intact.
        if (fileSystem.exists(file) && sha256(file) == expected) return file
        clearDownloads()
        fileSystem.createDirectories(dir)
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

    private fun sha256(file: Path): String =
        HashingSink.sha256(blackholeSink()).use { sink ->
            fileSystem.source(file).buffer().use { it.readAll(sink) }
            sink.hash.hex()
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
