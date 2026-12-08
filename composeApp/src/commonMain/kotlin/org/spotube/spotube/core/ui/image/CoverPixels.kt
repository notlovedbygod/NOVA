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

/** Side of the sampling grid: enough pixels for a cover's color, cheap enough to run on every track change. */
const val COVER_SAMPLE_GRID = 24

/**
 * ARGB pixels of [image] sampled on a [grid] × [grid] grid (nearest pixel, no scaling pass), for picking the
 * cover's color. Null when the image has no pixels or can't be read. Call off the main thread.
 */
expect fun sampleCoverPixels(image: Image, grid: Int = COVER_SAMPLE_GRID): IntArray?

/** Grid coordinates shared by the platform implementations: the centre of each of [grid] cells along [size]. */
internal fun sampleCoordinates(size: Int, grid: Int): IntArray =
    IntArray(grid) { i -> ((i + 0.5f) * size / grid).toInt().coerceIn(0, size - 1) }
