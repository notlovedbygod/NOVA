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

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.buffer
import org.koin.core.context.GlobalContext

internal actual object AppUpdatePlatform {
    actual val assetName: String? = "NOVA-android-release.apk"
    actual val checksumsName: String? = "SHA256SUMS-android.txt"

    /**
     * Streams the APK into a PackageInstaller session. Android then asks the user to confirm (and, the first time,
     * to allow installs from NOVA); the update must be signed with the same key as the installed app.
     */
    actual suspend fun install(file: Path): Unit = withContext(Dispatchers.IO) {
        val context = GlobalContext.get().get<Context>()
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            // Skips the confirmation once NOVA itself installed the current version (Android 12+).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                val size = FileSystem.SYSTEM.metadata(file).size ?: -1L
                session.openWrite("nova.apk", 0, size).use { out ->
                    FileSystem.SYSTEM.source(file).buffer().use { source -> source.inputStream().copyTo(out) }
                    session.fsync(out)
                }
                val status = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, AppUpdateInstallReceiver::class.java),
                    // Mutable: the installer adds the status extras to this intent.
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                session.commit(status.intentSender)
            }
        } catch (e: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw e
        }
    }

    // Android installs only after the user taps Install: a silent update would restart NOVA mid-song.
    actual val installsOnExit: Boolean = false

    actual fun installOnExit(file: Path) = Unit

    actual val detectsMeteredNetwork: Boolean = true

    actual fun isOnMeteredNetwork(): Boolean = runCatching {
        val context = GlobalContext.get().get<Context>()
        context.getSystemService(android.net.ConnectivityManager::class.java)?.isActiveNetworkMetered ?: false
    }.getOrDefault(false)

    actual fun onDownloadStarted() {
        val context = GlobalContext.get().get<Context>()
        try {
            ContextCompat.startForegroundService(context, Intent(context, AppUpdateDownloadService::class.java))
        } catch (e: Exception) {
            // Only allowed while NOVA is in the foreground; the download still runs, without a notification.
            Log.w("AppUpdate", "Couldn't start the download service", e)
        }
    }
}

/** Receives the install session's status and shows the system confirmation when Android asks for it. */
class AppUpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }) ?: return
                if (isAppInForeground()) {
                    context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } else {
                    // Android blocks activity starts from the background: let the user tap a notification instead.
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.Default).launch {
                        try {
                            AppUpdateNotifications.postReadyToInstall(context, confirm)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // Android restarts NOVA's process with the new version.
            else -> {
                // Includes STATUS_FAILURE_ABORTED: the user cancelled the confirmation.
                Log.w("AppUpdate", "Install failed: $status ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                // Koin may not be up if Android started a fresh process just for this broadcast.
                GlobalContext.getOrNull()?.get<AppUpdateService>()?.onSystemInstallFailed()
            }
        }
    }
}
