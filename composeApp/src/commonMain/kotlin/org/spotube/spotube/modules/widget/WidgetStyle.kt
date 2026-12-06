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

package org.spotube.spotube.modules.widget

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// The home-screen widget's settings and the pure rules that turn them into a look. Android renders it
// (androidMain/.../widget); everything here is platform-free so it is unit-tested on the JVM.

@Serializable
enum class WidgetBackground { Dark, Light, System, Glass, Cover }

@Serializable
enum class WidgetAccent(val argb: Long?) {
    Aurora(0xFF8B7CFF), Ember(0xFFFF7A59), Lagoon(0xFF2DD4BF), Bloom(0xFFF472B6), Sky(0xFF60A5FA),

    /** Taken from the current cover. */
    Cover(null),

    /** The wallpaper colors of Android 12+ (Material You); Aurora before that. */
    MaterialYou(null),
}

@Serializable
enum class WidgetCorners { None, Medium, Large, System }

/** One widget's settings; each widget on the home screen has its own. */
@Serializable
data class WidgetConfig(
    val background: WidgetBackground = WidgetBackground.Dark,
    /** Background opacity, 0–100. */
    val opacity: Int = 100,
    val accent: WidgetAccent = WidgetAccent.Aurora,
    val corners: WidgetCorners = WidgetCorners.System,
    /** The cover fills the widget behind the text (darkened at the bottom). */
    val coverAsBackground: Boolean = false,
    val showCover: Boolean = true,
    val showArtist: Boolean = true,
    val showAlbum: Boolean = false,
    /** Heart button: saves the track to the library of the metadata plugin (Spotify). */
    val showLike: Boolean = false,
    val showShuffleRepeat: Boolean = false,
) {
    fun normalized(): WidgetConfig = copy(opacity = opacity.coerceIn(0, 100))
}

/** The arrangement a widget uses at a given size (Android passes the size; a resize re-renders). */
enum class WidgetLayout { Square, Row, Full, Large }

object WidgetLayouts {
    fun forSize(widthDp: Float, heightDp: Float): WidgetLayout = when {
        heightDp < 100f -> WidgetLayout.Row
        widthDp < 200f -> WidgetLayout.Square
        heightDp < LARGE_MIN_HEIGHT -> WidgetLayout.Full
        else -> WidgetLayout.Large
    }

    /** The Large layout (cover row above the buttons) needs this much height. */
    const val LARGE_MIN_HEIGHT = 200f

    /** Which optional parts still fit at [heightDp]: a short widget drops them before clipping. */
    data class Fit(val thumbnail: Boolean, val eyebrow: Boolean, val album: Boolean)

    fun fit(layout: WidgetLayout, heightDp: Float): Fit = when (layout) {
        // Square: padding + 56 cover + two text lines + buttons is about 180dp.
        WidgetLayout.Square -> Fit(thumbnail = heightDp >= 180f, eyebrow = false, album = false)
        WidgetLayout.Row -> Fit(thumbnail = true, eyebrow = false, album = false)
        // Full: the eyebrow needs about 140dp, the album line about 165dp.
        WidgetLayout.Full -> Fit(thumbnail = true, eyebrow = heightDp >= 140f, album = heightDp >= 165f)
        WidgetLayout.Large -> Fit(thumbnail = true, eyebrow = true, album = true)
    }

    /** Buttons a layout can show, in on-screen order. */
    enum class Control { Shuffle, Previous, PlayPause, Next, Repeat, Like }

    private const val PLAY_DP = 46
    private const val BUTTON_DP = 36
    private const val GAP_DP = 6

    /**
     * The controls that fit into [availableDp], dropping the least important first (shuffle/repeat, then like, then
     * previous, then next). Play/pause always stays.
     */
    fun fitControls(availableDp: Float, wanted: List<Control>): List<Control> {
        val dropOrder = listOf(Control.Repeat, Control.Shuffle, Control.Like, Control.Previous, Control.Next)
        var shown = wanted
        fun width(list: List<Control>) =
            list.sumOf { if (it == Control.PlayPause) PLAY_DP else BUTTON_DP } + GAP_DP * max(0, list.size - 1)
        for (drop in dropOrder) {
            if (width(shown) <= availableDp) break
            shown = shown - drop
        }
        return shown
    }

    fun wantedControls(layout: WidgetLayout, config: WidgetConfig, likeAvailable: Boolean): List<Control> {
        val like = config.showLike && likeAvailable
        return when (layout) {
            WidgetLayout.Square -> listOf(Control.PlayPause, Control.Next)
            WidgetLayout.Row -> listOfNotNull(Control.Like.takeIf { like }, Control.Previous, Control.PlayPause, Control.Next)
            WidgetLayout.Full, WidgetLayout.Large -> buildList {
                if (config.showShuffleRepeat) add(Control.Shuffle)
                add(Control.Previous)
                add(Control.PlayPause)
                add(Control.Next)
                if (config.showShuffleRepeat) add(Control.Repeat)
                if (like) add(Control.Like)
            }
        }
    }
}

/** Resolved ARGB colors (as Int) for one render. */
data class WidgetColors(
    /** Fill of the background layer, alpha included (opacity applied). */
    val background: Int,
    val title: Int,
    val subtitle: Int,
    val icon: Int,
    val accent: Int,
    val onAccent: Int,
    /** Draw the soft accent glow of the NOVA dark surface. */
    val glow: Boolean,
)

object WidgetPalette {
    private const val DARK = 0xFF14141C.toInt()
    private const val LIGHT = 0xFFF6F6FA.toInt()
    private const val TEXT_ON_DARK = 0xFFF4F4F8.toInt()
    private const val SUB_ON_DARK = 0xFFA8A8BA.toInt()
    private const val TEXT_ON_LIGHT = 0xFF15151D.toInt()
    private const val SUB_ON_LIGHT = 0xFF5F5F72.toInt()

    /**
     * @param coverColor the cover's main color, or null (no cover yet).
     * @param materialAccent the system accent on Android 12+, else null.
     */
    fun resolve(config: WidgetConfig, systemDark: Boolean, coverColor: Int?, materialAccent: Int?): WidgetColors {
        val c = config.normalized()
        val base = when (c.background) {
            WidgetBackground.Dark -> DARK
            WidgetBackground.Light -> LIGHT
            WidgetBackground.System -> if (systemDark) DARK else LIGHT
            WidgetBackground.Glass -> 0xFF000000.toInt()
            WidgetBackground.Cover -> coverColor?.let { mix(it, 0xFF000000.toInt(), 0.55f) } ?: DARK
        }
        val alphaScale = if (c.background == WidgetBackground.Glass) 0.38f else 1f
        val alpha = (255 * alphaScale * c.opacity / 100f).roundToInt().coerceIn(0, 255)
        // Text sits on the cover (always darkened) or on the background; a see-through background keeps light text.
        val darkSurface = c.coverAsBackground || luminance(base) < 0.45f || alpha < 110
        val accent = when (c.accent) {
            WidgetAccent.Cover -> coverColor?.let { vivid(it) } ?: WidgetAccent.Aurora.argb!!.toInt()
            WidgetAccent.MaterialYou -> materialAccent ?: WidgetAccent.Aurora.argb!!.toInt()
            else -> c.accent.argb!!.toInt()
        }
        return WidgetColors(
            background = (alpha shl 24) or (base and 0x00FFFFFF),
            title = if (darkSurface) TEXT_ON_DARK else TEXT_ON_LIGHT,
            subtitle = if (darkSurface) SUB_ON_DARK else SUB_ON_LIGHT,
            icon = if (darkSurface) TEXT_ON_DARK else TEXT_ON_LIGHT,
            accent = accent,
            onAccent = if (luminance(accent) > 0.5f) 0xFF0B0B10.toInt() else 0xFFFFFFFF.toInt(),
            glow = !c.coverAsBackground && c.background == WidgetBackground.Dark ||
                (!c.coverAsBackground && c.background == WidgetBackground.System && systemDark),
        )
    }

    /**
     * The cover's characteristic color from its pixels (ARGB): an average weighted towards saturated, mid-bright
     * pixels, so a colorful cover gives its color and not a muddy gray. Null for no pixels.
     */
    fun dominantColor(pixels: IntArray): Int? {
        if (pixels.isEmpty()) return null
        var r = 0.0; var g = 0.0; var b = 0.0; var total = 0.0
        for (p in pixels) {
            val pr = (p shr 16 and 0xFF) / 255.0
            val pg = (p shr 8 and 0xFF) / 255.0
            val pb = (p and 0xFF) / 255.0
            val mx = max(pr, max(pg, pb)); val mn = min(pr, min(pg, pb))
            val saturation = if (mx == 0.0) 0.0 else (mx - mn) / mx
            val midness = 1.0 - kotlin.math.abs(mx - 0.6) // prefer neither black nor blown-out
            val w = 0.02 + saturation * saturation * midness
            r += pr * w; g += pg * w; b += pb * w; total += w
        }
        fun ch(v: Double) = (v / total * 255).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    /** Relative luminance 0..1 (sRGB approximation, good enough for picking black or white text). */
    fun luminance(argb: Int): Float {
        val r = (argb shr 16 and 0xFF) / 255f
        val g = (argb shr 8 and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    /** Lifts a muted cover color so it works as a button color. */
    private fun vivid(argb: Int): Int {
        val l = luminance(argb)
        return when {
            l < 0.25f -> mix(argb, 0xFFFFFFFF.toInt(), 0.35f)
            l > 0.8f -> mix(argb, 0xFF000000.toInt(), 0.25f)
            else -> argb
        }
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = ((a shr shift and 0xFF) * (1 - t) + (b shr shift and 0xFF) * t).roundToInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
