package suwayomi.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.ReaderBackground
import suwayomi.desktop.core.ReaderMode
import suwayomi.desktop.core.ReaderPreloadMode
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr

private fun detectImageExtension(bytes: ByteArray): String =
    when {
        bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() -> "png"

        bytes.size >= 12 &&
            bytes[0] == 0x52.toByte() &&
            bytes[1] == 0x49.toByte() &&
            bytes[8] == 0x57.toByte() &&
            bytes[9] == 0x45.toByte() -> "webp"

        bytes.size >= 6 &&
            bytes[0] == 0x47.toByte() &&
            bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() -> "gif"

        else -> "jpg"
    }

private fun doublePagePair(
    page: Int,
    pageCount: Int,
    shift: Boolean,
): Pair<Int, Int?> {
    if (pageCount <= 0) return 0 to null
    val clamped = page.coerceIn(0, pageCount - 1)
    if (shift) {
        if (clamped == 0) return 0 to null
        val first = if (clamped % 2 == 1) clamped else clamped - 1
        val second = (first + 1).takeIf { it < pageCount }
        return first to second
    }
    val first = (clamped / 2) * 2
    val second = (first + 1).takeIf { it < pageCount }
    return first to second
}

private fun nextDoublePage(
    page: Int,
    pageCount: Int,
    shift: Boolean,
): Int? {
    val (first, second) = doublePagePair(page, pageCount, shift)
    val next = if (second != null) second + 1 else first + 1
    return next.takeIf { it < pageCount }
}

private fun prevDoublePage(
    page: Int,
    pageCount: Int,
    shift: Boolean,
): Int? {
    val (first, _) = doublePagePair(page, pageCount, shift)
    if (first <= 0) return null
    return if (shift && first == 1) 0 else (first - 2).coerceAtLeast(0)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ReaderScreen(
    session: ReaderSession,
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    onChangeChapter: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val chapter = session.chapters[session.currentChapterIndexInList]
    var pageCount by remember(chapter.id) { mutableStateOf(0) }
    var loading by remember(chapter.id) { mutableStateOf(true) }
    var errorMsg by remember(chapter.id) { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(DesktopPreferences.readerMode) }
    var currentPage by remember(chapter.id) { mutableStateOf(chapter.lastPageRead.coerceAtLeast(0)) }
    var zoom by remember { mutableStateOf(1.0f) }
    var showTopBar by remember { mutableStateOf(true) }
    var showColorPanel by remember { mutableStateOf(false) }
    var autoScrollEnabled by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableStateOf(2) } // 1=Slow, 2=Medium, 3=Fast
    var saveStatus by remember { mutableStateOf<String?>(null) }
    var preloadedCount by remember(chapter.id) { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val cropBorders = DesktopPreferences.readerCropBorders
    val doublePageShift = DesktopPreferences.readerDoublePageShift
    val incognito = DesktopPreferences.incognitoMode
    val preloadMode = DesktopPreferences.readerPreloadMode

    val bgColor =
        when (DesktopPreferences.readerBackground) {
            ReaderBackground.BLACK -> Color(0xFF000000)
            ReaderBackground.DARK_GRAY -> Color(0xFF1A1B1E)
            ReaderBackground.WHITE -> Color(0xFFFFFFFF)
        }
    val overlayTextColor = if (DesktopPreferences.readerBackground == ReaderBackground.WHITE) Color.Black else Color.White
    val isDoubleMode = mode == ReaderMode.DOUBLE_LTR || mode == ReaderMode.DOUBLE_RTL

    fun goNextPage(): Boolean =
        if (isDoubleMode) {
            val next = nextDoublePage(currentPage, pageCount, doublePageShift)
            if (next != null) {
                currentPage = next
                true
            } else {
                false
            }
        } else if (currentPage + 1 < pageCount) {
            currentPage += 1
            true
        } else {
            false
        }

    fun goPrevPage(): Boolean =
        if (isDoubleMode) {
            val prev = prevDoublePage(currentPage, pageCount, doublePageShift)
            if (prev != null) {
                currentPage = prev
                true
            } else {
                false
            }
        } else if (currentPage > 0) {
            currentPage -= 1
            true
        } else {
            false
        }

    LaunchedEffect(saveStatus) {
        if (saveStatus != null) {
            delay(3000L)
            saveStatus = null
        }
    }

    LaunchedEffect(chapter.id) {
        loading = true
        errorMsg = null
        autoScrollEnabled = false
        runCatching {
            SuwayomiEngine.prepareChapterPages(chapter.id)
        }.onSuccess { prepared ->
            pageCount = prepared.pageCount.coerceAtLeast(0)
            if (currentPage >= pageCount) currentPage = 0
        }.onFailure { err ->
            errorMsg = err.message ?: "Gagal memuat halaman chapter"
        }
        loading = false
        runCatching { focusRequester.requestFocus() }
    }

    // Save reading progress (unless Incognito)
    LaunchedEffect(currentPage, pageCount, chapter.id, incognito) {
        if (pageCount > 0 && !incognito) {
            SuwayomiEngine.saveChapterProgress(session.manga.id, chapter.index, currentPage)
        }
    }

    // Preload pages according to DesktopPreferences.readerPreloadMode
    LaunchedEffect(
        chapter.id,
        pageCount,
        cropBorders,
        preloadMode,
        if (preloadMode == ReaderPreloadMode.ALL_CHAPTER) 0 else currentPage,
    ) {
        if (pageCount <= 0) return@LaunchedEffect
        val isAllChapter = preloadMode == ReaderPreloadMode.ALL_CHAPTER
        val indicesToPreload =
            if (isAllChapter) {
                DesktopImageCache.ensurePageCapacity(pageCount + 10)
                val start = currentPage.coerceIn(0, pageCount - 1)
                ((start until pageCount) + (start - 1 downTo 0)).toList()
            } else {
                val ahead = preloadMode.count
                DesktopImageCache.ensurePageCapacity(ahead + 15)
                (1..ahead).map { currentPage + it }.filter { it in 0 until pageCount }
            }

        if (isAllChapter) {
            preloadedCount =
                (0 until pageCount).count { idx ->
                    DesktopImageCache.getPage("${session.manga.id}:${chapter.id}:$idx:c${if (cropBorders) 1 else 0}") != null
                }
        } else {
            preloadedCount = 0
        }

        withContext(Dispatchers.IO) {
            val sem = Semaphore(if (isAllChapter) 3 else 2)
            coroutineScope {
                indicesToPreload.map { idx ->
                    async {
                        sem.withPermit {
                            val key = "${session.manga.id}:${chapter.id}:$idx:c${if (cropBorders) 1 else 0}"
                            if (DesktopImageCache.getPage(key) == null) {
                                runCatching {
                                    val bytes = SuwayomiEngine.loadPageBytes(session.manga.id, chapter.id, idx)
                                    val bmp = decodePageToBitmap(bytes, cropBorders)
                                    DesktopImageCache.putPage(key, bmp)
                                }
                            }
                            if (isAllChapter) {
                                val done =
                                    (0 until pageCount).count { p ->
                                        DesktopImageCache.getPage("${session.manga.id}:${chapter.id}:$p:c${if (cropBorders) 1 else 0}") != null
                                    }
                                withContext(Dispatchers.Main) { preloadedCount = done }
                            }
                        }
                    }
                }.awaitAll()
            }
        }
    }

    // Auto-scroll loop for Webtoon mode
    LaunchedEffect(autoScrollEnabled, autoScrollSpeed, mode) {
        if (autoScrollEnabled && mode == ReaderMode.WEBTOON) {
            val delta =
                when (autoScrollSpeed) {
                    1 -> 2.0f
                    3 -> 7.0f
                    else -> 4.0f
                }
            while (autoScrollEnabled && mode == ReaderMode.WEBTOON) {
                listState.scrollBy(delta)
                delay(16L)
            }
        }
    }

    val hasPrevChapter = session.currentChapterIndexInList < session.chapters.lastIndex
    val hasNextChapter = session.currentChapterIndexInList > 0

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(bgColor)
                .focusRequester(focusRequester)
                .focusable()
                .onPointerEvent(PointerEventType.Scroll) { event ->
                    if (event.keyboardModifiers.isCtrlPressed) {
                        val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                        if (deltaY != 0f) {
                            val step = if (deltaY < 0f) 0.12f else -0.12f
                            zoom = (zoom + step).coerceIn(0.5f, 2.5f)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.Escape -> {
                                onClose()
                                true
                            }

                            Key.F11 -> {
                                onToggleFullscreen()
                                true
                            }

                            Key.H -> {
                                showTopBar = !showTopBar
                                true
                            }

                            Key.Equals, Key.Plus, Key.NumPadAdd -> {
                                zoom = (zoom + 0.15f).coerceAtMost(2.5f)
                                true
                            }

                            Key.Minus, Key.NumPadSubtract -> {
                                zoom = (zoom - 0.15f).coerceAtLeast(0.5f)
                                true
                            }

                            Key.Zero, Key.NumPad0 -> {
                                zoom = 1.0f
                                true
                            }

                            Key.LeftBracket -> {
                                if (hasPrevChapter) {
                                    onChangeChapter(session.currentChapterIndexInList + 1)
                                    true
                                } else {
                                    false
                                }
                            }

                            Key.RightBracket -> {
                                if (hasNextChapter) {
                                    onChangeChapter(session.currentChapterIndexInList - 1)
                                    true
                                } else {
                                    false
                                }
                            }

                            Key.PageDown, Key.DirectionDown -> {
                                if (mode == ReaderMode.WEBTOON) {
                                    scope.launch { listState.animateScrollBy(600f) }
                                    true
                                } else {
                                    goNextPage()
                                }
                            }

                            Key.PageUp, Key.DirectionUp -> {
                                if (mode == ReaderMode.WEBTOON) {
                                    scope.launch { listState.animateScrollBy(-600f) }
                                    true
                                } else {
                                    goPrevPage()
                                }
                            }

                            Key.DirectionRight, Key.Spacebar -> {
                                when (mode) {
                                    ReaderMode.WEBTOON -> {
                                        scope.launch { listState.animateScrollBy(650f) }
                                        true
                                    }

                                    ReaderMode.SINGLE_LTR, ReaderMode.DOUBLE_LTR -> goNextPage()

                                    ReaderMode.SINGLE_RTL, ReaderMode.DOUBLE_RTL -> goPrevPage()
                                }
                            }

                            Key.DirectionLeft -> {
                                when (mode) {
                                    ReaderMode.WEBTOON -> {
                                        scope.launch { listState.animateScrollBy(-650f) }
                                        true
                                    }

                                    ReaderMode.SINGLE_LTR, ReaderMode.DOUBLE_LTR -> goPrevPage()

                                    ReaderMode.SINGLE_RTL, ReaderMode.DOUBLE_RTL -> goNextPage()
                                }
                            }

                            else -> false
                        }
                    } else {
                        false
                    }
                },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showTopBar) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onClose) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tutup Reader")
                                }
                                Column {
                                    Text(session.manga.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text =
                                            chapter.name +
                                                (
                                                    if (pageCount > 0 && DesktopPreferences.readerShowPageNumber) {
                                                        "  •  Hal ${currentPage + 1} / $pageCount"
                                                    } else {
                                                        ""
                                                    }
                                                ) +
                                                (if (incognito) "  •  Incognito" else "") +
                                                (
                                                    if (preloadMode == ReaderPreloadMode.ALL_CHAPTER && pageCount > 0 && preloadedCount < pageCount) {
                                                        "  •  Preload $preloadedCount/$pageCount"
                                                    } else {
                                                        ""
                                                    }
                                                ) +
                                                (if (saveStatus != null) "  •  $saveStatus" else "  •  [F11] Fullscreen, [H] Hide, [Ctrl+Scroll] Zoom"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (saveStatus != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.5f) }) {
                                    Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out")
                                }
                                TextButton(onClick = { zoom = 1.0f }) {
                                    Text("${(zoom * 100).toInt()}%")
                                }
                                IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(2.5f) }) {
                                    Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In")
                                }
                                FilterChip(
                                    selected = mode == ReaderMode.WEBTOON,
                                    onClick = {
                                        mode = ReaderMode.WEBTOON
                                        DesktopPreferences.updateReaderMode(ReaderMode.WEBTOON)
                                    },
                                    label = { Text("Webtoon") },
                                )
                                if (mode == ReaderMode.WEBTOON) {
                                    FilterChip(
                                        selected = DesktopPreferences.readerSeamlessWebtoon,
                                        onClick = {
                                            DesktopPreferences.updateReaderSeamlessWebtoon(!DesktopPreferences.readerSeamlessWebtoon)
                                        },
                                        label = { Text(tr("Gapless", "Tanpa Celah")) },
                                    )
                                    IconButton(onClick = { autoScrollEnabled = !autoScrollEnabled }) {
                                        Icon(
                                            imageVector = if (autoScrollEnabled) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Auto-Scroll Webtoon",
                                            tint = if (autoScrollEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    if (autoScrollEnabled) {
                                        TextButton(onClick = { autoScrollSpeed = (autoScrollSpeed % 3) + 1 }) {
                                            Text(when (autoScrollSpeed) { 1 -> "1x"; 3 -> "3x"; else -> "2x" })
                                        }
                                    }
                                }
                                FilterChip(
                                    selected = mode == ReaderMode.SINGLE_LTR,
                                    onClick = {
                                        mode = ReaderMode.SINGLE_LTR
                                        DesktopPreferences.updateReaderMode(ReaderMode.SINGLE_LTR)
                                    },
                                    label = { Text("1H LTR") },
                                )
                                FilterChip(
                                    selected = mode == ReaderMode.SINGLE_RTL,
                                    onClick = {
                                        mode = ReaderMode.SINGLE_RTL
                                        DesktopPreferences.updateReaderMode(ReaderMode.SINGLE_RTL)
                                    },
                                    label = { Text("1H RTL") },
                                )
                                FilterChip(
                                    selected = mode == ReaderMode.DOUBLE_LTR,
                                    onClick = {
                                        mode = ReaderMode.DOUBLE_LTR
                                        DesktopPreferences.updateReaderMode(ReaderMode.DOUBLE_LTR)
                                    },
                                    label = { Text("2H LTR") },
                                )
                                FilterChip(
                                    selected = mode == ReaderMode.DOUBLE_RTL,
                                    onClick = {
                                        mode = ReaderMode.DOUBLE_RTL
                                        DesktopPreferences.updateReaderMode(ReaderMode.DOUBLE_RTL)
                                    },
                                    label = { Text("2H RTL") },
                                )
                                if (isDoubleMode) {
                                    FilterChip(
                                        selected = doublePageShift,
                                        onClick = { DesktopPreferences.updateReaderDoublePageShift(!doublePageShift) },
                                        label = { Text(tr("Shift +1", "Geser +1")) },
                                    )
                                }
                                IconButton(
                                    enabled = pageCount > 0,
                                    onClick = {
                                        val pageToSave = currentPage
                                        scope.launch {
                                            runCatching {
                                                val bytes = SuwayomiEngine.loadPageBytes(session.manga.id, chapter.id, pageToSave)
                                                val ext = detectImageExtension(bytes)
                                                val safeTitle = session.manga.title.replace(Regex("[^a-zA-Z0-9._ -]"), "_").take(40).trim()
                                                val defaultName = "${safeTitle}_Ch${chapter.index}_P${pageToSave + 1}.$ext"
                                                val targetFile =
                                                    withContext(Dispatchers.IO) {
                                                        val dialog = FileDialog(null as Frame?, "Simpan Halaman ${pageToSave + 1}", FileDialog.SAVE)
                                                        dialog.file = defaultName
                                                        dialog.isVisible = true
                                                        if (dialog.directory != null && dialog.file != null) {
                                                            File(dialog.directory, dialog.file)
                                                        } else {
                                                            null
                                                        }
                                                    }
                                                if (targetFile != null) {
                                                    withContext(Dispatchers.IO) { targetFile.writeBytes(bytes) }
                                                    saveStatus = "Tersimpan: ${targetFile.name}"
                                                }
                                            }.onFailure { err ->
                                                saveStatus = "Gagal simpan: ${err.message}"
                                            }
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Simpan Halaman")
                                }
                                IconButton(onClick = { showColorPanel = !showColorPanel }) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = "Pengaturan Reader (Brightness, Crop Borders, Incognito)",
                                        tint = if (showColorPanel || cropBorders || incognito) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(onClick = onToggleFullscreen) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                        contentDescription = "Fullscreen (F11)",
                                    )
                                }
                                OutlinedButton(
                                    enabled = hasPrevChapter,
                                    onClick = { onChangeChapter(session.currentChapterIndexInList + 1) },
                                ) {
                                    Text("Prev")
                                }
                                OutlinedButton(
                                    enabled = hasNextChapter,
                                    onClick = { onChangeChapter(session.currentChapterIndexInList - 1) },
                                ) {
                                    Text("Next")
                                }
                            }
                        }

                        if (showColorPanel) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Brightness: ${(DesktopPreferences.readerBrightness * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                                    Slider(
                                        value = DesktopPreferences.readerBrightness,
                                        onValueChange = { DesktopPreferences.updateReaderBrightness(it) },
                                        valueRange = 0.3f..1.0f,
                                        modifier = Modifier.width(150.dp),
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Warm Tint", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = DesktopPreferences.readerWarmTint,
                                        onCheckedChange = { DesktopPreferences.updateReaderWarmTint(it) },
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Crop Borders", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = cropBorders,
                                        onCheckedChange = { DesktopPreferences.updateReaderCropBorders(it) },
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Incognito", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = incognito,
                                        onCheckedChange = { DesktopPreferences.updateIncognitoMode(it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when {
                loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text("Memuat daftar halaman...", color = overlayTextColor)
                        }
                    }
                }

                errorMsg != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                    }
                }

                pageCount == 0 -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Tidak ada halaman ditemukan.", color = overlayTextColor)
                    }
                }

                mode == ReaderMode.WEBTOON -> {
                    val seamless = DesktopPreferences.readerSeamlessWebtoon
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val baseFraction = DesktopPreferences.readerWidthPercent / 100f
                        val targetWidth = (maxWidth * (baseFraction * zoom).coerceIn(0.35f, 1.0f))
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (seamless) 0.dp else 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            items(pageCount) { index ->
                                LaunchedEffect(index) {
                                    currentPage = index
                                }
                                ReaderPageImage(
                                    mangaId = session.manga.id,
                                    chapterId = chapter.id,
                                    pageIndex = index,
                                    modifier = Modifier.width(targetWidth),
                                    contentScale = ContentScale.FillWidth,
                                    useNativeAspectRatio = true,
                                    cropBorders = cropBorders,
                                )
                            }
                        }
                    }
                }

                mode == ReaderMode.DOUBLE_LTR || mode == ReaderMode.DOUBLE_RTL -> {
                    val isRtl = mode == ReaderMode.DOUBLE_RTL
                    val (firstIdx, secondIdx) = doublePagePair(currentPage, pageCount, doublePageShift)
                    val leftIdx = if (isRtl) secondIdx else firstIdx
                    val rightIdx = if (isRtl) firstIdx else secondIdx
                    val canNext = nextDoublePage(currentPage, pageCount, doublePageShift) != null
                    val canPrev = prevDoublePage(currentPage, pageCount, doublePageShift) != null

                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .graphicsLayer(scaleX = zoom, scaleY = zoom),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (leftIdx != null) {
                                ReaderPageImage(
                                    mangaId = session.manga.id,
                                    chapterId = chapter.id,
                                    pageIndex = leftIdx,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentScale = ContentScale.Fit,
                                    cropBorders = cropBorders,
                                )
                            }
                            if (rightIdx != null) {
                                ReaderPageImage(
                                    mangaId = session.manga.id,
                                    chapterId = chapter.id,
                                    pageIndex = rightIdx,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentScale = ContentScale.Fit,
                                    cropBorders = cropBorders,
                                )
                            }
                        }

                        if (showTopBar) {
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    enabled = if (isRtl) canNext else canPrev,
                                    onClick = { if (isRtl) goNextPage() else goPrevPage() },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                    Text(if (isRtl) "Berikutnya" else "Sebelumnya")
                                }
                                if (DesktopPreferences.readerShowPageNumber) {
                                    val rangeLabel = if (secondIdx != null) "${firstIdx + 1}-${secondIdx + 1}" else "${firstIdx + 1}"
                                    Text("$rangeLabel / $pageCount", color = overlayTextColor)
                                }
                                OutlinedButton(
                                    enabled = if (isRtl) canPrev else canNext,
                                    onClick = { if (isRtl) goPrevPage() else goNextPage() },
                                ) {
                                    Text(if (isRtl) "Sebelumnya" else "Berikutnya")
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ReaderPageImage(
                            mangaId = session.manga.id,
                            chapterId = chapter.id,
                            pageIndex = currentPage,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                                    .graphicsLayer(scaleX = zoom, scaleY = zoom),
                            contentScale = ContentScale.Fit,
                            cropBorders = cropBorders,
                        )

                        if (showTopBar) {
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val isRtl = mode == ReaderMode.SINGLE_RTL
                                OutlinedButton(
                                    enabled = if (isRtl) currentPage < pageCount - 1 else currentPage > 0,
                                    onClick = { scope.launch { if (isRtl) currentPage++ else currentPage-- } },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                    Text(if (isRtl) "Berikutnya" else "Sebelumnya")
                                }
                                if (DesktopPreferences.readerShowPageNumber) {
                                    Text("${currentPage + 1} / $pageCount", color = overlayTextColor)
                                }
                                OutlinedButton(
                                    enabled = if (isRtl) currentPage > 0 else currentPage < pageCount - 1,
                                    onClick = { scope.launch { if (isRtl) currentPage-- else currentPage++ } },
                                ) {
                                    Text(if (isRtl) "Sebelumnya" else "Berikutnya")
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Brightness Dimming Overlay (non-blocking visual tint)
        val dimAlpha = (1f - DesktopPreferences.readerBrightness).coerceIn(0f, 0.7f)
        if (dimAlpha > 0.01f) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
        }
        if (DesktopPreferences.readerWarmTint) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFB74D).copy(alpha = 0.14f)))
        }
    }
}
