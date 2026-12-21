/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.core.ui.theming

import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.math.roundToInt

/** Only the resized copy lives in NOVA's data directory. No paths or image bytes enter synced settings. */
internal class DesktopWallpaperStore(
    private val scope: CoroutineScope,
    private val directory: Path
) : DesktopWallpaper {
    private val target = directory.resolve("desktop-background.jpg")
    private val current = MutableStateFlow(WallpaperState(busy = true))
    override val state = current.asStateFlow()
    private val mutex = Mutex()

    init {
        change {
            if (Files.exists(target)) readImage(target, MAX_EDGE.toLong() * MAX_EDGE).decodeToImageBitmap()
            else null
        }
    }

    override fun choose(file: PlatformFile) = change {
        val bytes = resizeWallpaper(readImage(Path.of(file.path), MAX_SOURCE_PIXELS))
        val image = bytes.decodeToImageBitmap()
        Files.createDirectories(directory)
        val tmp = Files.createTempFile(directory, "background-", ".tmp")
        try {
            Files.write(tmp, bytes)
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(tmp)
        }
        image
    }

    override fun reset() = change {
        Files.deleteIfExists(target)
        null
    }

    private fun change(operation: () -> androidx.compose.ui.graphics.ImageBitmap?) {
        scope.launch(Dispatchers.IO) {
            mutex.withLock {
                current.value = current.value.copy(busy = true, failed = false)
                try {
                    current.value = WallpaperState(image = operation())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    current.value = current.value.copy(busy = false, failed = true)
                }
            }
        }
    }
}

private const val MAX_EDGE = 2560
private const val MAX_SOURCE_PIXELS = 32_000_000L
private const val MAX_BYTES = 20 * 1024 * 1024

private fun readImage(path: Path, maxPixels: Long): ByteArray {
    require(Files.isRegularFile(path) && Files.size(path) in 1L..MAX_BYTES.toLong())
    val bytes = Files.newInputStream(path).use { it.readNBytes(MAX_BYTES + 1) }
    require(bytes.size <= MAX_BYTES)
    Image.makeFromEncoded(bytes).use { image ->
        require(image.width.toLong() * image.height in 1L..maxPixels)
    }
    return bytes
}

internal fun resizeWallpaper(bytes: ByteArray): ByteArray = Image.makeFromEncoded(bytes).use { image ->
    val scale = (MAX_EDGE.toFloat() / maxOf(image.width, image.height)).coerceAtMost(1f)
    val width = (image.width * scale).roundToInt().coerceAtLeast(1)
    val height = (image.height * scale).roundToInt().coerceAtLeast(1)
    Surface.makeRasterN32Premul(width, height).use { surface ->
        surface.canvas.drawImageRect(
            image, Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
            Rect.makeWH(width.toFloat(), height.toFloat()),
            FilterMipmap(FilterMode.LINEAR, MipmapMode.NONE), null, true)
        surface.makeImageSnapshot().use { snapshot ->
            checkNotNull(snapshot.encodeToData(EncodedImageFormat.JPEG, 90)).use { it.bytes }
        }
    }
}
