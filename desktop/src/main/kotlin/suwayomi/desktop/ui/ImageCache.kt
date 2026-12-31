package suwayomi.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap as SkiaBitmap
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.Rect as SkiaRect
import org.jetbrains.skia.Surface as SkiaSurface
import suwayomi.desktop.core.SuwayomiEngine

object DesktopImageCache {
    private const val MAX_THUMBS = 100
    @Volatile
    private var maxPages = 25
    private const val MAX_ICONS = 150

    private val thumbCache =
        object : LinkedHashMap<Int, ImageBitmap>(MAX_THUMBS, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImageBitmap>?): Boolean = size > MAX_THUMBS
        }

    private val pageCache =
        object : LinkedHashMap<String, ImageBitmap>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > maxPages
        }

    fun ensurePageCapacity(needed: Int) {
        val target = needed.coerceIn(25, 300)
        if (target > maxPages) {
            maxPages = target
        }
    }

    private val iconCache =
        object : LinkedHashMap<String, ImageBitmap>(MAX_ICONS, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > MAX_ICONS
        }

    @Synchronized
    fun getThumbnail(mangaId: Int): ImageBitmap? = thumbCache[mangaId]

    @Synchronized
    fun putThumbnail(
        mangaId: Int,
        bitmap: ImageBitmap,
    ) {
        thumbCache[mangaId] = bitmap
    }

    @Synchronized
    fun getPage(key: String): ImageBitmap? = pageCache[key]

    @Synchronized
    fun putPage(
        key: String,
        bitmap: ImageBitmap,
    ) {
        pageCache[key] = bitmap
    }

    @Synchronized
    fun getIcon(pkgName: String): ImageBitmap? = iconCache[pkgName]

    @Synchronized
    fun putIcon(
        pkgName: String,
        bitmap: ImageBitmap,
    ) {
        iconCache[pkgName] = bitmap
    }

    @Synchronized
    fun clearAll() {
        thumbCache.clear()
        pageCache.clear()
        iconCache.clear()
    }
}

private suspend fun decodeBytesToBitmap(bytes: ByteArray): ImageBitmap =
    withContext(Dispatchers.Default) {
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }

suspend fun decodePageToBitmap(
    bytes: ByteArray,
    cropBorders: Boolean,
): ImageBitmap =
    withContext(Dispatchers.Default) {
        val raw = SkiaImage.makeFromEncoded(bytes)
        val finalImg = if (cropBorders) cropImageBorders(raw) else raw
        finalImg.toComposeImageBitmap()
    }

private fun isMatchingBorderPixel(
    argb: Int,
    detectWhite: Boolean,
): Boolean {
    val a = (argb ushr 24) and 0xFF
    if (a < 16) return true
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return if (detectWhite) {
        r >= 235 && g >= 235 && b >= 235
    } else {
        r <= 20 && g <= 20 && b <= 20
    }
}

private fun detectEdgeBorderTone(
    bitmap: SkiaBitmap,
    horizontal: Boolean,
    fixedCoord: Int,
    length: Int,
): Boolean? {
    val step = (length / 60).coerceAtLeast(1)
    var samples = 0
    var whiteCount = 0
    var blackCount = 0
    var i = 0
    while (i < length) {
        val argb = if (horizontal) bitmap.getColor(i, fixedCoord) else bitmap.getColor(fixedCoord, i)
        if (isMatchingBorderPixel(argb, true)) whiteCount++
        if (isMatchingBorderPixel(argb, false)) blackCount++
        samples++
        i += step
    }
    if (samples == 0) return null
    val threshold = (samples * 0.90f).toInt()
    return when {
        whiteCount >= threshold -> true
        blackCount >= threshold -> false
        else -> null
    }
}

private fun isLineUniformBorder(
    bitmap: SkiaBitmap,
    horizontal: Boolean,
    fixedCoord: Int,
    length: Int,
    detectWhite: Boolean,
): Boolean {
    val step = (length / 80).coerceAtLeast(1)
    var samples = 0
    var matched = 0
    var i = 0
    while (i < length) {
        val argb = if (horizontal) bitmap.getColor(i, fixedCoord) else bitmap.getColor(fixedCoord, i)
        if (isMatchingBorderPixel(argb, detectWhite)) matched++
        samples++
        i += step
    }
    return samples > 0 && matched >= (samples * 0.97f).toInt()
}

private fun cropImageBorders(image: SkiaImage): SkiaImage {
    val w = image.width
    val h = image.height
    if (w < 48 || h < 48) return image

    val bmp = runCatching { SkiaBitmap.makeFromImage(image) }.getOrNull() ?: return image
    val maxCropX = (w * 0.35f).toInt()
    val maxCropY = (h * 0.35f).toInt()

    var left = 0
    detectEdgeBorderTone(bmp, horizontal = false, fixedCoord = 0, length = h)?.let { isWhite ->
        while (left < maxCropX && isLineUniformBorder(bmp, horizontal = false, fixedCoord = left, length = h, detectWhite = isWhite)) {
            left++
        }
    }

    var right = w - 1
    detectEdgeBorderTone(bmp, horizontal = false, fixedCoord = w - 1, length = h)?.let { isWhite ->
        while (right > w - 1 - maxCropX && isLineUniformBorder(bmp, horizontal = false, fixedCoord = right, length = h, detectWhite = isWhite)) {
            right--
        }
    }

    var top = 0
    detectEdgeBorderTone(bmp, horizontal = true, fixedCoord = 0, length = w)?.let { isWhite ->
        while (top < maxCropY && isLineUniformBorder(bmp, horizontal = true, fixedCoord = top, length = w, detectWhite = isWhite)) {
            top++
        }
    }

    var bottom = h - 1
    detectEdgeBorderTone(bmp, horizontal = true, fixedCoord = h - 1, length = w)?.let { isWhite ->
        while (bottom > h - 1 - maxCropY && isLineUniformBorder(bmp, horizontal = true, fixedCoord = bottom, length = w, detectWhite = isWhite)) {
            bottom--
        }
    }

    val newW = right - left + 1
    val newH = bottom - top + 1
    if (newW < (w * 0.25f).toInt().coerceAtLeast(32) || newH < (h * 0.25f).toInt().coerceAtLeast(32)) {
        return image
    }
    if (left <= 1 && top <= 1 && right >= w - 2 && bottom >= h - 2) {
        return image
    }
    return runCatching {
        val surface = SkiaSurface.makeRasterN32Premul(newW, newH)
        surface.canvas.drawImageRect(
            image,
            SkiaRect.makeLTRB(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat()),
            SkiaRect.makeWH(newW.toFloat(), newH.toFloat()),
        )
        surface.makeImageSnapshot()
    }.getOrDefault(image)
}

@Composable
fun ExtensionIconImage(
    pkgName: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(38.dp),
) {
    if (pkgName.isNullOrBlank()) {
        Box(
            modifier = modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Extension,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        return
    }

    var bitmap by remember(pkgName) { mutableStateOf(DesktopImageCache.getIcon(pkgName)) }

    LaunchedEffect(pkgName) {
        if (bitmap == null) {
            runCatching {
                val bytes = SuwayomiEngine.loadExtensionIconBytes(pkgName)
                decodeBytesToBitmap(bytes)
            }.onSuccess { decoded ->
                DesktopImageCache.putIcon(pkgName, decoded)
                bitmap = decoded
            }
        }
    }

    Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Extension,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun MangaCoverImage(
    mangaId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var bitmap by remember(mangaId) { mutableStateOf(DesktopImageCache.getThumbnail(mangaId)) }
    var failed by remember(mangaId) { mutableStateOf(false) }

    LaunchedEffect(mangaId) {
        if (bitmap == null) {
            failed = false
            runCatching {
                val bytes = SuwayomiEngine.loadThumbnailBytes(mangaId)
                decodeBytesToBitmap(bytes)
            }.onSuccess { decoded ->
                DesktopImageCache.putThumbnail(mangaId, decoded)
                bitmap = decoded
            }.onFailure {
                failed = true
            }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                )
            }

            failed -> {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(32.dp),
                )
            }

            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
fun ReaderPageImage(
    mangaId: Int,
    chapterId: Int,
    pageIndex: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth,
    useNativeAspectRatio: Boolean = false,
    cropBorders: Boolean = false,
) {
    val cacheKey = "$mangaId:$chapterId:$pageIndex:c${if (cropBorders) 1 else 0}"
    var bitmap by remember(cacheKey) { mutableStateOf(DesktopImageCache.getPage(cacheKey)) }
    var errorMsg by remember(cacheKey) { mutableStateOf<String?>(null) }

    LaunchedEffect(cacheKey) {
        if (bitmap == null) {
            errorMsg = null
            runCatching {
                val bytes = SuwayomiEngine.loadPageBytes(mangaId, chapterId, pageIndex)
                decodePageToBitmap(bytes, cropBorders)
            }.onSuccess { decoded ->
                DesktopImageCache.putPage(cacheKey, decoded)
                bitmap = decoded
            }.onFailure { err ->
                errorMsg = err.message ?: "Failed to load page"
            }
        }
    }

    val currentBitmap = bitmap
    if (useNativeAspectRatio) {
        if (currentBitmap != null) {
            val ratio = (currentBitmap.width.toFloat() / currentBitmap.height.toFloat()).coerceIn(0.05f, 10f)
            Image(
                bitmap = currentBitmap,
                contentDescription = "Page ${pageIndex + 1}",
                modifier = modifier.aspectRatio(ratio),
                contentScale = ContentScale.FillBounds,
            )
        } else {
            Box(
                modifier = modifier.height(420.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (errorMsg != null) {
                    Icon(
                        imageVector = Icons.Outlined.BrokenImage,
                        contentDescription = errorMsg,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            }
        }
        return
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        when {
            currentBitmap != null -> {
                Image(
                    bitmap = currentBitmap,
                    contentDescription = "Page ${pageIndex + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                )
            }

            errorMsg != null -> {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = errorMsg,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp),
                )
            }

            else -> {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
        }
    }
}
