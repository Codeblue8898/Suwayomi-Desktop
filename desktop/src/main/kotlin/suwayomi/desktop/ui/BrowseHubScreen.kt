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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import java.awt.Desktop
import java.net.URI
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.stringsFor
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.model.dataclass.ExtensionDataClass
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass

@Composable
fun BrowseHubScreen(
    initialTab: Int,
    onTabChanged: (Int) -> Unit,
    onOpenManga: (Int) -> Unit,
    onExtensionUpdatesChanged: (Int) -> Unit = {},
) {
    val strings = stringsFor(DesktopPreferences.appLanguage)
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = {
                    activeTab = 0
                    onTabChanged(0)
                },
                text = { Text(strings.tabSources) },
            )
            Tab(
                selected = activeTab == 1,
                onClick = {
                    activeTab = 1
                    onTabChanged(1)
                },
                text = { Text(strings.tabExtensions) },
            )
            Tab(
                selected = activeTab == 2,
                onClick = {
                    activeTab = 2
                    onTabChanged(2)
                },
                text = { Text(strings.tabGlobalSearch) },
            )
            Tab(
                selected = activeTab == 3,
                onClick = {
                    activeTab = 3
                    onTabChanged(3)
                },
                text = { Text(strings.tabMigrate) },
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                0 -> {
                    BrowseScreen(
                        onOpenManga = onOpenManga,
                        onGoToExtensions = {
                            activeTab = 1
                            onTabChanged(1)
                        },
                    )
                }

                1 -> {
                    ExtensionsTabContent(
                        onExtensionUpdatesChanged = onExtensionUpdatesChanged,
                    )
                }

                2 -> {
                    GlobalSearchScreen(onOpenManga = onOpenManga)
                }

                else -> {
                    MigrateScreen(onOpenManga = onOpenManga)
                }
            }
        }
    }
}

@Composable
private fun ExtensionsTabContent(
    onExtensionUpdatesChanged: (Int) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var repos by remember { mutableStateOf(SuwayomiEngine.getExtensionRepos()) }
    var newRepoUrl by remember { mutableStateOf("") }
    var extensions by remember { mutableStateOf<List<ExtensionDataClass>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var busyPkg by remember { mutableStateOf<String?>(null) }
    var updatingAll by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var activeSourceSettings by remember { mutableStateOf<SourceDataClass?>(null) }
    var pickSourcesForExt by remember { mutableStateOf<Pair<String, List<SourceDataClass>>?>(null) }

    fun loadExtensions(
        forceRefresh: Boolean,
        showSpinner: Boolean = true,
    ) {
        scope.launch {
            if (showSpinner) loading = true
            if (forceRefresh) statusMsg = "Memperbarui daftar ekstensi dari repository..."
            runCatching { SuwayomiEngine.getExtensions(forceRefresh = forceRefresh) }
                .onSuccess { list ->
                    extensions =
                        list.sortedWith(
                            compareByDescending<ExtensionDataClass> { it.hasUpdate }
                                .thenByDescending { it.installed }
                                .thenBy { it.name.lowercase() },
                        )
                    onExtensionUpdatesChanged(list.count { it.installed && it.hasUpdate })
                    if (forceRefresh) statusMsg = "Daftar ekstensi diperbarui (${list.size})."
                }.onFailure { err ->
                    statusMsg = "Error: ${err.message}"
                }
            loading = false
        }
    }

    LaunchedEffect(Unit) { loadExtensions(forceRefresh = false) }

    val strings = stringsFor(DesktopPreferences.appLanguage)
    val showNsfw = DesktopPreferences.showNsfw
    val enabledLangs = DesktopPreferences.enabledSourceLangs
    val filtered =
        remember(extensions, search, showNsfw, enabledLangs) {
            extensions.filter { ext ->
                val langOk =
                    enabledLangs.isEmpty() ||
                        ext.installed ||
                        enabledLangs.any { it.equals(ext.lang, ignoreCase = true) }
                (showNsfw || !ext.isNsfw) &&
                    langOk &&
                    (
                        search.isBlank() ||
                            ext.name.contains(search, ignoreCase = true) ||
                            ext.lang.contains(search, ignoreCase = true) ||
                            ext.pkgName.contains(search, ignoreCase = true)
                    )
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        val updatable = extensions.filter { it.installed && it.hasUpdate }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Extensions (${filtered.size})", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (updatable.isNotEmpty()) {
                    Button(
                        enabled = !updatingAll && busyPkg == null,
                        onClick = {
                            scope.launch {
                                updatingAll = true
                                var okCount = 0
                                var errCount = 0
                                updatable.forEachIndexed { i, ext ->
                                    busyPkg = ext.pkgName
                                    statusMsg = "Memperbarui (${i + 1}/${updatable.size}): ${ext.name}..."
                                    runCatching { SuwayomiEngine.updateExtension(ext.pkgName) }
                                        .onSuccess { okCount++ }
                                        .onFailure { errCount++ }
                                }
                                busyPkg = null
                                updatingAll = false
                                statusMsg = "Update Semua selesai! Berhasil: $okCount, Gagal: $errCount."
                                loadExtensions(forceRefresh = false, showSpinner = false)
                            }
                        },
                    ) {
                        Text(if (updatingAll) "Updating..." else strings.updateAll(updatable.size))
                    }
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(tr("Search extension / language (en, id)...", "Cari extension / bahasa (id, en)...")) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.width(280.dp),
                )
                IconButton(enabled = !updatingAll, onClick = { loadExtensions(forceRefresh = true) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh Extensions")
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Extension Repositories (Komikku / Mihon index.min.json)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { runCatching { Desktop.getDesktop().browse(URI("https://wotaku.wiki/")) } },
                        ) {
                            Text(tr("Find Repos (Wotaku.wiki)", "Cari Repo (Wotaku.wiki)"))
                        }
                        TextButton(
                            onClick = { runCatching { Desktop.getDesktop().browse(URI("https://mihon.app/docs/faq/")) } },
                        ) {
                            Text("Mihon FAQ")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newRepoUrl,
                        onValueChange = { newRepoUrl = it },
                        placeholder = { Text("https://.../index.min.json") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (newRepoUrl.isNotBlank()) {
                                val url = newRepoUrl.trim()
                                scope.launch {
                                    SuwayomiEngine.addExtensionRepo(url)
                                    repos = SuwayomiEngine.getExtensionRepos()
                                    newRepoUrl = ""
                                    loadExtensions(forceRefresh = true)
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Add Repo", "Tambah Repo"))
                    }
                }
                if (repos.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    repos.forEach { repo ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(repo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        SuwayomiEngine.removeExtensionRepo(repo)
                                        repos = SuwayomiEngine.getExtensionRepos()
                                        loadExtensions(forceRefresh = true)
                                    }
                                },
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus repo")
                            }
                        }
                    }
                }
            }
        }

        if (statusMsg != null) {
            Spacer(Modifier.height(8.dp))
            Text(statusMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            filtered.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (repos.isEmpty()) "Tambahkan URL Extension Repository di atas untuk mulai meng-install ekstensi." else "Tidak ada ekstensi yang cocok.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.pkgName }) { ext ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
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
                                        pkgName = ext.pkgName,
                                        contentDescription = ext.name,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ext.name + if (ext.isNsfw) "  [18+]" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text =
                                                "${ext.lang.uppercase()}  •  v${ext.versionName}" +
                                                    (if (ext.hasUpdate) "  •  Update tersedia!" else "") +
                                                    "  •  ${ext.pkgName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (ext.hasUpdate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val isBusy = busyPkg == ext.pkgName
                                    if (ext.installed) {
                                        if (ext.hasUpdate) {
                                            Button(
                                                enabled = !isBusy,
                                                onClick = {
                                                    scope.launch {
                                                        busyPkg = ext.pkgName
                                                        statusMsg = "Memperbarui ${ext.name}..."
                                                        runCatching { SuwayomiEngine.updateExtension(ext.pkgName) }
                                                            .onSuccess { statusMsg = "${ext.name} berhasil diperbarui!" }
                                                            .onFailure { statusMsg = "Gagal update: ${it.message}" }
                                                        busyPkg = null
                                                        loadExtensions(forceRefresh = false, showSpinner = false)
                                                    }
                                                },
                                            ) {
                                                Text(if (isBusy) "Updating..." else "Update")
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    val extSources = SuwayomiEngine.getSourcesForExtension(ext.pkgName)
                                                    when {
                                                        extSources.size == 1 -> activeSourceSettings = extSources.first()
                                                        extSources.size > 1 -> pickSourcesForExt = ext.name to extSources
                                                        else -> statusMsg = "${ext.name} tidak memiliki pengaturan source."
                                                    }
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Filled.Settings, contentDescription = "Pengaturan ${ext.name}")
                                        }
                                        OutlinedButton(
                                            enabled = !isBusy,
                                            onClick = {
                                                scope.launch {
                                                    busyPkg = ext.pkgName
                                                    statusMsg = "Menghapus ${ext.name}..."
                                                    runCatching { SuwayomiEngine.uninstallExtension(ext.pkgName) }
                                                        .onSuccess { statusMsg = "${ext.name} dihapus." }
                                                        .onFailure { statusMsg = "Gagal hapus: ${it.message}" }
                                                    busyPkg = null
                                                    loadExtensions(forceRefresh = false, showSpinner = false)
                                                }
                                            },
                                        ) {
                                            Text(if (isBusy) "..." else "Uninstall")
                                        }
                                    } else {
                                        Button(
                                            enabled = !isBusy,
                                            onClick = {
                                                scope.launch {
                                                    busyPkg = ext.pkgName
                                                    statusMsg = "Meng-install ${ext.name} (konversi APK -> JVM)..."
                                                    runCatching { SuwayomiEngine.installExtension(ext.pkgName) }
                                                        .onSuccess { statusMsg = "${ext.name} berhasil terpasang!" }
                                                        .onFailure { statusMsg = "Gagal install: ${it.message}" }
                                                    busyPkg = null
                                                    loadExtensions(forceRefresh = false, showSpinner = false)
                                                }
                                            },
                                        ) {
                                            Text(if (isBusy) "Installing..." else "Install")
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

    pickSourcesForExt?.let { (extName, extSources) ->
        AlertDialog(
            onDismissRequest = { pickSourcesForExt = null },
            title = { Text("Pilih Source ($extName)") },
            text = {
                LazyColumn {
                    items(extSources, key = { it.id }) { src ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickSourcesForExt = null
                                        activeSourceSettings = src
                                    }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("${src.name} (${src.lang.uppercase()})")
                            Text(
                                text = if (src.isConfigurable) "Atur" else "-",
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickSourcesForExt = null }) { Text("Tutup") }
            },
        )
    }

    activeSourceSettings?.let { src ->
        SourceSettingsDialog(
            sourceId = src.id.toLong(),
            sourceName = "${src.name} (${src.lang.uppercase()})",
            onDismiss = { activeSourceSettings = null },
        )
    }
}
