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

package org.spotube.spotube.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.util.Log
import android.widget.RemoteViews
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.spotube.spotube.MainActivity
import org.spotube.spotube.R
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.shortcuts.AppShortcuts
import org.spotube.spotube.core.shortcuts.ShortcutAction
import kotlin.coroutines.cancellation.CancellationException

/** Large "Now playing" widget: cover, track, previous / play-pause / next. */
class NowPlayingWidgetProvider : NovaWidgetProvider()

/** One-row widget: cover, track, play-pause / next. */
class MiniPlayerWidgetProvider : NovaWidgetProvider()

abstract class NovaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        NowPlayingWidgets.render(context)
    }
}

/**
 * Handles the widgets' control buttons. Goes through [AppShortcuts] so a widget behaves like the
 * keyboard shortcuts (and a jam guest can't skip). If this process was started just for the
 * broadcast, nothing is loaded: the widgets are redrawn idle, where every button opens the app.
 */
class WidgetActionReceiver : BroadcastReceiver(), KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        val action = NowPlayingWidgets.Control.entries.firstOrNull { it.intentAction == intent.action } ?: return
        if (!NowPlayingWidgets.isActive) {
            NowPlayingWidgets.render(context)
            return
        }
        get<AppShortcuts>().perform(action.shortcut)
    }
}

/**
 * Keeps the home-screen widgets in step with the player. Bound by the playback service for its
 * lifetime: no polling, no periodic updates, a redraw only when the track or play state changes.
 */
object NowPlayingWidgets {
    private const val TAG = "NowPlayingWidgets"
    private const val COVER_PX = 320
    private const val COVER_RADIUS_PX = 40f

    enum class Control(val shortcut: ShortcutAction, val viewId: Int) {
        PlayPause(ShortcutAction.PlayPause, R.id.widget_play_pause),
        Next(ShortcutAction.Next, R.id.widget_next),
        Previous(ShortcutAction.Previous, R.id.widget_previous);

        val intentAction = "org.spotube.spotube.widget.$name"
    }

    private enum class Style(val provider: Class<out NovaWidgetProvider>, val layout: Int, val controls: List<Control>) {
        Large(NowPlayingWidgetProvider::class.java, R.layout.widget_now_playing, Control.entries),
        Mini(MiniPlayerWidgetProvider::class.java, R.layout.widget_mini_player, listOf(Control.PlayPause, Control.Next)),
    }

    private data class NowPlaying(val title: String, val artist: String, val playing: Boolean, val cover: Bitmap?)

    @Volatile
    private var current: NowPlaying? = null
    private var job: Job? = null

    val isActive: Boolean get() = current != null

    fun bind(context: Context, audioPlayer: AudioPlayerInterface, scope: CoroutineScope) {
        val appContext = context.applicationContext
        job?.cancel()
        job = scope.launch {
            var coverKey: Any? = null
            var cover: Bitmap? = null
            combine(audioPlayer.currentMediaItemFlow, audioPlayer.playerStateFlow) { item, state ->
                item to (state == PlayerState.PLAYING)
            }.distinctUntilChanged().collectLatest { (item, playing) ->
                if (item == null) {
                    current = null
                    render(appContext)
                    return@collectLatest
                }
                val key: Any = item.coverBytes?.contentHashCode() ?: item.coverURL
                if (key != coverKey) {
                    // Show the new track at once; the cover follows when it's loaded.
                    current = NowPlaying(item.title, item.artist, playing, null)
                    render(appContext)
                    cover = loadCover(appContext, item)
                    coverKey = key
                }
                current = NowPlaying(item.title, item.artist, playing, cover)
                render(appContext)
            }
        }
    }

    /** Called when the playback service goes away: the widgets fall back to "nothing playing". */
    fun unbind(context: Context) {
        job?.cancel()
        job = null
        current = null
        render(context.applicationContext)
    }

    fun render(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val state = current
        Style.entries.forEach { style ->
            val ids = manager.getAppWidgetIds(ComponentName(context, style.provider))
            if (ids.isEmpty()) return@forEach
            try {
                manager.updateAppWidget(ids, views(context, style, state))
            } catch (e: RuntimeException) {
                // The launcher can be gone or the update too large; a widget must never crash playback.
                Log.w(TAG, "Widget update failed", e)
            }
        }
    }

    private fun views(context: Context, style: Style, state: NowPlaying?): RemoteViews =
        RemoteViews(context.packageName, style.layout).apply {
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            setOnClickPendingIntent(R.id.widget_root, openApp)

            if (state == null) {
                setTextViewText(R.id.widget_title, context.getString(R.string.widget_idle_title))
                setTextViewText(R.id.widget_artist, context.getString(R.string.widget_idle_subtitle))
                setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)
                setImageViewResource(R.id.widget_play_pause, R.drawable.widget_ic_play)
                style.controls.forEach { setOnClickPendingIntent(it.viewId, openApp) }
                return@apply
            }

            setTextViewText(R.id.widget_title, state.title)
            setTextViewText(R.id.widget_artist, state.artist)
            if (state.cover != null) {
                setImageViewBitmap(R.id.widget_cover, state.cover)
            } else {
                setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)
            }
            setImageViewResource(
                R.id.widget_play_pause,
                if (state.playing) R.drawable.widget_ic_pause else R.drawable.widget_ic_play)
            setContentDescription(
                R.id.widget_play_pause,
                context.getString(if (state.playing) R.string.widget_pause else R.string.widget_play))
            style.controls.forEach { control ->
                setOnClickPendingIntent(
                    control.viewId,
                    PendingIntent.getBroadcast(
                        context,
                        control.ordinal + 1,
                        Intent(context, WidgetActionReceiver::class.java).setAction(control.intentAction),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            }
        }

    private suspend fun loadCover(context: Context, item: MediaItem): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val source = item.coverBytes?.let(::decodeSampled)
                ?: item.coverURL.takeIf { it.isNotBlank() }?.let { url ->
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .size(COVER_PX)
                        .allowHardware(false) // RemoteViews needs a software bitmap
                        .build()
                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
                }
            source?.roundedSquare(COVER_PX, COVER_RADIUS_PX)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cover load failed", e)
            null
        }
    }

    /** Embedded art can be several megapixels; decode it no larger than needed. */
    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= COVER_PX) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Center-crops to a square with rounded corners (works on every API level, unlike clipToOutline). */
    private fun Bitmap.roundedSquare(size: Int, radius: Float): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val scale = size / minOf(width, height).toFloat()
        val shader = BitmapShader(this, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate((size - width * scale) / 2f, (size - height * scale) / 2f)
            })
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader }
        Canvas(out).drawRoundRect(0f, 0f, size.toFloat(), size.toFloat(), radius, radius, paint)
        return out
    }
}
