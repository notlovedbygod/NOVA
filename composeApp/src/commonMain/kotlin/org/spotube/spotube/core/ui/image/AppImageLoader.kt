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

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache

/**
 * Decoded covers kept in RAM. Coil's default is a share of the max heap (about 200 MB with the
 * desktop's 1 GB ceiling), which made the app's memory climb while browsing. Covers that drop out
 * are re-read from Coil's disk cache, so this costs a decode, not a download.
 */
const val IMAGE_MEMORY_CACHE_BYTES: Long = 64L * 1024 * 1024

fun newAppImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizeBytes(IMAGE_MEMORY_CACHE_BYTES).build() }
        .build()
