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

package org.spotube.spotube.core.audioplayer

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Volume conversions between the app (0..1) and libvlc.
 *
 * libvlc takes an integer percent (100 = unchanged) and reports volume changes as a float where 1.0 = 100 %.
 * On Windows (mmdevice) a report also arrives for every change of the app's session volume in the system mixer,
 * and while the audio output is being torn down or recreated between tracks the reported value is not the user's
 * volume. Those reports must never become the app volume, or the slider (and, after the next write, the real
 * volume) drops to zero.
 */
internal object VlcVolume {
    /** Smallest difference between a VLC report and the app volume that counts as a real change. */
    private const val EPSILON = 0.005f

    fun toVlc(volume: Float): Int = (volume.coerceIn(0f, 1f) * 100f).roundToInt()

    /**
     * The app volume a VLC report stands for, or null when the report must be ignored: not a valid volume, or sent
     * while no track is playing or paused (the audio output is being created or destroyed), or no real change.
     */
    fun fromReport(raw: Float, current: Float, playerState: PlayerState): Float? {
        if (raw.isNaN() || raw < 0f) return null
        if (playerState != PlayerState.PLAYING && playerState != PlayerState.PAUSED) return null
        val volume = raw.coerceIn(0f, 1f)
        return volume.takeIf { abs(it - current) > EPSILON }
    }
}
