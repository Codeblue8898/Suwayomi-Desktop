package suwayomi.desktop.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.MigrationCandidate
import suwayomi.desktop.core.MigrationCriteria
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val migDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(ZoneId.systemDefault())

private fun formatChapterNum(num: Float?): String {
    if (num == null || num < 0f) return "-"
    return if (num % 1f == 0f) "Ch. ${num.toInt()}" else "Ch. $num"
}

private data class SourceLibraryGroup(
    val sourceId: String,
    val sourceName: String,
    val pkgName: String?,
    val mangas: List<MangaDataClass>,
)

private sealed class MigrateSearchState {
    data object Loading : MigrateSearchState()

    data class Success(val mangas: List<MangaDataClass>) : MigrateSearchState()

    data class Error(val message: String) : MigrateSearchState()
}

private enum class MassItemStatus {
    PENDING,
    SEARCHING,
    FOUND,
    NOT_FOUND,
    MIGRATING,
    DONE,
    FAILED,
}

private data class MassMigrationItem(
    val oldManga: MangaDataClass,
    val status: MassItemStatus = MassItemStatus.PENDING,
    val candidates: List<MigrationCandidate> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val checked: Boolean = false,
    val errorMsg: String? = null,
) {
    val selectedCandidate: MigrationCandidate?
        get() = candidates.getOrNull(selectedCandidateIndex)
}

@Composable
fun MigrateScreen(
    onOpenManga: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<SourceLibraryGroup>>(emptyList()) }
    var latestChapterMap by remember { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var selectedGroupSourceId by remember { mutableStateOf<String?>(null) }
    var migratingManga by remember { mutableStateOf<MangaDataClass?>(null) }
    var massMigrateGroup by remember { mutableStateOf<SourceLibraryGroup?>(null) }

    fun reload() {
        scope.launch {
            loading = true
            val library = runCatching { SuwayomiEngine.getLibraryManga() }.getOrDefault(emptyList())
            latestChapterMap = runCatching { SuwayomiEngine.getLatestChapterNumberMap(library.map { it.id }) }.getOrDefault(emptyMap())
            val sourcesById = runCatching { SuwayomiEngine.getSources() }.getOrDefault(emptyList()).associateBy { it.id }
            val pkgMap = runCatching { SuwayomiEngine.getSourcePkgNameMap() }.getOrDefault(emptyMap())
            groups =
                library
                    .groupBy { it.sourceId }
                    .map { (srcId, list) ->
                        val src = sourcesById[srcId]
                        SourceLibraryGroup(
                            sourceId = srcId,
                            sourceName = src?.let { "${it.name} (${it.lang.uppercase()})" } ?: "Source #$srcId",
                            pkgName = pkgMap[srcId],
                            mangas = list.sortedBy { it.title.lowercase() },
                        )
                    }.sortedByDescending { it.mangas.size }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    val activeMassGroup = massMigrateGroup
    if (activeMassGroup != null) {
        MassMigrationWizard(
            group = activeMassGroup,
            latestChapterMap = latestChapterMap,
            onBack = {
                massMigrateGroup = null
                reload()
            },
        )
        return
    }

    val targetManga = migratingManga
    if (targetManga != null) {
        MigrateSearchView(
            oldManga = targetManga,
            onBack = { migratingManga = null },
            onMigrated = { newMangaId ->
                migratingManga = null
                reload()
                onOpenManga(newMangaId)
            },
        )
        return
    }

    val activeGroup = groups.find { it.sourceId == selectedGroupSourceId }
    if (activeGroup != null) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedGroupSourceId = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Migrasi dari ${activeGroup.sourceName} (${activeGroup.mangas.size})", style = MaterialTheme.typography.headlineSmall)
                }
                Button(onClick = { massMigrateGroup = activeGroup }) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Migrate All (${activeGroup.mangas.size})", "Migrasi Semua (${activeGroup.mangas.size})"))
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(activeGroup.mangas, key = { it.id }) { manga ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { migratingManga = manga },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MangaCoverImage(
                                mangaId = manga.id,
                                contentDescription = manga.title,
                                modifier = Modifier.width(48.dp).aspectRatio(0.7f).clip(RoundedCornerShape(6.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(manga.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${formatChapterNum(latestChapterMap[manga.id])} • Klik untuk cari pengganti di source lain",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(onClick = { migratingManga = manga }) {
                                Text("Migrasi")
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Migrate Library (Single & Migrate All)", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = tr("Select a source to migrate one by one or use Migrate All (Komikku style).", "Pilih source asal untuk migrasi satu per satu atau Migrasi Semua sekaligus ala Komikku."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
            }
        }

        Spacer(Modifier.height(14.dp))

        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            groups.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Library masih kosong. Belum ada manga yang bisa dimigrasi.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(groups, key = { it.sourceId }) { grp ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedGroupSourceId = grp.sourceId },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ExtensionIconImage(pkgName = grp.pkgName, contentDescription = grp.sourceName)
                                    Column {
                                        Text(grp.sourceName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${grp.mangas.size} manga di Library",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { selectedGroupSourceId = grp.sourceId }) {
                                        Text(tr("Select Manga", "Pilih Manga"))
                                    }
                                    Button(onClick = { massMigrateGroup = grp }) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Migrate All", "Migrasi Semua"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MassMigrationWizard(
    group: SourceLibraryGroup,
    latestChapterMap: Map<Int, Float>,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var availableSources by remember { mutableStateOf<List<SourceDataClass>>(emptyList()) }
    var sourcePkgMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedSourceIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var sourceFilter by remember { mutableStateOf("") }

    var criteria by remember { mutableStateOf(MigrationCriteria.HIGHEST_CHAPTER_NUMBER) }
    var copyChapters by remember { mutableStateOf(true) }
    var copyCategories by remember { mutableStateOf(true) }
    var removeOld by remember { mutableStateOf(true) }
    var strictTitleMatch by remember { mutableStateOf(true) }

    var step by remember { mutableStateOf(0) } // 0 = Config, 1 = Preview & Execute
    var items by remember { mutableStateOf(group.mangas.map { MassMigrationItem(it) }) }
    var isScanning by remember { mutableStateOf(false) }
    var isMigrating by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var pickCandidateForMangaId by remember { mutableStateOf<Int?>(null) }
    var manualSearchForMangaId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        val showNsfw = DesktopPreferences.showNsfw
        val raw =
            runCatching { SuwayomiEngine.getSources() }
                .getOrDefault(emptyList())
                .filter { it.id != group.sourceId && (showNsfw || !it.isNsfw) }
        val savedOrder = DesktopPreferences.migrationSourceOrder
        val orderMap = savedOrder.withIndex().associate { (i, id) -> id to i }
        val sorted = raw.sortedWith(compareBy<SourceDataClass> { orderMap[it.id] ?: Int.MAX_VALUE }.thenBy { it.name.lowercase() })
        availableSources = sorted
        selectedSourceIds = sorted.map { it.id }.toSet()
        sourcePkgMap = runCatching { SuwayomiEngine.getSourcePkgNameMap() }.getOrDefault(emptyMap())
    }

    fun moveSource(
        sourceId: String,
        delta: Int,
    ) {
        val idx = availableSources.indexOfFirst { it.id == sourceId }
        val newIdx = idx + delta
        if (idx < 0 || newIdx !in availableSources.indices) return
        val updated =
            availableSources.toMutableList().apply {
                val item = removeAt(idx)
                add(newIdx, item)
            }
        availableSources = updated
        DesktopPreferences.updateMigrationSourceOrder(updated.map { it.id })
    }

    fun startScan() {
        val chosenSources = availableSources.filter { it.id in selectedSourceIds }
        if (chosenSources.isEmpty()) {
            statusBanner = "Pilih minimal 1 source tujuan terlebih dahulu."
            return
        }
        activeJob?.cancel()
        step = 1
        isScanning = true
        statusBanner = "Mencari kandidat terbaik di ${chosenSources.size} source..."
        items = group.mangas.map { MassMigrationItem(it, status = MassItemStatus.PENDING) }

        activeJob =
            scope.launch {
                for (i in items.indices) {
                    val current = items[i]
                    items = items.toMutableList().also { it[i] = current.copy(status = MassItemStatus.SEARCHING) }
                    val candidates =
                        runCatching {
                            SuwayomiEngine.findMigrationCandidates(
                                oldManga = current.oldManga,
                                targetSources = chosenSources,
                                criteria = criteria,
                                strictTitleMatch = strictTitleMatch,
                            )
                        }.getOrDefault(emptyList())

                    items =
                        items.toMutableList().also {
                            it[i] =
                                if (candidates.isNotEmpty()) {
                                    current.copy(
                                        status = MassItemStatus.FOUND,
                                        candidates = candidates,
                                        selectedCandidateIndex = 0,
                                        checked = true,
                                    )
                                } else {
                                    current.copy(
                                        status = MassItemStatus.NOT_FOUND,
                                        candidates = emptyList(),
                                        checked = false,
                                    )
                                }
                        }
                }
                isScanning = false
                val foundCount = items.count { it.status == MassItemStatus.FOUND }
                statusBanner = "Scan selesai! Ditemukan kandidat untuk $foundCount dari ${items.size} manga."
            }
    }

    fun executeMassMigration() {
        val toMigrateIndices = items.indices.filter { items[it].checked && items[it].selectedCandidate != null && items[it].status != MassItemStatus.DONE }
        if (toMigrateIndices.isEmpty()) return
        activeJob?.cancel()
        isMigrating = true
        activeJob =
            scope.launch {
                var successCount = 0
                var failCount = 0
                for (idx in toMigrateIndices) {
                    val entry = items[idx]
                    val target = entry.selectedCandidate ?: continue
                    items = items.toMutableList().also { it[idx] = entry.copy(status = MassItemStatus.MIGRATING) }
                    statusBanner = "Memigrasi (${successCount + failCount + 1}/${toMigrateIndices.size}): ${entry.oldManga.title} → ${target.source.name}..."
                    runCatching {
                        SuwayomiEngine.migrateManga(
                            oldMangaId = entry.oldManga.id,
                            newMangaId = target.manga.id,
                            copyChaptersRead = copyChapters,
                            copyCategories = copyCategories,
                            removeOldFromLibrary = removeOld,
                        )
                    }.onSuccess {
                        successCount++
                        items = items.toMutableList().also { it[idx] = entry.copy(status = MassItemStatus.DONE, checked = false) }
                    }.onFailure { err ->
                        failCount++
                        items = items.toMutableList().also { it[idx] = entry.copy(status = MassItemStatus.FAILED, errorMsg = err.message) }
                    }
                }
                isMigrating = false
                statusBanner = "Migrasi Massal selesai! Berhasil: $successCount, Gagal: $failCount."
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        activeJob?.cancel()
                        if (step == 1 && !isMigrating) {
                            step = 0
                        } else {
                            onBack()
                        }
                    },
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Migrasi Semua — ${group.sourceName}", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (step == 0) "Langkah 1/2: Pilih source tujuan & kriteria pemilihan otomatis" else "Langkah 2/2: Preview & Eksekusi Migrasi Massal (${group.mangas.size} manga)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (step == 0) {
                Button(
                    enabled = selectedSourceIds.isNotEmpty(),
                    onClick = { startScan() },
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Search & Preview (${group.mangas.size} manga)", "Cari & Preview (${group.mangas.size} manga)"))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isScanning || isMigrating) {
                        OutlinedButton(
                            onClick = {
                                activeJob?.cancel()
                                isScanning = false
                                isMigrating = false
                                statusBanner = "Proses dihentikan."
                            },
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                    val readyCount = items.count { it.checked && it.selectedCandidate != null && it.status != MassItemStatus.DONE }
                    Button(
                        enabled = !isScanning && !isMigrating && readyCount > 0,
                        onClick = { executeMassMigration() },
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Migrate Selected ($readyCount)", "Migrasi Terpilih ($readyCount)"))
                    }
                }
            }
        }

        statusBanner?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(12.dp))

        if (step == 0) {
            // STEP 0: Komikku Mass Migration Config
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left: Target Sources Picker
                Card(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(tr("Target Sources (${selectedSourceIds.size}/${availableSources.size})", "Pilih Source Tujuan (${selectedSourceIds.size}/${availableSources.size})"), style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { selectedSourceIds = availableSources.map { it.id }.toSet() }) { Text(tr("All", "Semua")) }
                                TextButton(onClick = { selectedSourceIds = emptySet() }) { Text(tr("Clear", "Kosongkan")) }
                            }
                        }
                        OutlinedTextField(
                            value = sourceFilter,
                            onValueChange = { sourceFilter = it },
                            placeholder = { Text(tr("Filter target sources...", "Filter source tujuan...")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr("Use ↑ ↓ arrows to reorder target source priority (Komikku style).", "Gunakan panah ↑ ↓ untuk mengatur urutan prioritas source tujuan (ala Komikku)."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        val filteredSrc =
                            availableSources.filter {
                                sourceFilter.isBlank() ||
                                    it.name.contains(sourceFilter, ignoreCase = true) ||
                                    it.lang.contains(sourceFilter, ignoreCase = true)
                            }
                        val selectedOrderIndex =
                            availableSources
                                .filter { it.id in selectedSourceIds }
                                .withIndex()
                                .associate { (i, s) -> s.id to (i + 1) }
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(filteredSrc, key = { it.id }) { src ->
                                val isSelected = src.id in selectedSourceIds
                                val globalIdx = availableSources.indexOfFirst { it.id == src.id }
                                val priorityNum = selectedOrderIndex[src.id]
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSourceIds = if (isSelected) selectedSourceIds - src.id else selectedSourceIds + src.id
                                            }.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { c ->
                                            selectedSourceIds = if (c) selectedSourceIds + src.id else selectedSourceIds - src.id
                                        },
                                    )
                                    Text(
                                        text = if (priorityNum != null) "#$priorityNum" else "-",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (priorityNum != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(26.dp),
                                    )
                                    ExtensionIconImage(pkgName = sourcePkgMap[src.id], contentDescription = src.name)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(src.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(src.lang.uppercase(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (sourceFilter.isBlank()) {
                                        IconButton(
                                            enabled = globalIdx > 0,
                                            onClick = { moveSource(src.id, -1) },
                                        ) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Naikkan Prioritas")
                                        }
                                        IconButton(
                                            enabled = globalIdx in 0 until availableSources.lastIndex,
                                            onClick = { moveSource(src.id, 1) },
                                        ) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Turunkan Prioritas")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right: Strategy & Options ala Komikku
                Card(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(tr("Auto-Selection Criteria", "Kriteria Pemilihan Source Otomatis"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        MigrationCriteria.entries.forEach { option ->
                            val selected = criteria == option
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { criteria = option },
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = option.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color =
                                            if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(tr("Data to Copy", "Opsi Data yang Disalin"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { copyChapters = !copyChapters }) {
                            Checkbox(checked = copyChapters, onCheckedChange = { copyChapters = it })
                            Text(tr("Copy read chapter progress", "Salin progres chapter yang sudah dibaca"))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { copyCategories = !copyCategories }) {
                            Checkbox(checked = copyCategories, onCheckedChange = { copyCategories = it })
                            Text(tr("Copy Library categories", "Salin kategori Library"))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { removeOld = !removeOld }) {
                            Checkbox(checked = removeOld, onCheckedChange = { removeOld = it })
                            Text(tr("Remove old manga from Library after migration", "Hapus manga lama dari Library setelah migrasi"))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { strictTitleMatch = !strictTitleMatch }) {
                            Checkbox(checked = strictTitleMatch, onCheckedChange = { strictTitleMatch = it })
                            Text(tr("Strict title matching (avoid unrelated results)", "Cocokkan judul ketat (hindari hasil tidak relevan)"))
                        }
                    }
                }
            }
        } else {
            // STEP 1: Live Scan Progress & Candidate Preview
            val scannedCount = items.count { it.status != MassItemStatus.PENDING && it.status != MassItemStatus.SEARCHING }
            if (isScanning) {
                LinearProgressIndicator(
                    progress = { scannedCount.toFloat() / items.size.coerceAtLeast(1).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(items, key = { it.oldManga.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Checkbox(
                                checked = item.checked,
                                enabled = item.selectedCandidate != null && item.status != MassItemStatus.DONE && !isMigrating,
                                onCheckedChange = { c ->
                                    val idx = items.indexOfFirst { it.oldManga.id == item.oldManga.id }
                                    if (idx >= 0) {
                                        items = items.toMutableList().also { it[idx] = item.copy(checked = c) }
                                    }
                                },
                            )

                            // Old Manga
                            MangaCoverImage(
                                mangaId = item.oldManga.id,
                                contentDescription = item.oldManga.title,
                                modifier = Modifier.width(42.dp).aspectRatio(0.7f).clip(RoundedCornerShape(6.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.oldManga.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${group.sourceName} • ${formatChapterNum(latestChapterMap[item.oldManga.id])}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)

                            // New Candidate / Status
                            Box(modifier = Modifier.weight(1.2f)) {
                                when (item.status) {
                                    MassItemStatus.PENDING -> Text("Menunggu scan...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    MassItemStatus.SEARCHING -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                                        Text("Mencari kandidat...", style = MaterialTheme.typography.bodySmall)
                                    }

                                    MassItemStatus.NOT_FOUND -> Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(tr("No match found", "Tidak ditemukan kecocokan"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                        OutlinedButton(
                                            enabled = !isMigrating,
                                            onClick = { manualSearchForMangaId = item.oldManga.id },
                                        ) {
                                            Icon(Icons.Filled.Search, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("Manual Search", "Cari Manual"))
                                        }
                                    }
                                    MassItemStatus.MIGRATING -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                                        Text("Memigrasi...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }

                                    MassItemStatus.DONE -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Berhasil dimigrasi ke ${item.selectedCandidate?.source?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }

                                    MassItemStatus.FAILED -> Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Gagal: ${item.errorMsg ?: "Error"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                                        OutlinedButton(
                                            enabled = !isMigrating,
                                            onClick = { manualSearchForMangaId = item.oldManga.id },
                                        ) {
                                            Text("Cari Manual")
                                        }
                                    }
                                    MassItemStatus.FOUND -> {
                                        val cand = item.selectedCandidate
                                        if (cand != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                MangaCoverImage(
                                                    mangaId = cand.manga.id,
                                                    contentDescription = cand.manga.title,
                                                    modifier = Modifier.width(42.dp).aspectRatio(0.7f).clip(RoundedCornerShape(6.dp)),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(cand.manga.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    val dateStr = if (cand.latestUploadDate > 0L) migDateFormatter.format(Instant.ofEpochMilli(cand.latestUploadDate)) else "-"
                                                    Text(
                                                        text = "${cand.source.name} • ${formatChapterNum(cand.highestChapterNumber)} • Update: $dateStr",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                if (item.candidates.size > 1) {
                                                    OutlinedButton(
                                                        enabled = !isMigrating,
                                                        onClick = { pickCandidateForMangaId = item.oldManga.id },
                                                    ) {
                                                        Text("Ganti (${item.candidates.size})")
                                                    }
                                                }
                                                IconButton(
                                                    enabled = !isMigrating,
                                                    onClick = { manualSearchForMangaId = item.oldManga.id },
                                                ) {
                                                    Icon(Icons.Filled.Search, contentDescription = "Cari Manual")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog to switch candidate for a specific manga
    pickCandidateForMangaId?.let { mangaId ->
        val idx = items.indexOfFirst { it.oldManga.id == mangaId }
        val entry = items.getOrNull(idx)
        if (entry != null) {
            AlertDialog(
                onDismissRequest = { pickCandidateForMangaId = null },
                title = { Text("Pilih Kandidat: ${entry.oldManga.title}") },
                text = {
                    LazyColumn(modifier = Modifier.width(480.dp).heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(entry.candidates.indices.toList()) { cIdx ->
                            val c = entry.candidates[cIdx]
                            val dateStr = if (c.latestUploadDate > 0L) migDateFormatter.format(Instant.ofEpochMilli(c.latestUploadDate)) else "-"
                            Card(
                                modifier =
                                    Modifier.fillMaxWidth().clickable {
                                        items = items.toMutableList().also { it[idx] = entry.copy(selectedCandidateIndex = cIdx, checked = true) }
                                        pickCandidateForMangaId = null
                                    },
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            if (cIdx == entry.selectedCandidateIndex) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                    ),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${c.source.name} — ${c.manga.title}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${formatChapterNum(c.highestChapterNumber)} • Update: $dateStr",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickCandidateForMangaId = null
                                manualSearchForMangaId = mangaId
                            },
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Cari Manual")
                        }
                        TextButton(onClick = { pickCandidateForMangaId = null }) { Text("Tutup") }
                    }
                },
            )
        }
    }

    // Manual Search Dialog for any manga in Mass Migration
    manualSearchForMangaId?.let { mangaId ->
        val idx = items.indexOfFirst { it.oldManga.id == mangaId }
        val entry = items.getOrNull(idx)
        if (entry != null) {
            val chosenSources = availableSources.filter { it.id in selectedSourceIds }
            ManualMigrationSearchDialog(
                oldManga = entry.oldManga,
                selectedSources = chosenSources,
                allSources = availableSources,
                onDismiss = { manualSearchForMangaId = null },
                onCandidatePicked = { newCand ->
                    val merged = listOf(newCand) + entry.candidates.filterNot { it.manga.id == newCand.manga.id }
                    items =
                        items.toMutableList().also {
                            it[idx] =
                                entry.copy(
                                    status = MassItemStatus.FOUND,
                                    candidates = merged,
                                    selectedCandidateIndex = 0,
                                    checked = true,
                                    errorMsg = null,
                                )
                        }
                    manualSearchForMangaId = null
                },
            )
        }
    }
}

@Composable
private fun ManualMigrationSearchDialog(
    oldManga: MangaDataClass,
    selectedSources: List<SourceDataClass>,
    allSources: List<SourceDataClass>,
    onDismiss: () -> Unit,
    onCandidatePicked: (MigrationCandidate) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember(oldManga.id) { mutableStateOf(oldManga.title) }
    var useAllSources by remember { mutableStateOf(false) }
    val results = remember { mutableStateMapOf<String, MigrateSearchState>() }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var pickingMangaId by remember { mutableStateOf<Int?>(null) }

    val activeSources = if (useAllSources || selectedSources.isEmpty()) allSources else selectedSources

    fun runManualSearch(term: String) {
        val q = term.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        results.clear()
        searchJob =
            scope.launch {
                activeSources.forEach { src ->
                    results[src.id] = MigrateSearchState.Loading
                    launch {
                        runCatching { SuwayomiEngine.searchManga(src.id.toLong(), q, 1) }
                            .onSuccess { page -> results[src.id] = MigrateSearchState.Success(page.mangaList) }
                            .onFailure { err -> results[src.id] = MigrateSearchState.Error(err.message ?: "Error") }
                    }
                }
            }
    }

    LaunchedEffect(oldManga.id, useAllSources) {
        runManualSearch(query)
    }

    AlertDialog(
        onDismissRequest = { if (pickingMangaId == null) onDismiss() },
        title = {
            Column {
                Text("Cari Manual: ${oldManga.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "Ubah kata kunci pencarian jika judul sedikit berbeda, lalu klik manga pengganti.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.width(680.dp).heightIn(min = 360.dp, max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text("Masukkan judul alternatif...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = pickingMangaId == null,
                        onClick = { runManualSearch(query) },
                    ) {
                        Text("Cari")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = !useAllSources,
                        onClick = { useAllSources = false },
                        label = { Text("Source Terpilih (${selectedSources.size})") },
                    )
                    FilterChip(
                        selected = useAllSources,
                        onClick = { useAllSources = true },
                        label = { Text("Semua Source (${allSources.size})") },
                    )
                    if (pickingMangaId != null) {
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(modifier = Modifier.width(16.dp).height(16.dp), strokeWidth = 2.dp)
                        Text("Memuat chapter...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(activeSources, key = { it.id }) { src ->
                        val state = results[src.id] ?: MigrateSearchState.Loading
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${src.name} (${src.lang.uppercase()})", style = MaterialTheme.typography.titleSmall)
                                when (state) {
                                    is MigrateSearchState.Loading -> CircularProgressIndicator(modifier = Modifier.width(14.dp).height(14.dp), strokeWidth = 2.dp)
                                    is MigrateSearchState.Success -> Text("(${state.mangas.size})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    is MigrateSearchState.Error -> Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (state is MigrateSearchState.Success && state.mangas.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(state.mangas.take(12), key = { it.id }) { candidate ->
                                        Box(modifier = Modifier.width(120.dp)) {
                                            MangaGridCard(
                                                manga = candidate,
                                                onClick = {
                                                    if (pickingMangaId == null) {
                                                        pickingMangaId = candidate.id
                                                        scope.launch {
                                                            val built =
                                                                SuwayomiEngine.buildMigrationCandidate(
                                                                    source = src,
                                                                    manga = candidate,
                                                                    referenceTitle = oldManga.title,
                                                                )
                                                            pickingMangaId = null
                                                            onCandidatePicked(built)
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = pickingMangaId == null, onClick = onDismiss) { Text("Tutup") }
        },
    )
}

@Composable
private fun MigrateSearchView(
    oldManga: MangaDataClass,
    onBack: () -> Unit,
    onMigrated: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(oldManga.title) }
    var targetSources by remember { mutableStateOf<List<SourceDataClass>>(emptyList()) }
    val results = remember { mutableStateMapOf<String, MigrateSearchState>() }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var confirmTarget by remember { mutableStateOf<Pair<SourceDataClass, MangaDataClass>?>(null) }
    var migratingBusy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun runSearch(term: String) {
        val q = term.trim()
        if (q.isEmpty()) return
        searchJob?.cancel()
        results.clear()
        searchJob =
            scope.launch {
                val showNsfw = DesktopPreferences.showNsfw
                val sources =
                    SuwayomiEngine
                        .getSources()
                        .filter { it.id != oldManga.sourceId && (showNsfw || !it.isNsfw) }
                targetSources = sources
                sources.forEach { src ->
                    results[src.id] = MigrateSearchState.Loading
                    launch {
                        runCatching { SuwayomiEngine.searchManga(src.id.toLong(), q, 1) }
                            .onSuccess { page -> results[src.id] = MigrateSearchState.Success(page.mangaList) }
                            .onFailure { err -> results[src.id] = MigrateSearchState.Error(err.message ?: "Error") }
                    }
                }
            }
    }

    LaunchedEffect(oldManga.id) { runSearch(oldManga.title) }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Migrasi: ${oldManga.title}", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Pilih manga tujuan dari hasil pencarian di bawah", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { runSearch(query) }) { Text("Cari Ulang") }
        }

        statusMsg?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(targetSources, key = { it.id }) { src ->
                val state = results[src.id] ?: MigrateSearchState.Loading
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${src.name} (${src.lang.uppercase()})", style = MaterialTheme.typography.titleMedium)
                        when (state) {
                            is MigrateSearchState.Loading -> CircularProgressIndicator(modifier = Modifier.width(16.dp).height(16.dp), strokeWidth = 2.dp)
                            is MigrateSearchState.Success -> Text("(${state.mangas.size})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            is MigrateSearchState.Error -> Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state is MigrateSearchState.Success && state.mangas.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.mangas.take(12), key = { it.id }) { candidate ->
                                Box(modifier = Modifier.width(140.dp)) {
                                    MangaGridCard(
                                        manga = candidate,
                                        onClick = { confirmTarget = src to candidate },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    confirmTarget?.let { (src, newManga) ->
        var copyChapters by remember { mutableStateOf(true) }
        var copyCategories by remember { mutableStateOf(true) }
        var removeOld by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { if (!migratingBusy) confirmTarget = null },
            title = { Text("Konfirmasi Migrasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pindahkan \"${oldManga.title}\" ke \"${newManga.title}\" (${src.name})?")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = copyChapters, onCheckedChange = { copyChapters = it })
                        Text("Salin chapter yang sudah dibaca")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = copyCategories, onCheckedChange = { copyCategories = it })
                        Text("Salin kategori Library")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = removeOld, onCheckedChange = { removeOld = it })
                        Text("Hapus entri lama dari Library")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !migratingBusy,
                    onClick = {
                        scope.launch {
                            migratingBusy = true
                            statusMsg = "Memigrasi ${oldManga.title} ke ${src.name}..."
                            runCatching {
                                SuwayomiEngine.migrateManga(
                                    oldMangaId = oldManga.id,
                                    newMangaId = newManga.id,
                                    copyChaptersRead = copyChapters,
                                    copyCategories = copyCategories,
                                    removeOldFromLibrary = removeOld,
                                )
                            }.onSuccess {
                                migratingBusy = false
                                confirmTarget = null
                                onMigrated(newManga.id)
                            }.onFailure { err ->
                                migratingBusy = false
                                confirmTarget = null
                                statusMsg = "Gagal migrasi: ${err.message}"
                            }
                        }
                    },
                ) {
                    Text(if (migratingBusy) "Memigrasi..." else "Migrasi Sekarang")
                }
            },
            dismissButton = {
                TextButton(enabled = !migratingBusy, onClick = { confirmTarget = null }) { Text("Batal") }
            },
        )
    }
}
