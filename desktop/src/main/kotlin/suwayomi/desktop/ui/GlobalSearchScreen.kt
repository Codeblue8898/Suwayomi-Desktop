package suwayomi.desktop.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass

private sealed class GlobalSourceResult {
    data object Loading : GlobalSourceResult()

    data class Success(val mangas: List<MangaDataClass>) : GlobalSourceResult()

    data class Error(val message: String) : GlobalSourceResult()
}

@Composable
fun GlobalSearchScreen(
    onOpenManga: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var activeSources by remember { mutableStateOf<List<SourceDataClass>>(emptyList()) }
    val results = remember { mutableStateMapOf<String, GlobalSourceResult>() }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    fun runGlobalSearch() {
        val term = query.trim()
        if (term.isEmpty()) return
        searchJob?.cancel()
        results.clear()
        searchJob =
            scope.launch {
                val showNsfw = DesktopPreferences.showNsfw
                val sources = SuwayomiEngine.getSources().filter { showNsfw || !it.isNsfw }
                activeSources = sources
                sources.forEach { src ->
                    results[src.id] = GlobalSourceResult.Loading
                    launch {
                        runCatching { SuwayomiEngine.searchManga(src.id.toLong(), term, 1) }
                            .onSuccess { page -> results[src.id] = GlobalSourceResult.Success(page.mangaList) }
                            .onFailure { err -> results[src.id] = GlobalSourceResult.Error(err.message ?: "Error") }
                    }
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text(tr("Global Search", "Pencarian Global", "全体検索", "Búsqueda Global", "Busca Global", "통합 검색", "全局搜索"), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Search manga title across all installed sources...", "Cari judul manga di semua source terpasang...")) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { runGlobalSearch() }) {
                Text(tr("Search All", "Cari Semua", "すべて検索", "Buscar Todo", "Buscar Tudo", "전체 검색", "全部搜索"))
            }
        }

        Spacer(Modifier.height(14.dp))

        if (activeSources.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = tr("Enter a manga title above to search across all installed sources simultaneously.", "Masukkan judul manga di atas untuk mencari sekaligus di seluruh source yang terpasang."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(activeSources, key = { it.id }) { src ->
                    val res = results[src.id] ?: GlobalSourceResult.Loading
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("${src.name} (${src.lang.uppercase()})", style = MaterialTheme.typography.titleMedium)
                            when (res) {
                                is GlobalSourceResult.Loading -> CircularProgressIndicator(modifier = Modifier.width(16.dp).height(16.dp), strokeWidth = 2.dp)
                                is GlobalSourceResult.Success -> Text("(${res.mangas.size})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                is GlobalSourceResult.Error -> Text(res.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (res is GlobalSourceResult.Success && res.mangas.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(res.mangas.take(15), key = { it.id }) { manga ->
                                    Box(modifier = Modifier.width(140.dp)) {
                                        MangaGridCard(manga = manga, onClick = { onOpenManga(manga.id) })
                                    }
                                }
                            }
                        } else if (res is GlobalSourceResult.Success) {
                            Text(tr("No results found.", "Tidak ditemukan hasil."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}
