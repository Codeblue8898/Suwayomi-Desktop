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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.awt.Desktop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.LibraryDisplayMode
import suwayomi.desktop.core.LibrarySortMode
import suwayomi.desktop.core.LibraryUpdateReport
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.stringsFor
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.impl.update.JobStatus
import suwayomi.tachidesk.manga.impl.update.UpdateUpdates
import suwayomi.tachidesk.manga.model.dataclass.CategoryDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass

private enum class LibraryFilter(val en: String, val id: String) {
    ALL("All", "Semua"),
    UNREAD("Unread", "Belum Dibaca"),
    DOWNLOADED("Downloaded", "Diunduh"),
    ONGOING("Ongoing", "Ongoing"),
    COMPLETED("Completed", "Tamat"),
    STARTED("Started", "Mulai Dibaca"),
    ;

    fun localized(): String = tr(en, id)
}

object LibraryUpdateUiState {
    var wasUpdating by mutableStateOf(false)
    var lastReport by mutableStateOf<LibraryUpdateReport?>(null)
    var showSummaryBanner by mutableStateOf(false)
    var lastCapturedSignature by mutableStateOf<String?>(null)
}

@Composable
fun LibraryScreen(
    onOpenManga: (Int) -> Unit,
    onQuickRead: (MangaDataClass) -> Unit = {},
    onGoToBrowse: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val strings = stringsFor(DesktopPreferences.appLanguage)
    var categories by remember { mutableStateOf<List<CategoryDataClass>>(emptyList()) }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var activeFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var mangas by remember { mutableStateOf<List<MangaDataClass>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var filterQuery by remember { mutableStateOf("") }
    var showCategoryManager by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<UpdateUpdates?>(null) }
    var showUpdateReportDialog by remember { mutableStateOf(false) }
    var reportDialogInitialTab by remember { mutableStateOf(0) } // 0 = Error, 1 = Selesai

    fun reload(catId: Int? = selectedCategoryId) {
        scope.launch {
            loading = true
            runCatching { SuwayomiEngine.getCategories() }.onSuccess { categories = it }
            runCatching {
                if (catId == null) {
                    SuwayomiEngine.getLibraryManga()
                } else {
                    SuwayomiEngine.getCategoryManga(catId)
                }
            }.onSuccess { mangas = it }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val st = runCatching { SuwayomiEngine.getLibraryUpdateStatus() }.getOrNull()
            val running = st?.isRunning == true
            if (!running && st != null && st.totalJobs > 0) {
                val report = runCatching { SuwayomiEngine.getLibraryUpdateReport() }.getOrNull()
                if (report != null && (report.completed.isNotEmpty() || report.failed.isNotEmpty())) {
                    val sig = "${report.total}:${report.completed.size}:${report.failed.size}:${report.failed.firstOrNull()?.manga?.id}"
                    if (LibraryUpdateUiState.wasUpdating || LibraryUpdateUiState.lastCapturedSignature != sig) {
                        if (LibraryUpdateUiState.wasUpdating) {
                            reload(selectedCategoryId)
                        }
                        LibraryUpdateUiState.lastReport = report
                        LibraryUpdateUiState.lastCapturedSignature = sig
                        LibraryUpdateUiState.showSummaryBanner = true
                    }
                }
            }
            LibraryUpdateUiState.wasUpdating = running
            updateStatus = st
            delay(if (running) 800L else 2500L)
        }
    }

    LaunchedEffect(selectedCategoryId) { reload(selectedCategoryId) }

    val sortMode = DesktopPreferences.librarySortMode
    val sortAsc = DesktopPreferences.librarySortAscending

    val filtered =
        remember(mangas, filterQuery, activeFilter, sortMode, sortAsc) {
            val base =
                mangas
                    .filter { m ->
                        filterQuery.isBlank() || m.title.contains(filterQuery, ignoreCase = true)
                    }.filter { m ->
                        when (activeFilter) {
                            LibraryFilter.ALL -> true
                            LibraryFilter.UNREAD -> (m.unreadCount ?: 0L) > 0L
                            LibraryFilter.DOWNLOADED -> (m.downloadCount ?: 0L) > 0L
                            LibraryFilter.ONGOING -> m.status.equals("ONGOING", ignoreCase = true)
                            LibraryFilter.COMPLETED -> m.status.equals("COMPLETED", ignoreCase = true)
                            LibraryFilter.STARTED -> {
                                val total = m.chapterCount ?: 0L
                                val unread = m.unreadCount ?: 0L
                                total > 0L && unread < total
                            }
                        }
                    }

            val comparator: Comparator<MangaDataClass> =
                when (sortMode) {
                    LibrarySortMode.TITLE -> compareBy { it.title.lowercase() }
                    LibrarySortMode.UNREAD -> compareBy { it.unreadCount ?: 0L }
                    LibrarySortMode.CHAPTER_COUNT -> compareBy { it.chapterCount ?: 0L }
                    LibrarySortMode.DATE_ADDED -> compareBy { it.inLibraryAt }
                }

            if (sortAsc) base.sortedWith(comparator) else base.sortedWith(comparator.reversed())
        }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("${strings.navLibrary} (${filtered.size}/${mangas.size})", style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text(strings.searchInLibrary) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                )
                OutlinedButton(onClick = { showCategoryManager = true }) {
                    Icon(Icons.Filled.Category, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.categories)
                }
                val isUpdating = updateStatus?.isRunning == true
                Button(
                    onClick = {
                        scope.launch {
                            if (isUpdating) {
                                SuwayomiEngine.stopLibraryUpdate()
                            } else {
                                SuwayomiEngine.startFullLibraryUpdate(selectedCategoryId)
                            }
                            updateStatus = runCatching { SuwayomiEngine.getLibraryUpdateStatus() }.getOrNull()
                        }
                    },
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUpdating) strings.stopUpdate else strings.updateLibrary)
                }
                IconButton(onClick = { reload() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh Library")
                }
            }
        }

        // Full Library Update live progress banner
        val activeUpdate = updateStatus
        if (activeUpdate != null && activeUpdate.isRunning) {
            Spacer(Modifier.height(10.dp))
            val total = activeUpdate.totalJobs.coerceAtLeast(1)
            val finished = activeUpdate.finishedJobs.coerceAtMost(total)
            val doneOk = activeUpdate.mangaUpdates.count { it.status == JobStatus.COMPLETE }
            val doneErr = activeUpdate.mangaUpdates.count { it.status == JobStatus.FAILED }
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("Updating Library: $finished / $total manga  •  Done: $doneOk  •  Error: $doneErr", "Memperbarui Library: $finished / $total manga  •  Selesai: $doneOk  •  Error: $doneErr"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { finished.toFloat() / total.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else if (LibraryUpdateUiState.showSummaryBanner && LibraryUpdateUiState.lastReport != null) {
            val rep = LibraryUpdateUiState.lastReport!!
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (rep.failed.isNotEmpty()) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Library Update Completed", "Update Library Selesai"),
                            style = MaterialTheme.typography.titleSmall,
                            color =
                                if (rep.failed.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                        )
                        Text(
                            text = tr("Success: ${rep.completed.size} manga  •  Errors: ${rep.failed.size} manga", "Berhasil: ${rep.completed.size} manga  •  Error: ${rep.failed.size} manga"),
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (rep.failed.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (rep.failed.isNotEmpty()) {
                            Button(
                                onClick = {
                                    reportDialogInitialTab = 0
                                    showUpdateReportDialog = true
                                },
                            ) {
                                Text(tr("Open Error Log (${rep.failed.size})", "Buka Log Error (${rep.failed.size})"))
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                reportDialogInitialTab = if (rep.failed.isNotEmpty()) 0 else 1
                                showUpdateReportDialog = true
                            },
                        ) {
                            Text(tr("View Details", "Lihat Detail"))
                        }
                        TextButton(onClick = { LibraryUpdateUiState.showSummaryBanner = false }) {
                            Text(strings.close)
                        }
                    }
                }
            }
        }

        // Category Strip
        if (categories.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text(strings.allCategories) },
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name) },
                    )
                }
            }
        }

        // Komikku Filter + Sort Row
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(LibraryFilter.entries) { f ->
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f.localized()) },
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LibrarySortMode.entries.forEach { sm ->
                    val isSelected = sortMode == sm
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected) {
                                DesktopPreferences.updateLibrarySort(sm, !sortAsc)
                            } else {
                                DesktopPreferences.updateLibrarySort(sm, sm == LibrarySortMode.TITLE)
                            }
                        },
                        leadingIcon =
                            if (isSelected) {
                                {
                                    Icon(
                                        imageVector = if (sortAsc) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                        label = { Text(sm.label) },
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            filtered.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (mangas.isEmpty()) "Library / Kategori masih kosong" else "Tidak ada manga yang cocok dengan filter",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (mangas.isEmpty() && selectedCategoryId == null) {
                            Text(
                                text = "Tambahkan ekstensi di menu Browse → Extensions lalu cari manga.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = onGoToBrowse) {
                                Text("Buka Browse")
                            }
                        }
                    }
                }
            }

            DesktopPreferences.libraryDisplayMode == LibraryDisplayMode.LIST -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.id }) { manga ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenManga(manga.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MangaCoverImage(
                                    mangaId = manga.id,
                                    contentDescription = manga.title,
                                    modifier = Modifier.width(48.dp).aspectRatio(0.7f).clip(RoundedCornerShape(6.dp)),
                                )
                                Text(
                                    text = manga.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                MangaBadges(manga = manga)
                                IconButton(onClick = { onQuickRead(manga) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Lanjut Baca", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = DesktopPreferences.libraryGridSize.minDp.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filtered, key = { it.id }) { manga ->
                        MangaGridCard(
                            manga = manga,
                            compact = DesktopPreferences.libraryDisplayMode == LibraryDisplayMode.COMPACT_GRID,
                            showBadges = true,
                            onQuickRead = { onQuickRead(manga) },
                            onClick = { onOpenManga(manga.id) },
                        )
                    }
                }
            }
        }
    }

    if (showUpdateReportDialog && LibraryUpdateUiState.lastReport != null) {
        val rep = LibraryUpdateUiState.lastReport!!
        var activeTab by remember(reportDialogInitialTab) { mutableStateOf(reportDialogInitialTab) }
        var logExportMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showUpdateReportDialog = false },
            title = { Text(tr("Library Update Results", "Hasil Update Library")) },
            text = {
                Column(modifier = Modifier.width(620.dp).heightIn(min = 320.dp, max = 500.dp)) {
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text(tr("Errors (${rep.failed.size})", "Error (${rep.failed.size})")) },
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text(tr("Completed (${rep.completed.size})", "Selesai (${rep.completed.size})")) },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    logExportMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                    }

                    val listToShow = if (activeTab == 0) rep.failed else rep.completed
                    if (listToShow.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (activeTab == 0) "Tidak ada manga yang error." else "Belum ada manga yang selesai.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(listToShow, key = { "${it.status}-${it.manga.id}" }) { entry ->
                                Card(
                                    modifier =
                                        Modifier.fillMaxWidth().clickable {
                                            showUpdateReportDialog = false
                                            onOpenManga(entry.manga.id)
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        MangaCoverImage(
                                            mangaId = entry.manga.id,
                                            contentDescription = entry.manga.title,
                                            modifier = Modifier.width(38.dp).aspectRatio(0.7f).clip(RoundedCornerShape(4.dp)),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.manga.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(entry.sourceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (!entry.errorMessage.isNullOrBlank()) {
                                                Text(
                                                    text = entry.errorMessage,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (rep.failed.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val file = SuwayomiEngine.writeLibraryUpdateErrorLog(rep)
                                    Desktop.getDesktop().open(file)
                                    file.absolutePath
                                }.onSuccess { path ->
                                    logExportMsg = tr("Log opened: $path", "Log dibuka: $path")
                                }.onFailure { err ->
                                    logExportMsg = tr("Failed to open log: ${err.message}", "Gagal buka log: ${err.message}")
                                }
                            },
                        ) {
                            Text(tr("Open Log File (.txt)", "Buka File Log (.txt)"))
                        }
                        Button(
                            onClick = {
                                val failedMangas = rep.failed.map { it.manga }
                                showUpdateReportDialog = false
                                LibraryUpdateUiState.showSummaryBanner = false
                                scope.launch {
                                    SuwayomiEngine.retryFailedLibraryUpdates(failedMangas)
                                    updateStatus = runCatching { SuwayomiEngine.getLibraryUpdateStatus() }.getOrNull()
                                }
                            },
                        ) {
                            Text(tr("Retry Failed (${rep.failed.size})", "Coba Ulang Error (${rep.failed.size})"))
                        }
                    }
                    TextButton(onClick = { showUpdateReportDialog = false }) { Text(strings.close) }
                }
            },
        )
    }

    if (showCategoryManager) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCategoryManager = false },
            title = { Text("Kelola Kategori Library") },
            text = {
                Column(modifier = Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = { Text("Nama kategori baru...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    val name = newName.trim()
                                    scope.launch {
                                        SuwayomiEngine.createCategory(name)
                                        newName = ""
                                        reload()
                                    }
                                }
                            },
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text("Buat")
                        }
                    }

                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(cat.name)
                            if (cat.id != 0 && !cat.name.equals("Default", ignoreCase = true)) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (selectedCategoryId == cat.id) selectedCategoryId = null
                                            SuwayomiEngine.deleteCategory(cat.id)
                                            reload()
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus kategori")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryManager = false }) { Text("Tutup") }
            },
        )
    }
}

@Composable
private fun MangaBadges(
    manga: MangaDataClass,
    modifier: Modifier = Modifier,
) {
    val unread = manga.unreadCount ?: 0L
    val downloaded = manga.downloadCount ?: 0L
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (DesktopPreferences.showDownloadBadge && downloaded > 0) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.secondary)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$downloaded",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (DesktopPreferences.showUnreadBadge && unread > 0) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$unread",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun MangaGridCard(
    manga: MangaDataClass,
    compact: Boolean = true,
    showBadges: Boolean = false,
    onQuickRead: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        if (compact) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.7f)) {
                MangaCoverImage(
                    mangaId = manga.id,
                    contentDescription = manga.title,
                    modifier = Modifier.fillMaxSize(),
                )
                if (showBadges) {
                    MangaBadges(
                        manga = manga,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    )
                }
                if (onQuickRead != null) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                                .clickable(onClick = onQuickRead),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Lanjut Baca",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                ),
                            ).padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = manga.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.7f)) {
                    MangaCoverImage(
                        mangaId = manga.id,
                        contentDescription = manga.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (showBadges) {
                        MangaBadges(
                            manga = manga,
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        )
                    }
                    if (onQuickRead != null) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f))
                                    .clickable(onClick = onQuickRead),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Lanjut Baca",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Text(
                    text = manga.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
