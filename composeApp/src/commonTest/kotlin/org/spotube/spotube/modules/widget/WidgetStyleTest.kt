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

import org.spotube.spotube.modules.widget.WidgetLayouts.Control
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WidgetStyleTest {
    @Test
    fun layoutFollowsSize() {
        assertEquals(WidgetLayout.Row, WidgetLayouts.forSize(320f, 60f))
        assertEquals(WidgetLayout.Square, WidgetLayouts.forSize(150f, 150f))
        assertEquals(WidgetLayout.Full, WidgetLayouts.forSize(320f, 140f))
        assertEquals(WidgetLayout.Large, WidgetLayouts.forSize(320f, 320f))
        assertEquals(WidgetLayout.Full, WidgetLayouts.forSize(320f, 190f))
    }

    @Test
    fun controlsDropLeastImportantFirst() {
        val all = WidgetLayouts.wantedControls(
            WidgetLayout.Full, WidgetConfig(showLike = true, showShuffleRepeat = true), likeAvailable = true)
        assertEquals(listOf(Control.Shuffle, Control.Previous, Control.PlayPause, Control.Next, Control.Repeat, Control.Like), all)
        assertEquals(all, WidgetLayouts.fitControls(400f, all))
        assertEquals(listOf(Control.Previous, Control.PlayPause, Control.Next, Control.Like), WidgetLayouts.fitControls(180f, all))
        assertEquals(listOf(Control.PlayPause), WidgetLayouts.fitControls(10f, all))
    }

    @Test
    fun likeHiddenWhenUnavailable() {
        val wanted = WidgetLayouts.wantedControls(WidgetLayout.Row, WidgetConfig(showLike = true), likeAvailable = false)
        assertTrue(Control.Like !in wanted)
    }

    @Test
    fun lightBackgroundGetsDarkText() {
        val light = WidgetPalette.resolve(WidgetConfig(background = WidgetBackground.Light), false, null, null)
        assertTrue(WidgetPalette.luminance(light.title) < 0.2f)
        val dark = WidgetPalette.resolve(WidgetConfig(background = WidgetBackground.Dark), false, null, null)
        assertTrue(WidgetPalette.luminance(dark.title) > 0.8f)
        assertTrue(dark.glow)
    }

    @Test
    fun opacityAndGlass() {
        val half = WidgetPalette.resolve(WidgetConfig(opacity = 50), true, null, null)
        assertEquals(128, half.background ushr 24)
        val glass = WidgetPalette.resolve(WidgetConfig(background = WidgetBackground.Glass), true, null, null)
        assertEquals(97, glass.background ushr 24)
        assertTrue(WidgetPalette.luminance(glass.title) > 0.8f) // see-through: light text
    }

    @Test
    fun coverAccentAndFallbacks() {
        val red = 0xFFD0201A.toInt()
        val cover = WidgetPalette.resolve(WidgetConfig(accent = WidgetAccent.Cover), true, red, null)
        assertEquals(red, cover.accent)
        val noCover = WidgetPalette.resolve(WidgetConfig(accent = WidgetAccent.Cover), true, null, null)
        assertEquals(WidgetAccent.Aurora.argb!!.toInt(), noCover.accent)
        val you = WidgetPalette.resolve(WidgetConfig(accent = WidgetAccent.MaterialYou), true, null, 0xFF336699.toInt())
        assertEquals(0xFF336699.toInt(), you.accent)
    }

    @Test
    fun dominantColorPrefersSaturatedPixels() {
        val pixels = IntArray(100) { if (it < 70) 0xFF808080.toInt() else 0xFFE02020.toInt() }
        val c = WidgetPalette.dominantColor(pixels)!!
        val r = c shr 16 and 0xFF; val g = c shr 8 and 0xFF
        assertTrue(r > g + 60, "expected a red-dominated color, got ${c.toUInt().toString(16)}")
        assertEquals(null, WidgetPalette.dominantColor(IntArray(0)))
    }

    @Test
    fun shortWidgetsDropOptionalPartsBeforeClipping() {
        assertEquals(false, WidgetLayouts.fit(WidgetLayout.Square, 150f).thumbnail)
        assertEquals(true, WidgetLayouts.fit(WidgetLayout.Square, 190f).thumbnail)
        val shortFull = WidgetLayouts.fit(WidgetLayout.Full, 120f)
        assertEquals(false, shortFull.eyebrow)
        assertEquals(false, shortFull.album)
        assertEquals(true, WidgetLayouts.fit(WidgetLayout.Full, 170f).album)
    }
}
