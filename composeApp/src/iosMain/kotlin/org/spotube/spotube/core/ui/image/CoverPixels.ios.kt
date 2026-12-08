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

package org.spotube.spotube.core.ui.image

import coil3.Image
import coil3.toBitmap

actual fun sampleCoverPixels(image: Image, grid: Int): IntArray? {
    val bitmap = image.toBitmap()
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    val xs = sampleCoordinates(bitmap.width, grid)
    val ys = sampleCoordinates(bitmap.height, grid)
    return IntArray(grid * grid) { i -> bitmap.getColor(xs[i % grid], ys[i / grid]) }
}
