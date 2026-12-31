package suwayomi.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.model.dataclass.CategoryDataClass
import suwayomi.tachidesk.manga.model.dataclass.ChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaTrackerDataClass
import suwayomi.tachidesk.manga.model.dataclass.TrackSearchDataClass

private enum class ChapterFilter(val en: String, val id: String) {
    ALL("All", "Semua"),
    UNREAD("Unread", "Belum Dibaca"),
    DOWNLOADED("Downloaded", "Diunduh"),
    BOOKMARKED("Bookmarked", "Bookmark"),
    ;

    fun localized(): String = tr(en, id)
}

private suspend fun computeCoverAccentColor(mangaId: Int): Color? =
    withContext(Dispatchers.Default) {
        val bmp = DesktopImageCache.getThumbnail(mangaId) ?: return@withContext null
        runCatching {
            val map = bmp.toPixelMap()
            var rSum = 0.0
            var gSum = 0.0
            var bSum = 0.0
            var count = 0
            val stepX = (map.width / 12).coerceAtLeast(1)
            val stepY = (map.height / 12).coerceAtLeast(1)
            var y = 0
            while (y < map.height) {
                var x = 0
                while (x < map.width) {
                    val c = map[x, y]
                    val maxC = maxOf(c.red, c.green, c.blue)
                    val minC = minOf(c.red, c.green, c.blue)
                    val sat = if (maxC > 0f) (maxC - minC) / maxC else 0f
                    if (sat > 0.2f && maxC > 0.15f && minC < 0.9f) {
                        rSum += c.red
                        gSum += c.green
                        bSum += c.blue
                        count++
                    }
                    x += stepX
                }
                y += stepY
            }
            if (count > 0) {
                Color((rSum / count).toFloat(), (gSum / count).toFloat(), (bSum / count).toFloat(), 1f)
            } else {
                null
            }
        }.getOrNull()
    }

@Composable
fun MangaDetailScreen(
    mangaId: Int,
    onBack: () -> Unit,
    onOpenChapter: (MangaDataClass, List<ChapterDataClass>, Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var manga by remember { mutableStateOf<MangaDataClass?>(null) }
    var inLibrary by remember { mutableStateOf(false) }
    var chapters by remember { mutableStateOf<List<ChapterDataClass>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var allCategories by remember { mutableStateOf<List<CategoryDataClass>>(emptyList()) }
    var mangaCategoryIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var chapterFilter by remember { mutableStateOf(ChapterFilter.ALL) }
    var selectedScanlator by remember(mangaId) { mutableStateOf<String?>(null) }
    var sortNewestFirst by remember { mutableStateOf(true) }
    var coverAccent by remember(mangaId) { mutableStateOf<Color?>(null) }
    var showTrackingDialog by remember { mutableStateOf(false) }
    var boundTrackCount by remember(mangaId) { mutableStateOf(0) }

    fun refreshTrackCount() {
        scope.launch {
            runCatching { SuwayomiEngine.getMangaTrackRecords(mangaId) }
                .onSuccess { list -> boundTrackCount = list.count { it.record != null } }
        }
    }

    fun load(onlineFetch: Boolean) {
        scope.launch {
            loading = true
            errorMsg = null
            runCatching {
                val m = SuwayomiEngine.getMangaDetails(mangaId, onlineFetch = onlineFetch)
                val lib = SuwayomiEngine.isInLibrary(mangaId)
                val chs = SuwayomiEngine.getChapters(mangaId, onlineFetch = onlineFetch)
                Triple(m, lib, chs)
            }.onSuccess { (m, lib, chs) ->
                manga = m
                inLibrary = lib
                chapters = chs
            }.onFailure { err ->
                errorMsg = err.message ?: "Gagal memuat detail manga"
            }
            loading = false
            coverAccent = computeCoverAccentColor(mangaId)
        }
    }

    LaunchedEffect(mangaId) {
        load(onlineFetch = false)
        refreshTrackCount()
    }

    val scanlatorCounts =
        remember(chapters) {
            chapters
                .mapNotNull { it.scanlator?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
        }

    val displayedChapters =
        remember(chapters, chapterFilter, selectedScanlator, sortNewestFirst) {
            val filtered =
                chapters.filter { ch ->
                    val passFilter =
                        when (chapterFilter) {
                            ChapterFilter.ALL -> true
                            ChapterFilter.UNREAD -> !ch.read
                            ChapterFilter.DOWNLOADED -> ch.downloaded
                            ChapterFilter.BOOKMARKED -> ch.bookmarked
                        }
                    val passScanlator =
                        selectedScanlator == null ||
                            ch.scanlator?.trim().equals(selectedScanlator, ignoreCase = true)
                    passFilter && passScanlator
                }
            if (sortNewestFirst) filtered else filtered.reversed()
        }

    val headerTint = coverAccent ?: MaterialTheme.colorScheme.primary

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to headerTint.copy(alpha = 0.22f),
                        0.32f to MaterialTheme.colorScheme.background,
                        1f to MaterialTheme.colorScheme.background,
                    ),
                ).padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = manga?.title ?: "Memuat...",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val realUrl = manga?.realUrl
                if (!realUrl.isNullOrBlank()) {
                    IconButton(
                        onClick = {
                            InteractiveWebViewWindow.open(
                                initialUrl = realUrl,
                                title = manga?.title ?: "Manga",
                                onCookiesSynced = { load(onlineFetch = true) },
                            )
                        },
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = "Buka di WebView (Chromium)")
                    }
                }
                IconButton(onClick = { load(onlineFetch = true) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh dari source")
                }
            }
        }

        if (errorMsg != null) {
            Spacer(Modifier.height(8.dp))
            Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
        }
        if (statusMsg != null) {
            Spacer(Modifier.height(4.dp))
            Text(statusMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }

        if (loading && manga == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        val currentManga = manga ?: return

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MangaCoverImage(
                mangaId = currentManga.id,
                contentDescription = currentManga.title,
                modifier =
                    Modifier
                        .width(170.dp)
                        .aspectRatio(0.7f)
                        .clip(RoundedCornerShape(10.dp)),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(currentManga.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    text =
                        listOfNotNull(
                            currentManga.author?.takeIf { it.isNotBlank() }?.let { "Author: $it" },
                            currentManga.status.takeIf { it.isNotBlank() },
                        ).joinToString("  •  "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (currentManga.genre.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = currentManga.genre.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = headerTint,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = currentManga.description?.takeIf { it.isNotBlank() } ?: "Tidak ada deskripsi.",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (inLibrary) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    SuwayomiEngine.setInLibrary(currentManga.id, false)
                                    inLibrary = false
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("In Library", "Di Library"))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    allCategories = SuwayomiEngine.getCategories().filter { !it.name.equals("Default", ignoreCase = true) }
                                    mangaCategoryIds = SuwayomiEngine.getMangaCategories(currentManga.id).map { it.id }.toSet()
                                    showCategoryDialog = true
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Category, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Categories", "Kategori"))
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    SuwayomiEngine.setInLibrary(currentManga.id, true)
                                    inLibrary = true
                                }
                            },
                        ) {
                            Icon(Icons.Filled.BookmarkBorder, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Add to Library", "Tambah ke Library"))
                        }
                    }

                    if (chapters.isNotEmpty()) {
                        Button(
                            onClick = {
                                val nextUnreadIdx = chapters.indexOfLast { !it.read }.takeIf { it >= 0 } ?: chapters.lastIndex
                                onOpenChapter(currentManga, chapters, nextUnreadIdx)
                            },
                        ) {
                            Text(tr("Resume Reading", "Lanjut Baca"))
                        }
                    }

                    OutlinedButton(onClick = { showTrackingDialog = true }) {
                        Icon(Icons.Filled.Sync, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (boundTrackCount > 0) "Tracking ($boundTrackCount)" else "Tracking")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))

        // Chapter Toolbar: Count, Filter Chips, Sort, Batch Download
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Chapters (${displayedChapters.size}/${chapters.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(6.dp))
                ChapterFilter.entries.forEach { cf ->
                    FilterChip(
                        selected = chapterFilter == cf,
                        onClick = { chapterFilter = cf },
                        label = { Text(cf.localized()) },
                    )
                }
                FilterChip(
                    selected = true,
                    onClick = { sortNewestFirst = !sortNewestFirst },
                    leadingIcon = {
                        Icon(
                            imageVector = if (sortNewestFirst) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (sortNewestFirst) tr("Newest", "Terbaru") else tr("Oldest", "Terlama")) },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val unreadNotDownloaded = chapters.reversed().filter { !it.read && !it.downloaded }
                if (unreadNotDownloaded.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val batch = unreadNotDownloaded.take(5).map { it.id }
                            scope.launch {
                                SuwayomiEngine.enqueueChapterDownloads(batch)
                                statusMsg = "Menambahkan ${batch.size} chapter unread ke antrean Download."
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Download 5 Unread")
                    }
                }
            }
        }

        // Scanlator Filter Chips (shown when chapters have scanlator metadata)
        if (scanlatorCounts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    Text("Scanlator:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item {
                    FilterChip(
                        selected = selectedScanlator == null,
                        onClick = { selectedScanlator = null },
                        label = { Text("${tr("All", "Semua")} (${chapters.size})") },
                    )
                }
                items(scanlatorCounts, key = { it.key }) { (scanlator, count) ->
                    FilterChip(
                        selected = selectedScanlator == scanlator,
                        onClick = { selectedScanlator = if (selectedScanlator == scanlator) null else scanlator },
                        label = { Text("$scanlator ($count)") },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(displayedChapters, key = { _, ch -> ch.id }) { _, chapter ->
                val canonicalIdx = chapters.indexOfFirst { it.id == chapter.id }.coerceAtLeast(0)
                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenChapter(currentManga, chapters, canonicalIdx) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = chapter.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color =
                                    when {
                                        chapter.bookmarked -> MaterialTheme.colorScheme.primary
                                        chapter.read -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                            )
                            val sub =
                                listOfNotNull(
                                    chapter.scanlator?.takeIf { it.isNotBlank() },
                                    if (chapter.bookmarked) "Bookmarked" else null,
                                    if (chapter.downloaded) "Downloaded" else null,
                                    if (chapter.pageCount > 0) "${chapter.pageCount} hal" else null,
                                ).joinToString("  •  ")
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Bookmark Chapter
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        SuwayomiEngine.markChapterBookmarked(currentManga.id, chapter.index, !chapter.bookmarked)
                                        load(onlineFetch = false)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (chapter.bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Bookmark chapter",
                                    tint = if (chapter.bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // Mark Previous Chapters Read
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        SuwayomiEngine.markPreviousChaptersRead(currentManga.id, chapter.index)
                                        statusMsg = "Semua chapter sebelum ${chapter.name} ditandai sudah dibaca."
                                        load(onlineFetch = false)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "Tandai chapter sebelumnya sudah dibaca",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // Mark Read / Unread
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        SuwayomiEngine.markChapterRead(currentManga.id, chapter.index, !chapter.read)
                                        load(onlineFetch = false)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (chapter.read) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = if (chapter.read) "Tandai belum dibaca" else "Tandai sudah dibaca",
                                    tint = if (chapter.read) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            // Download / Delete Download
                            if (chapter.downloaded) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            SuwayomiEngine.deleteChapterDownload(currentManga.id, chapter.index)
                                            load(onlineFetch = false)
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus download")
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            SuwayomiEngine.enqueueChapterDownload(chapter.id)
                                            statusMsg = "Mengunduh ${chapter.name}..."
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Download chapter")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryDialog) {
        var selected by remember(mangaCategoryIds) { mutableStateOf(mangaCategoryIds) }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Atur Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (allCategories.isEmpty()) {
                        Text("Belum ada kategori khusus. Buat kategori dulu di halaman Library → Kategori.")
                    } else {
                        allCategories.forEach { cat ->
                            val checked = cat.id in selected
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = if (checked) selected - cat.id else selected + cat.id
                                        }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selected = if (c) selected + cat.id else selected - cat.id
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(cat.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            SuwayomiEngine.setMangaCategories(mangaId, selected)
                            mangaCategoryIds = selected
                            showCategoryDialog = false
                        }
                    },
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryDialog = false }) { Text("Batal") }
            },
        )
    }

    if (showTrackingDialog && manga != null) {
        MangaTrackingDialog(
            manga = manga!!,
            onDismiss = {
                showTrackingDialog = false
                refreshTrackCount()
            },
        )
    }
}

@Composable
private fun MangaTrackingDialog(
    manga: MangaDataClass,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var loggedInTrackerIds by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var records by remember { mutableStateOf<List<MangaTrackerDataClass>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var searchingTracker by remember { mutableStateOf<MangaTrackerDataClass?>(null) }
    var searchQuery by remember { mutableStateOf(manga.title) }
    var searchResults by remember { mutableStateOf<List<TrackSearchDataClass>>(emptyList()) }
    var searchingBusy by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            runCatching {
                val trackers = SuwayomiEngine.getTrackers()
                val recs = SuwayomiEngine.getMangaTrackRecords(manga.id)
                trackers.filter { it.isLogin }.map { it.id }.toSet() to recs
            }.onSuccess { (loggedIds, recs) ->
                loggedInTrackerIds = loggedIds
                records = recs.filter { it.id in loggedIds || it.record != null }
            }.onFailure { err ->
                statusMsg = "Gagal memuat tracking: ${err.message}"
            }
            loading = false
        }
    }

    LaunchedEffect(manga.id) { reload() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tracking: ${manga.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.width(560.dp).heightIn(min = 260.dp, max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                statusMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                when {
                    loading -> {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    searchingTracker != null -> {
                        val tr = searchingTracker!!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Cari di ${tr.name}") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = !searchingBusy && searchQuery.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        searchingBusy = true
                                        statusMsg = null
                                        runCatching { SuwayomiEngine.searchTracker(tr.id, searchQuery) }
                                            .onSuccess { searchResults = it }
                                            .onFailure { statusMsg = "Gagal mencari: ${it.message}" }
                                        searchingBusy = false
                                    }
                                },
                            ) {
                                Text("Cari")
                            }
                            TextButton(onClick = { searchingTracker = null }) { Text("Kembali") }
                        }

                        if (searchingBusy) {
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(searchResults, key = { "${it.trackerId}-${it.remoteId}" }) { item ->
                                    Card(
                                        modifier =
                                            Modifier.fillMaxWidth().clickable {
                                                scope.launch {
                                                    searchingBusy = true
                                                    runCatching { SuwayomiEngine.bindTracker(manga.id, tr.id, item.remoteId) }
                                                        .onSuccess {
                                                            statusMsg = "Berhasil dihubungkan ke ${tr.name}: ${item.title}"
                                                            searchingTracker = null
                                                            reload()
                                                        }.onFailure { err ->
                                                            statusMsg = "Gagal menghubungkan: ${err.message}"
                                                        }
                                                    searchingBusy = false
                                                }
                                            },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text =
                                                    listOfNotNull(
                                                        item.publishingType.takeIf { it.isNotBlank() },
                                                        item.publishingStatus.takeIf { it.isNotBlank() },
                                                        item.startDate.takeIf { it.isNotBlank() },
                                                    ).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    records.isEmpty() -> {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Belum ada akun Tracker yang terhubung.\nLogin dulu ke AniList / MyAnimeList di Settings → Tracking.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(records, key = { it.id }) { tr ->
                                val rec = tr.record
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tr.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                                if (rec != null) {
                                                    Text(rec.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                } else {
                                                    Text("Belum dihubungkan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            if (rec == null) {
                                                Button(
                                                    onClick = {
                                                        searchingTracker = tr
                                                        searchQuery = manga.title
                                                        searchResults = emptyList()
                                                        scope.launch {
                                                            searchingBusy = true
                                                            runCatching { SuwayomiEngine.searchTracker(tr.id, manga.title) }
                                                                .onSuccess { searchResults = it }
                                                            searchingBusy = false
                                                        }
                                                    },
                                                ) {
                                                    Text("Cari & Hubungkan")
                                                }
                                            } else {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            scope.launch {
                                                                runCatching { SuwayomiEngine.refreshTrackRecord(rec.id) }
                                                                    .onSuccess {
                                                                        statusMsg = "Sinkronisasi ${tr.name} selesai."
                                                                        reload()
                                                                    }.onFailure { statusMsg = "Gagal sync: ${it.message}" }
                                                            }
                                                        },
                                                    ) { Text("Sync") }
                                                    TextButton(
                                                        onClick = {
                                                            scope.launch {
                                                                runCatching { SuwayomiEngine.unbindTracker(rec.id) }
                                                                    .onSuccess {
                                                                        statusMsg = "Koneksi ${tr.name} dilepas."
                                                                        reload()
                                                                    }
                                                            }
                                                        },
                                                    ) { Text("Lepas") }
                                                }
                                            }
                                        }

                                        if (rec != null) {
                                            // Status chips
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                items(tr.statusList, key = { it }) { stId ->
                                                    FilterChip(
                                                        selected = rec.status == stId,
                                                        onClick = {
                                                            scope.launch {
                                                                runCatching { SuwayomiEngine.updateTrackRecord(rec.id, status = stId) }
                                                                    .onSuccess { reload() }
                                                                    .onFailure { statusMsg = "Gagal update status: ${it.message}" }
                                                            }
                                                        },
                                                        label = { Text(tr.statusTextMap[stId] ?: "#$stId") },
                                                    )
                                                }
                                            }
                                            // Chapter read +/- controls
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                val totalTxt = if (rec.totalChapters > 0) " / ${rec.totalChapters}" else ""
                                                val chDisplay =
                                                    if (rec.lastChapterRead % 1.0 == 0.0) {
                                                        rec.lastChapterRead.toInt().toString()
                                                    } else {
                                                        rec.lastChapterRead.toString()
                                                    }
                                                Text("Chapter: $chDisplay$totalTxt", style = MaterialTheme.typography.bodySmall)
                                                OutlinedButton(
                                                    enabled = rec.lastChapterRead > 0.0,
                                                    onClick = {
                                                        scope.launch {
                                                            val next = (rec.lastChapterRead - 1.0).coerceAtLeast(0.0)
                                                            runCatching { SuwayomiEngine.updateTrackRecord(rec.id, lastChapterRead = next) }
                                                                .onSuccess { reload() }
                                                        }
                                                    },
                                                ) { Text("-1") }
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val next = rec.lastChapterRead + 1.0
                                                            runCatching { SuwayomiEngine.updateTrackRecord(rec.id, lastChapterRead = next) }
                                                                .onSuccess { reload() }
                                                        }
                                                    },
                                                ) { Text("+1") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
    )
}
