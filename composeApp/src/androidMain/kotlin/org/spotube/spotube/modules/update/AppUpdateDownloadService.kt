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

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.spotube.spotube.MainActivity
import org.spotube.spotube.R
import org.spotube.spotube.core.branding.AppIdentity
import org.spotube.spotube.core.i18n.getString
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.common_cancel
import spotube.composeapp.generated.resources.notification_update_channel_description
import spotube.composeapp.generated.resources.notification_update_channel_name
import spotube.composeapp.generated.resources.notification_update_downloading
import spotube.composeapp.generated.resources.notification_update_failed
import spotube.composeapp.generated.resources.notification_update_ready
import spotube.composeapp.generated.resources.notification_update_tap_to_install

/**
 * Keeps the process alive while an app update downloads, so the user can leave NOVA (Android may otherwise kill a
 * background process mid-download). [AppUpdateService] still does the work and owns the state; this service only
 * mirrors [AppUpdateService.installState] into a progress notification and stops once the download ends.
 */
class AppUpdateDownloadService : Service(), KoinComponent {
    private val updates: AppUpdateService by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watcher: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            updates.cancelDownload()
            return START_NOT_STICKY
        }
        AppUpdateNotifications.ensureChannel(this)
        try {
            // Untranslated placeholder: startForeground can't wait for the strings to load.
            ServiceCompat.startForeground(
                this,
                AppUpdateNotifications.PROGRESS_ID,
                AppUpdateNotifications.progress(this, AppIdentity.NAME, null, ""),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } catch (e: Exception) {
            // E.g. started while NOVA is in the background (Android 12+). The download still runs in the app.
            Log.w(TAG, "startForeground not allowed; downloading without a notification", e)
            stopSelf()
            return START_NOT_STICKY
        }
        if (watcher?.isActive != true) watcher = scope.launch { watch() }
        // Not sticky: after the process dies the download is gone, so there is nothing to resume.
        return START_NOT_STICKY
    }

    private suspend fun watch() {
        val version = updates.availableUpdate.value?.version.orEmpty()
        val title = getString(Res.string.notification_update_downloading, version)
        val cancel = getString(Res.string.common_cancel)
        val manager = NotificationManagerCompat.from(this)
        updates.installState
            .takeWhile { it is AppUpdateInstallState.Downloading }
            .collect { state ->
                val fraction = (state as AppUpdateInstallState.Downloading).fraction
                AppUpdateNotifications.notify(
                    manager, AppUpdateNotifications.PROGRESS_ID,
                    AppUpdateNotifications.progress(this, title, fraction, cancel))
            }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        val end = updates.installState.value
        // In the app the dialog shows the failure; outside it the user would never learn about it.
        if (end is AppUpdateInstallState.Failed && !isAppInForeground()) {
            AppUpdateNotifications.notify(
                manager, AppUpdateNotifications.RESULT_ID,
                AppUpdateNotifications.result(
                    this, getString(Res.string.notification_update_failed), end.message,
                    AppUpdateNotifications.openApp(this)))
        }
        // Downloaded in the background: tapping opens NOVA with the update dialog and its Install button.
        if (end is AppUpdateInstallState.Ready && !isAppInForeground()) {
            AppUpdateNotifications.notify(
                manager, AppUpdateNotifications.RESULT_ID,
                AppUpdateNotifications.result(
                    this, getString(Res.string.notification_update_ready, version),
                    getString(Res.string.notification_update_tap_to_install),
                    AppUpdateNotifications.openApp(this)))
        }
        stopSelf()
    }

    /** Android 15+ limits dataSync services to 6 hours a day; the download carries on while the app is open. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "Foreground time limit reached; stopping the update notification")
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppUpdateDownload"
        private const val ACTION_CANCEL = "org.spotube.spotube.action.CANCEL_UPDATE_DOWNLOAD"

        internal fun cancelIntent(context: Context): PendingIntent = PendingIntent.getService(
            context, 0,
            Intent(context, AppUpdateDownloadService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

/** True while one of NOVA's activities is visible (a foreground service alone doesn't count). */
internal fun isAppInForeground(): Boolean = ActivityManager.RunningAppProcessInfo()
    .also(ActivityManager::getMyMemoryState)
    .importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND

internal object AppUpdateNotifications {
    private const val CHANNEL_ID = "app_updates"
    const val PROGRESS_ID = 4101
    const val RESULT_ID = 4102

    /** Extra on [MainActivity]'s intent: show the update dialog again. */
    const val EXTRA_SHOW_UPDATE = "org.spotube.spotube.extra.SHOW_UPDATE"

    /**
     * Created under the app name first (it must exist before startForeground), then renamed once the localized
     * strings load: re-creating a channel with the same id only updates its name and description.
     */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        fun channel(name: String, description: String?) =
            NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW).apply {
                this.description = description
                setShowBadge(false)
            }
        if (manager.getNotificationChannel(CHANNEL_ID) == null) manager.createNotificationChannel(channel(AppIdentity.NAME, null))
        CoroutineScope(Dispatchers.Default).launch {
            runCatching {
                manager.createNotificationChannel(channel(
                    getString(Res.string.notification_update_channel_name),
                    getString(Res.string.notification_update_channel_description)))
            }
        }
    }

    fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_SHOW_UPDATE, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** [fraction] null shows an indeterminate bar; [cancelLabel] empty leaves out the Cancel action. */
    fun progress(context: Context, title: String, fraction: Float?, cancelLabel: String): Notification =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_spotube)
            .setContentTitle(title)
            .setContentText(fraction?.let { "${(it * 100).toInt()}%" })
            .setProgress(100, ((fraction ?: 0f) * 100).toInt(), fraction == null)
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .apply {
                if (cancelLabel.isNotEmpty()) addAction(0, cancelLabel, AppUpdateDownloadService.cancelIntent(context))
            }
            .build()

    fun result(context: Context, title: String, text: String, tap: PendingIntent): Notification =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_spotube)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()

    /** Shows the system install confirmation from a notification when NOVA isn't on screen to open it directly. */
    suspend fun postReadyToInstall(context: Context, confirm: Intent) {
        ensureChannel(context)
        val version = org.koin.core.context.GlobalContext.getOrNull()
            ?.getOrNull<AppUpdateService>()?.availableUpdate?.value?.version
        val title = if (version != null) getString(Res.string.notification_update_ready, version) else AppIdentity.NAME
        val tap = PendingIntent.getActivity(
            context, 1, confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        notify(NotificationManagerCompat.from(context), RESULT_ID,
            result(context, title, getString(Res.string.notification_update_tap_to_install), tap))
    }

    /** Without the notification permission (Android 13+) nothing is shown; the dialog still has the state. */
    fun notify(manager: NotificationManagerCompat, id: Int, notification: Notification) {
        if (!manager.areNotificationsEnabled()) return
        try {
            manager.notify(id, notification)
        } catch (e: SecurityException) {
            Log.w("AppUpdateDownload", "Notification permission revoked", e)
        }
    }
}
