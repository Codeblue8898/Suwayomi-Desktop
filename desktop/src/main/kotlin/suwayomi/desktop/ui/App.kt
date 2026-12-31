package suwayomi.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.stringsFor
import suwayomi.tachidesk.manga.model.dataclass.ChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass

enum class NavTab(
    val label: String,
    val icon: ImageVector,
) {
    Library("Library", Icons.Filled.CollectionsBookmark),
    Updates("Updates", Icons.Filled.NewReleases),
    History("History", Icons.Filled.History),
    Browse("Browse", Icons.Filled.Explore),
    Downloads("Downloads", Icons.Filled.Download),
    Settings("Settings", Icons.Filled.Settings),
}

data class ReaderSession(
    val manga: MangaDataClass,
    val chapters: List<ChapterDataClass>,
    val currentChapterIndexInList: Int,
)

@Composable
fun SuwayomiDesktopApp(
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val strings = stringsFor(DesktopPreferences.appLanguage)
    var selectedTab by remember { mutableStateOf(NavTab.Library) }
    var selectedMangaId by remember { mutableStateOf<Int?>(null) }
    var readerSession by remember { mutableStateOf<ReaderSession?>(null) }
    var browseSubTab by remember { mutableStateOf(0) } // 0 = Sources, 1 = Extensions, 2 = Global Search, 3 = Migrate
    var extUpdateCount by remember { mutableStateOf(0) }
    var showExtUpdateBanner by remember { mutableStateOf(false) }

    // Automatically check installed extension updates on app startup
    LaunchedEffect(Unit) {
        runCatching {
            val exts = SuwayomiEngine.getExtensions(forceRefresh = true)
            exts.count { it.installed && it.hasUpdate }
        }.onSuccess { count ->
            extUpdateCount = count
            if (count > 0) {
                showExtUpdateBanner = true
            }
        }
    }

    val activeReader = readerSession
    if (activeReader != null) {
        ReaderScreen(
            session = activeReader,
            isFullscreen = isFullscreen,
            onToggleFullscreen = onToggleFullscreen,
            onChangeChapter = { newListIdx ->
                readerSession = activeReader.copy(currentChapterIndexInList = newListIdx)
            },
            onClose = {
                if (isFullscreen) onToggleFullscreen()
                readerSession = null
            },
        )
        return
    }

    Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxHeight().padding(vertical = 10.dp),
        ) {
            NavTab.entries.forEach { tab ->
                val tabLabel =
                    when (tab) {
                        NavTab.Library -> strings.navLibrary
                        NavTab.Updates -> strings.navUpdates
                        NavTab.History -> strings.navHistory
                        NavTab.Browse -> strings.navBrowse
                        NavTab.Downloads -> strings.navDownloads
                        NavTab.Settings -> strings.navSettings
                    }
                NavigationRailItem(
                    selected = selectedTab == tab && selectedMangaId == null,
                    onClick = {
                        selectedMangaId = null
                        selectedTab = tab
                    },
                    icon = {
                        if (tab == NavTab.Browse && extUpdateCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge { Text("$extUpdateCount") }
                                },
                            ) {
                                Icon(tab.icon, contentDescription = tabLabel)
                            }
                        } else {
                            Icon(tab.icon, contentDescription = tabLabel)
                        }
                    },
                    label = { Text(tabLabel) },
                )
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (showExtUpdateBanner && extUpdateCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = Icons.Filled.NewReleases,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = strings.extUpdatesAvailable(extUpdateCount),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    selectedMangaId = null
                                    browseSubTab = 1
                                    selectedTab = NavTab.Browse
                                    showExtUpdateBanner = false
                                },
                            ) {
                                Text(strings.viewAndUpdate)
                            }
                            TextButton(onClick = { showExtUpdateBanner = false }) {
                                Text(strings.close, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val openMangaId = selectedMangaId
            if (openMangaId != null) {
                MangaDetailScreen(
                    mangaId = openMangaId,
                    onBack = { selectedMangaId = null },
                    onOpenChapter = { manga, chapters, listIdx ->
                        readerSession = ReaderSession(manga, chapters, listIdx)
                    },
                )
            } else {
                when (selectedTab) {
                    NavTab.Library -> {
                        LibraryScreen(
                            onOpenManga = { selectedMangaId = it },
                            onQuickRead = { manga ->
                                scope.launch {
                                    val chapters = runCatching { SuwayomiEngine.getChapters(manga.id, onlineFetch = false) }.getOrDefault(emptyList())
                                    if (chapters.isNotEmpty()) {
                                        val nextUnread = chapters.indexOfLast { !it.read }.takeIf { it >= 0 } ?: chapters.lastIndex
                                        readerSession = ReaderSession(manga, chapters, nextUnread)
                                    } else {
                                        selectedMangaId = manga.id
                                    }
                                }
                            },
                            onGoToBrowse = {
                                browseSubTab = 0
                                selectedTab = NavTab.Browse
                            },
                        )
                    }

                    NavTab.Updates -> {
                        UpdatesScreen(
                            onOpenManga = { selectedMangaId = it },
                        )
                    }

                    NavTab.History -> {
                        HistoryScreen(
                            onOpenManga = { selectedMangaId = it },
                        )
                    }

                    NavTab.Browse -> {
                        BrowseHubScreen(
                            initialTab = browseSubTab,
                            onTabChanged = { browseSubTab = it },
                            onOpenManga = { selectedMangaId = it },
                            onExtensionUpdatesChanged = { count ->
                                extUpdateCount = count
                                if (count == 0) showExtUpdateBanner = false
                            },
                        )
                    }

                    NavTab.Downloads -> {
                        DownloadQueueScreen()
                    }

                    NavTab.Settings -> {
                        SettingsScreen()
                    }
                }
            }
            }
        }
    }
}
