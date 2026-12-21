/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.core.ui.theming

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.StateFlow

internal data class WallpaperState(
    val image: ImageBitmap? = null,
    val busy: Boolean = false,
    val failed: Boolean = false
)

internal interface DesktopWallpaper {
    val state: StateFlow<WallpaperState>
    fun choose(file: PlatformFile)
    fun reset()
}

internal val LocalDesktopWallpaper = staticCompositionLocalOf<DesktopWallpaper?> { null }
