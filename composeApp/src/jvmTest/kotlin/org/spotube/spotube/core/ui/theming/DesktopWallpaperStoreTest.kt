/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.core.ui.theming

import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class DesktopWallpaperStoreTest {
    @Test
    fun resizedCopySurvivesBadReplacementAndRestartUntilReset() = runBlocking {
        withTimeout(15_000) {
            val dir = Files.createTempDirectory("nova-wallpaper")
            val source = dir.resolve("source.png")
            try {
                val store = DesktopWallpaperStore(this, dir)
                assertNull(store.state.first { !it.busy }.image)
                Surface.makeRasterN32Premul(3200, 400).use { surface ->
                    surface.canvas.clear(0xFF0077AA.toInt())
                    surface.makeImageSnapshot().use { image ->
                        image.encodeToData(EncodedImageFormat.PNG)?.use { Files.write(source, it.bytes) }
                    }
                }

                store.choose(PlatformFile(source.toString()))
                val loaded = store.state.first { !it.busy && (it.image != null || it.failed) }
                assertFalse(loaded.failed)
                assertEquals(2560, loaded.image?.width)
                assertEquals(320, loaded.image?.height)

                Files.write(source, byteArrayOf(1, 2, 3))
                store.choose(PlatformFile(source.toString()))
                assertEquals(loaded.image, store.state.first { it.failed }.image)
                val restored = DesktopWallpaperStore(this, dir)
                assertEquals(2560, restored.state.first { !it.busy }.image?.width)

                restored.reset()
                restored.state.first { !it.busy && it.image == null }
                val reset = DesktopWallpaperStore(this, dir).state.first { !it.busy }
                assertFalse(reset.failed)
                assertNull(reset.image)
            } finally {
                Files.deleteIfExists(source)
                Files.deleteIfExists(dir.resolve("desktop-background.jpg"))
                Files.deleteIfExists(dir)
            }
        }
    }
}
