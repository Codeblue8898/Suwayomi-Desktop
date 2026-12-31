package suwayomi.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass

@Composable
fun BrowseScreen(
    onOpenManga: (Int) -> Unit,
    onGoToExtensions: () -> Unit,
) {
    var selectedSource by remember { mutableStateOf<SourceDataClass?>(null) }
    var settingsSource by remember { mutableStateOf<SourceDataClass?>(null) }

    val source = selectedSource
    if (source != null) {
        SourceCatalogView(
            source = source,
            onBack = { selectedSource = null },
            onOpenManga = onOpenManga,
            onOpenSettings = { settingsSource = source },
        )
        settingsSource?.let { src ->
            SourceSettingsDialog(
                sourceId = src.id.toLong(),
                sourceName = "${src.name} (${src.lang.uppercase()})",
                onDismiss = { settingsSource = null },
            )
        }
        return
    }

    var sources by remember { mutableStateOf<List<SourceDataClass>>(emptyList()) }
    var sourcePkgMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var filter by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { SuwayomiEngine.getSources() }
            .onSuccess { sources = it }
        runCatching { SuwayomiEngine.getSourcePkgNameMap() }
            .onSuccess { sourcePkgMap = it }
        loading = false
    }

    val showNsfw = DesktopPreferences.showNsfw
    val filtered =
        remember(sources, filter, showNsfw) {
            sources.filter { src ->
                (showNsfw || !src.isNsfw) &&
                    (
                        filter.isBlank() ||
                            src.name.contains(filter, ignoreCase = true) ||
                            src.lang.contains(filter, ignoreCase = true)
                    )
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Sources (${filtered.size})", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Filter source / bahasa...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                )
                OutlinedButton(onClick = onGoToExtensions) {
                    Text("Kelola Extensions")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            filtered.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Belum ada source terpasang", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onGoToExtensions) { Text("Install Extensions") }
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.id }) { src ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedSource = src },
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
                                    ExtensionIconImage(
                                        pkgName = sourcePkgMap[src.id],
                                        contentDescription = src.name,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = src.name + if (src.isNsfw) "  [18+]" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Lang: ${src.lang.uppercase()}" + (src.baseUrl?.let { "  •  $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (src.supportsLatest) "Popular / Latest" else "Popular",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (src.isConfigurable) {
                                        IconButton(onClick = { settingsSource = src }) {
                                            Icon(Icons.Filled.Settings, contentDescription = "Pengaturan ${src.name}")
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

    settingsSource?.let { src ->
        SourceSettingsDialog(
            sourceId = src.id.toLong(),
            sourceName = "${src.name} (${src.lang.uppercase()})",
            onDismiss = { settingsSource = null },
        )
    }
}

@Composable
private fun SourceCatalogView(
    source: SourceDataClass,
    onBack: () -> Unit,
    onOpenManga: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sourceIdLong = source.id.toLong()
    var mode by remember { mutableStateOf("popular") }
    var searchText by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(1) }
    var mangas by remember { mutableStateOf<List<MangaDataClass>>(emptyList()) }
    var hasNextPage by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var filterList by remember(source.id) { mutableStateOf<FilterList?>(null) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var filterApplyTick by remember { mutableStateOf(0) }

    LaunchedEffect(source.id) {
        runCatching { SuwayomiEngine.getSourceFilterList(sourceIdLong) }
            .onSuccess { filterList = it }
    }

    fun loadPage(targetPage: Int, append: Boolean) {
        scope.launch {
            loading = true
            errorMsg = null
            runCatching {
                when (mode) {
                    "filter" -> {
                        val fl = filterList ?: SuwayomiEngine.getSourceFilterList(sourceIdLong)
                        SuwayomiEngine.searchMangaWithFilters(sourceIdLong, activeQuery, targetPage, fl)
                    }

                    "search" -> SuwayomiEngine.searchManga(sourceIdLong, activeQuery, targetPage)
                    "latest" -> SuwayomiEngine.getMangaList(sourceIdLong, targetPage, popular = false)
                    else -> SuwayomiEngine.getMangaList(sourceIdLong, targetPage, popular = true)
                }
            }.onSuccess { result ->
                mangas = if (append) (mangas + result.mangaList).distinctBy { it.id } else result.mangaList
                hasNextPage = result.hasNextPage
                page = targetPage
            }.onFailure { err ->
                io.github.oshai.kotlinlogging.KotlinLogging.logger("BrowseScreen").warn(err) {
                    "Failed loading ${source.name} (${source.baseUrl})"
                }
                val rootCause = generateSequence(err) { it.cause }.last()
                errorMsg =
                    listOfNotNull(
                        rootCause::class.simpleName,
                        rootCause.message?.takeIf { it.isNotBlank() },
                    ).joinToString(": ").ifBlank { "Gagal memuat daftar manga" }
            }
            loading = false
        }
    }

    LaunchedEffect(source.id, mode, activeQuery, filterApplyTick) {
        loadPage(1, append = false)
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(source.name, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = mode == "popular",
                onClick = { mode = "popular" },
                label = { Text("Popular") },
            )
            if (source.supportsLatest) {
                FilterChip(
                    selected = mode == "latest",
                    onClick = { mode = "latest" },
                    label = { Text("Latest") },
                )
            }
            Spacer(Modifier.weight(1f))
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Cari judul...") },
                singleLine = true,
                modifier = Modifier.width(220.dp),
            )
            Button(
                onClick = {
                    if (searchText.isNotBlank()) {
                        activeQuery = searchText.trim()
                        mode = if (filterList?.list?.isNotEmpty() == true && mode == "filter") "filter" else "search"
                    }
                },
            ) {
                Text("Cari")
            }
            if (filterList?.list?.isNotEmpty() == true) {
                OutlinedButton(onClick = { showFilterDialog = true }) {
                    Icon(Icons.Filled.FilterList, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Filter")
                }
            }
            if (source.baseUrl != null) {
                IconButton(
                    onClick = {
                        InteractiveWebViewWindow.open(
                            initialUrl = source.baseUrl!!,
                            title = source.name,
                            onCookiesSynced = { loadPage(1, append = false) },
                        )
                    },
                ) {
                    Icon(Icons.Filled.Public, contentDescription = "Buka di WebView (Chromium)")
                }
            }
            if (source.isConfigurable) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Pengaturan ${source.name}")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (errorMsg != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                if (source.baseUrl != null) {
                    OutlinedButton(
                        onClick = {
                            InteractiveWebViewWindow.open(
                                initialUrl = source.baseUrl!!,
                                title = source.name,
                                onCookiesSynced = { loadPage(1, append = false) },
                            )
                        },
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Buka di WebView (Chromium)")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (loading && mangas.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = DesktopPreferences.libraryGridSize.minDp.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(mangas, key = { it.id }) { manga ->
                    MangaGridCard(manga = manga, onClick = { onOpenManga(manga.id) })
                }
            }

            if (hasNextPage) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Button(
                        enabled = !loading,
                        onClick = { loadPage(page + 1, append = true) },
                    ) {
                        Text(if (loading) "Memuat..." else "Muat Halaman ${page + 1}")
                    }
                }
            }
        }
    }

    if (showFilterDialog && filterList != null) {
        SourceFilterDialog(
            sourceName = source.name,
            filterList = filterList!!,
            onReset = {
                scope.launch {
                    runCatching { SuwayomiEngine.getSourceFilterList(sourceIdLong) }
                        .onSuccess { filterList = it }
                }
            },
            onApply = {
                showFilterDialog = false
                activeQuery = searchText.trim()
                mode = "filter"
                filterApplyTick++
            },
            onDismiss = { showFilterDialog = false },
        )
    }
}
