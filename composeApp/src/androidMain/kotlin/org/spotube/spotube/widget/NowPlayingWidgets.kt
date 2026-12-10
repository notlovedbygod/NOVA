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
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.spotube.spotube.MainActivity
import org.spotube.spotube.R
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.LoopState
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.shortcuts.AppShortcuts
import org.spotube.spotube.core.shortcuts.ShortcutAction
import org.spotube.spotube.modules.saved_tracks.SavedTracksRepository
import org.spotube.spotube.modules.widget.WidgetConfig
import org.spotube.spotube.modules.widget.WidgetCorners
import org.spotube.spotube.modules.widget.WidgetLayout
import org.spotube.spotube.modules.widget.WidgetLayouts
import org.spotube.spotube.modules.widget.WidgetLayouts.Control
import org.spotube.spotube.modules.widget.WidgetPalette
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max
import kotlin.math.roundToInt

/** 4×2: cover, track, controls. */
class NowPlayingWidgetProvider : NovaWidgetProvider()

/** 4×1: one row. */
class MiniPlayerWidgetProvider : NovaWidgetProvider()

/** 2×2: small square. */
class SquareWidgetProvider : NovaWidgetProvider()

/** 4×4: the cover fills the widget. */
class CoverWidgetProvider : NovaWidgetProvider()

abstract class NovaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        NowPlayingWidgets.render(context)
    }

    /** A resize: the layout follows the new size. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        NowPlayingWidgets.render(context, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetConfigStore(context).delete(appWidgetIds)
    }
}

/**
 * Handles the widgets' buttons. Playback goes through [AppShortcuts], so a widget behaves like the keyboard
 * shortcuts (and a jam guest can't skip). If this process was started just for the broadcast, nothing is
 * loaded: the widgets are redrawn idle, where every button opens the app.
 */
class WidgetActionReceiver : BroadcastReceiver(), KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        val control = NowPlayingWidgets.controlFor(intent.action) ?: return
        if (!NowPlayingWidgets.isActive) {
            NowPlayingWidgets.render(context)
            return
        }
        val shortcut = when (control) {
            Control.Shuffle -> ShortcutAction.ToggleShuffle
            Control.Previous -> ShortcutAction.Previous
            Control.PlayPause -> ShortcutAction.PlayPause
            Control.Next -> ShortcutAction.Next
            Control.Repeat -> ShortcutAction.ToggleLoop
            Control.Like -> null
        }
        if (shortcut != null) {
            get<AppShortcuts>().perform(shortcut)
            return
        }
        val trackId = NowPlayingWidgets.currentTrackId ?: return
        val liked = NowPlayingWidgets.currentLiked == true
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val repository = get<SavedTracksRepository>()
                if (liked) repository.removeSavedTracks(listOf(trackId)) else repository.saveTracks(listOf(trackId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WidgetActionReceiver", "Like failed", e)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Keeps the home-screen widgets in step with the player. Bound by the playback service for its lifetime: no
 * polling, no periodic updates, a redraw only when something shown changes. Each widget picks its layout from
 * its size and its look from its own [WidgetConfig] ([WidgetConfigStore]).
 */
object NowPlayingWidgets : KoinComponent {
    private const val TAG = "NowPlayingWidgets"
    private const val COVER_PX = 320
    private const val COVER_RADIUS_PX = 40f
    private const val COVER_SOURCE_PX = 600
    private const val BACKGROUND_MAX_PX = 600

    /** The widget types of the picker; they differ only in their starting size and defaults. */
    enum class Kind(val provider: Class<out NovaWidgetProvider>, val defaults: WidgetConfig, val widthDp: Float, val heightDp: Float) {
        NowPlaying(NowPlayingWidgetProvider::class.java, WidgetConfig(), 250f, 110f),
        Mini(MiniPlayerWidgetProvider::class.java, WidgetConfig(), 250f, 50f),
        Square(SquareWidgetProvider::class.java, WidgetConfig(), 140f, 140f),
        Cover(CoverWidgetProvider::class.java, WidgetConfig(coverAsBackground = true), 250f, 250f),
    }

    private data class Snapshot(
        val item: MediaItem?,
        val playing: Boolean,
        val shuffle: Boolean,
        val loop: LoopState,
        val trackId: String?,
        /** Null: no like button (no plugin account, or not a streamed track). */
        val liked: Boolean?,
    )

    private class NowPlaying(
        val title: String,
        val artist: String,
        val album: String,
        val playing: Boolean,
        val shuffle: Boolean,
        val loop: LoopState,
        val liked: Boolean?,
        val coverKey: Any?,
        /** Rounded square thumbnail. */
        val cover: Bitmap?,
        /** Square, unrounded; the source of cover backgrounds. */
        val coverSource: Bitmap?,
        val coverColor: Int?,
    )

    @Volatile
    private var current: NowPlaying? = null

    @Volatile
    var currentTrackId: String? = null
        private set

    val currentLiked: Boolean? get() = current?.liked

    private var job: Job? = null

    val isActive: Boolean get() = current != null

    private val controlViews = mapOf(
        Control.Shuffle to R.id.widget_shuffle,
        Control.Previous to R.id.widget_previous,
        Control.PlayPause to R.id.widget_play_pause,
        Control.Next to R.id.widget_next,
        Control.Repeat to R.id.widget_repeat,
        Control.Like to R.id.widget_like,
    )

    private fun intentAction(control: Control) = "org.spotube.spotube.widget.${control.name}"

    fun controlFor(action: String?): Control? = Control.entries.firstOrNull { intentAction(it) == action }

    fun bind(context: Context, audioPlayer: AudioPlayerInterface, scope: CoroutineScope) {
        val appContext = context.applicationContext
        val queue = get<AudioPlayerQueue>()
        val savedTracks = get<SavedTracksRepository>()
        job?.cancel()
        job = scope.launch {
            val trackIds = queue.currentQueueEntryFlow
                .map { (it as? QueueEntry.StreamingTrack)?.track?.id }
                .distinctUntilChanged()
            // Ask the plugin once per track; afterwards the saved-id set keeps the heart current.
            launch {
                trackIds.collectLatest { id ->
                    if (id != null && likeAvailable(savedTracks)) {
                        runCatching { savedTracks.isSavedTracks(listOf(id)) }
                    }
                }
            }
            val liked = combine(trackIds, savedTracks.savedTracksIdsFlow) { id, saved ->
                id to id?.takeIf { likeAvailable(savedTracks) }?.let { it in saved }
            }
            val playback = combine(audioPlayer.currentMediaItemFlow, audioPlayer.playerStateFlow) { item, state ->
                item to (state == PlayerState.PLAYING)
            }
            var coverKey: Any? = null
            var cover: Bitmap? = null
            var coverSource: Bitmap? = null
            var coverColor: Int? = null
            combine(playback, audioPlayer.shuffleModeFlow, audioPlayer.loopStateFlow, liked) { (item, playing), shuffle, loop, (id, isLiked) ->
                Snapshot(item, playing, shuffle, loop, id, isLiked)
            }.distinctUntilChanged().collectLatest { snap ->
                val item = snap.item
                currentTrackId = snap.trackId
                if (item == null) {
                    current = null
                    render(appContext)
                    return@collectLatest
                }
                val key: Any = item.coverBytes?.contentHashCode() ?: item.coverURL
                fun publish() {
                    current = NowPlaying(
                        item.title, item.artist, item.album, snap.playing, snap.shuffle, snap.loop, snap.liked,
                        coverKey, cover, coverSource, coverColor,
                    )
                    render(appContext)
                }
                if (key != coverKey) {
                    // Show the new track at once; the cover follows when it's loaded.
                    coverKey = key
                    cover = null; coverSource = null; coverColor = null
                    publish()
                    coverSource = loadCover(appContext, item)
                    cover = coverSource?.roundedSquare(COVER_PX, COVER_RADIUS_PX)
                    coverColor = coverSource?.let(::coverColorOf)
                }
                publish()
            }
        }
    }

    private fun likeAvailable(savedTracks: SavedTracksRepository): Boolean =
        savedTracks.plugin?.loggedInFlow?.value == true

    /** Called when the playback service goes away: the widgets fall back to "nothing playing". */
    fun unbind(context: Context) {
        job?.cancel()
        job = null
        current = null
        currentTrackId = null
        render(context.applicationContext)
    }

    /** Redraws every widget, or only [onlyId]. */
    fun render(context: Context, onlyId: Int? = null) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val store = WidgetConfigStore(context)
        val state = current
        Kind.entries.forEach { kind ->
            manager.getAppWidgetIds(ComponentName(context, kind.provider)).forEach { id ->
                if (onlyId != null && id != onlyId) return@forEach
                try {
                    val (width, height) = sizeOf(context, manager, id, kind)
                    manager.updateAppWidget(id, views(context, kind, store.get(id, kind.defaults), width, height, state))
                } catch (e: RuntimeException) {
                    // The launcher can be gone or the update too large; a widget must never crash playback.
                    Log.w(TAG, "Widget update failed", e)
                }
            }
        }
    }

    fun kindOf(manager: AppWidgetManager, appWidgetId: Int): Kind {
        val className = manager.getAppWidgetInfo(appWidgetId)?.provider?.className
        return Kind.entries.firstOrNull { it.provider.name == className } ?: Kind.NowPlaying
    }

    /** The widget's size in dp as the launcher reports it (portrait: min width × max height). */
    fun sizeOf(context: Context, manager: AppWidgetManager, appWidgetId: Int, kind: Kind): Pair<Float, Float> {
        val options = manager.getAppWidgetOptions(appWidgetId)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return (if (width > 0) width.toFloat() else kind.widthDp) to (if (height > 0) height.toFloat() else kind.heightDp)
    }

    /** The widget as it looks now with [config]; also the live preview of the settings screen. */
    fun preview(context: Context, kind: Kind, config: WidgetConfig, widthDp: Float, heightDp: Float): RemoteViews =
        views(context, kind, config, widthDp, heightDp, current)

    private fun views(context: Context, kind: Kind, config: WidgetConfig, widthDp: Float, heightDp: Float, state: NowPlaying?): RemoteViews {
        val layout = WidgetLayouts.forSize(widthDp, heightDp)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val colors = WidgetPalette.resolve(config, systemDark, state?.coverColor, materialAccent(context))
        val darkSurface = WidgetPalette.luminance(colors.title) > 0.5f
        val coverBackground = config.coverAsBackground && state?.coverSource != null
        val fit = WidgetLayouts.fit(layout, heightDp)
        val showThumb = config.showCover && !config.coverAsBackground && fit.thumbnail

        return RemoteViews(context.packageName, layoutRes(layout)).apply {
            // Background, glow and the cover background share the widget's corners.
            setImageViewResource(R.id.widget_bg, shapeRes(config.corners))
            setInt(R.id.widget_bg, "setColorFilter", colors.background or OPAQUE)
            setInt(R.id.widget_bg, "setImageAlpha", colors.background ushr 24)
            setImageViewResource(R.id.widget_glow, glowRes(config.corners))
            setInt(R.id.widget_glow, "setColorFilter", colors.accent)
            setViewVisibility(R.id.widget_glow, if (colors.glow && !coverBackground) View.VISIBLE else View.GONE)
            if (coverBackground) {
                val bitmap = coverBackgroundBitmap(context, state!!, widthDp, heightDp, config.corners)
                setImageViewBitmap(R.id.widget_cover_bg, bitmap)
                setViewVisibility(R.id.widget_cover_bg, View.VISIBLE)
            } else {
                setViewVisibility(R.id.widget_cover_bg, View.GONE)
            }

            // Texts.
            setViewVisibility(R.id.widget_eyebrow, if (fit.eyebrow) View.VISIBLE else View.GONE)
            setTextColor(R.id.widget_eyebrow, colors.accent)
            setTextColor(R.id.widget_title, colors.title)
            setTextColor(R.id.widget_artist, colors.subtitle)
            setTextColor(R.id.widget_album, colors.subtitle)
            setTextViewText(R.id.widget_title, state?.title ?: context.getString(R.string.widget_idle_title))
            setTextViewText(R.id.widget_artist, state?.artist ?: context.getString(R.string.widget_idle_subtitle))
            setViewVisibility(R.id.widget_artist, if (state == null || config.showArtist) View.VISIBLE else View.GONE)
            val album = state?.album.orEmpty()
            setTextViewText(R.id.widget_album, album)
            setViewVisibility(R.id.widget_album, if (fit.album && config.showAlbum && album.isNotBlank()) View.VISIBLE else View.GONE)

            // Cover thumbnail.
            setViewVisibility(R.id.widget_cover, if (showThumb) View.VISIBLE else View.GONE)
            if (state?.cover != null) setImageViewBitmap(R.id.widget_cover, state.cover)
            else setImageViewResource(R.id.widget_cover, R.drawable.widget_cover_placeholder)

            // Controls: what's wanted, then what fits.
            val wanted = WidgetLayouts.wantedControls(layout, config, likeAvailable = state?.liked != null)
                .filter { state != null || it == Control.Previous || it == Control.PlayPause || it == Control.Next }
            val shown = WidgetLayouts.fitControls(controlsWidthDp(layout, widthDp, showThumb), wanted)
            controlViews.forEach { (control, id) -> setViewVisibility(id, if (control in shown) View.VISIBLE else View.GONE) }

            val buttonBg = if (darkSurface) R.drawable.widget_button_bg_dark else R.drawable.widget_button_bg_light
            listOf(R.id.widget_shuffle, R.id.widget_previous, R.id.widget_next, R.id.widget_repeat, R.id.widget_like).forEach {
                setInt(it, "setBackgroundResource", buttonBg)
            }
            tint(R.id.widget_previous, colors.icon, true)
            tint(R.id.widget_next, colors.icon, true)
            val shuffleOn = state?.shuffle == true
            tint(R.id.widget_shuffle, if (shuffleOn) colors.accent else colors.icon, shuffleOn)
            val loop = state?.loop ?: LoopState.NONE
            setImageViewResource(R.id.widget_repeat, if (loop == LoopState.ONE) R.drawable.widget_ic_repeat_one else R.drawable.widget_ic_repeat)
            tint(R.id.widget_repeat, if (loop != LoopState.NONE) colors.accent else colors.icon, loop != LoopState.NONE)
            val liked = state?.liked == true
            setImageViewResource(R.id.widget_like, if (liked) R.drawable.widget_ic_heart_filled else R.drawable.widget_ic_heart)
            tint(R.id.widget_like, if (liked) colors.accent else colors.icon, true)

            setInt(R.id.widget_play_circle, "setColorFilter", colors.accent)
            val playing = state?.playing == true
            setImageViewResource(R.id.widget_play_icon, if (playing) R.drawable.widget_ic_pause else R.drawable.widget_ic_play)
            setInt(R.id.widget_play_icon, "setColorFilter", colors.onAccent)
            setContentDescription(R.id.widget_play_pause, context.getString(if (playing) R.string.widget_pause else R.string.widget_play))

            // Clicks: the widget opens the app; buttons act, or open the app while nothing is loaded.
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            setOnClickPendingIntent(R.id.widget_root, openApp)
            controlViews.forEach { (control, id) ->
                val intent = if (state == null) openApp else PendingIntent.getBroadcast(
                    context,
                    control.ordinal + 1,
                    Intent(context, WidgetActionReceiver::class.java).setAction(intentAction(control)),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                setOnClickPendingIntent(id, intent)
            }
        }
    }

    private fun RemoteViews.tint(viewId: Int, color: Int, active: Boolean) {
        setInt(viewId, "setColorFilter", color)
        setInt(viewId, "setImageAlpha", if (active) 255 else 150)
    }

    /** Room for the buttons in dp: the widget minus paddings, the thumbnail and (in a row) the text. */
    private fun controlsWidthDp(layout: WidgetLayout, widthDp: Float, thumb: Boolean): Float = when (layout) {
        WidgetLayout.Row -> widthDp - 12f - (if (thumb) 58f else 0f) - 96f
        WidgetLayout.Square -> widthDp - 28f
        WidgetLayout.Full -> widthDp - 28f - (if (thumb) 106f else 0f)
        WidgetLayout.Large -> widthDp - 32f
    } - 6f // the last button's trailing gap

    private fun layoutRes(layout: WidgetLayout) = when (layout) {
        WidgetLayout.Row -> R.layout.widget_mini_player
        WidgetLayout.Square -> R.layout.widget_square
        WidgetLayout.Full -> R.layout.widget_now_playing
        WidgetLayout.Large -> R.layout.widget_large
    }

    private fun shapeRes(corners: WidgetCorners) = when (corners) {
        WidgetCorners.None -> R.drawable.widget_shape_none
        WidgetCorners.Medium -> R.drawable.widget_shape_medium
        WidgetCorners.Large -> R.drawable.widget_shape_large
        WidgetCorners.System -> R.drawable.widget_shape_system
    }

    private fun glowRes(corners: WidgetCorners) = when (corners) {
        WidgetCorners.None -> R.drawable.widget_glow_none
        WidgetCorners.Medium -> R.drawable.widget_glow_medium
        WidgetCorners.Large -> R.drawable.widget_glow_large
        WidgetCorners.System -> R.drawable.widget_glow_system
    }

    private fun radiusPx(context: Context, corners: WidgetCorners): Float {
        val density = context.resources.displayMetrics.density
        return when (corners) {
            WidgetCorners.None -> 0f
            WidgetCorners.Medium -> 16f * density
            WidgetCorners.Large -> 28f * density
            WidgetCorners.System -> context.resources.getDimension(R.dimen.widget_radius_system)
        }
    }

    /** Material You's accent (Android 12+), else null. */
    private fun materialAccent(context: Context): Int? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) context.getColor(android.R.color.system_accent1_300) else null

    private const val OPAQUE = 0xFF000000.toInt()

    // ---- Cover bitmaps ----

    private data class BackgroundKey(val cover: Any?, val width: Int, val height: Int, val radius: Float)

    /** The last few cover backgrounds: a play/pause redraw must not re-render them. */
    private val backgrounds = object : LinkedHashMap<BackgroundKey, Bitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<BackgroundKey, Bitmap>?) = size > 4
    }

    private fun coverBackgroundBitmap(context: Context, state: NowPlaying, widthDp: Float, heightDp: Float, corners: WidgetCorners): Bitmap {
        val density = context.resources.displayMetrics.density
        var width = widthDp * density
        var height = heightDp * density
        var radius = radiusPx(context, corners)
        // RemoteViews carry the bitmap across processes: keep it small.
        val scale = minOf(1f, BACKGROUND_MAX_PX / max(width, height))
        width *= scale; height *= scale; radius *= scale
        val key = BackgroundKey(state.coverKey, width.roundToInt(), height.roundToInt(), radius)
        synchronized(backgrounds) {
            backgrounds[key]?.let { return it }
            val bitmap = state.coverSource!!.coverBackground(key.width, key.height, radius)
            backgrounds[key] = bitmap
            return bitmap
        }
    }

    /** Center-crops to [width]×[height] with rounded corners and darkens the bottom so text stays readable. */
    private fun Bitmap.coverBackground(width: Int, height: Int, radius: Float): Bitmap {
        val out = Bitmap.createBitmap(max(1, width), max(1, height), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val scale = max(w / this.width, h / this.height)
        val image = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(this@coverBackground, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((w - this@coverBackground.width * scale) / 2f, (h - this@coverBackground.height * scale) / 2f)
                })
            }
        }
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, image)
        val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, h * 0.25f, 0f, h, 0x22000000, 0xD9000000.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, shade)
        return out
    }

    private fun coverColorOf(bitmap: Bitmap): Int? {
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (small != bitmap) small.recycle()
        return WidgetPalette.dominantColor(pixels)
    }

    private suspend fun loadCover(context: Context, item: MediaItem): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val source = item.coverBytes?.let(::decodeSampled)
                ?: item.coverURL.takeIf { it.isNotBlank() }?.let { url ->
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .size(COVER_SOURCE_PX)
                        .allowHardware(false) // RemoteViews needs a software bitmap
                        .build()
                    (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
                }
            source?.squareCrop(COVER_SOURCE_PX)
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
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= COVER_SOURCE_PX) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Center-crops to a square no larger than [maxSize]. */
    private fun Bitmap.squareCrop(maxSize: Int): Bitmap {
        val size = minOf(maxSize, minOf(width, height))
        return roundedSquare(size, 0f)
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
