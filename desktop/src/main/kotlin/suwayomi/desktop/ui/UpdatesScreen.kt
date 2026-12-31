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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.model.dataclass.ChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dayTabFormatter = DateTimeFormatter.ofPattern("dd MMM")
private val dayFullFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

private data class MangaDayGroup(
    val day: LocalDate,
    val manga: MangaDataClass,
    val chapters: List<ChapterDataClass>,
) {
    val groupKey: String get() = "${day}:${manga.id}"
}

private data class DaySection(
    val day: LocalDate,
    val tabLabel: String,
    val fullLabel: String,
    val mangaGroups: List<MangaDayGroup>,
) {
    val chapterCount: Int get() = mangaGroups.sumOf { it.chapters.size }
}

private fun formatDayTabLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> tr("Today", "Hari Ini", "今日", "Hoy", "Hoje", "오늘", "今天")
        today.minusDays(1) -> tr("Yesterday", "Kemarin", "昨日", "Ayer", "Ontem", "어제", "昨天")
        else -> day.format(dayTabFormatter)
    }
}

private fun formatDayFullLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "${tr("Today", "Hari Ini", "今日", "Hoy", "Hoje", "오늘", "今天")} (${day.format(dayFullFormatter)})"
        today.minusDays(1) -> "${tr("Yesterday", "Kemarin", "昨日", "Ayer", "Ontem", "어제", "昨天")} (${day.format(dayFullFormatter)})"
        else -> day.format(dayFullFormatter)
    }
}

@Composable
fun UpdatesScreen(
    onOpenManga: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var updates by remember { mutableStateOf<List<MangaChapterDataClass>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) } // null = All (or auto-select first day)
    var showAllDays by remember { mutableStateOf(false) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    fun reload() {
        scope.launch {
            loading = true
            runCatching { SuwayomiEngine.getAllRecentUpdates() }
                .onSuccess { updates = it }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    val daySections =
        remember(updates) {
            val zone = ZoneId.systemDefault()
            updates
                .groupBy { item ->
                    Instant.ofEpochSecond(item.chapter.fetchedAt).atZone(zone).toLocalDate()
                }.entries
                .sortedByDescending { it.key }
                .map { (day, dayItems) ->
                    val mangaGroups =
                        dayItems
                            .groupBy { it.manga.id }
                            .values
                            .map { sameMangaItems ->
                                MangaDayGroup(
                                    day = day,
                                    manga = sameMangaItems.first().manga,
                                    chapters = sameMangaItems.map { it.chapter },
                                )
                            }
                    DaySection(
                        day = day,
                        tabLabel = formatDayTabLabel(day),
                        fullLabel = formatDayFullLabel(day),
                        mangaGroups = mangaGroups,
                    )
                }
        }

    // Default to the latest day tab when loaded
    LaunchedEffect(daySections) {
        if (!showAllDays && (selectedDay == null || daySections.none { it.day == selectedDay })) {
            selectedDay = daySections.firstOrNull()?.day
        }
    }

    val visibleSections =
        remember(daySections, selectedDay, showAllDays) {
            if (showAllDays) {
                daySections
            } else {
                daySections.filter { it.day == selectedDay }
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("${tr("Updates", "Updates", "更新", "Actualizaciones", "Atualizações", "업데이트", "更新")} (${updates.size})", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = tr("Select a day tab below • Chapters from the same manga are grouped in a dropdown", "Pilih tab hari di bawah • Manga yang sama diringkas dalam dropdown"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh Updates")
            }
        }

        if (daySections.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(daySections, key = { it.day.toString() }) { sec ->
                    FilterChip(
                        selected = !showAllDays && selectedDay == sec.day,
                        onClick = {
                            showAllDays = false
                            selectedDay = sec.day
                        },
                        label = { Text("${sec.tabLabel} (${sec.chapterCount})") },
                    )
                }
                item(key = "all_days_tab") {
                    FilterChip(
                        selected = showAllDays,
                        onClick = { showAllDays = true },
                        label = { Text("${tr("All", "Semua", "すべて", "Todo", "Tudo", "전체", "全部")} (${updates.size})") },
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

            visibleSections.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("No recent chapter updates in Library yet.", "Belum ada update chapter terbaru di Library."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    visibleSections.forEach { section ->
                        item(key = "header:${section.day}") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = section.fullLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "${section.chapterCount} chapter • ${section.mangaGroups.size} manga",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        items(section.mangaGroups, key = { it.groupKey }) { group ->
                            val isMultiple = group.chapters.size > 1
                            val isExpanded = expandedGroups[group.groupKey] == true

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (isMultiple) {
                                                        expandedGroups[group.groupKey] = !isExpanded
                                                    } else {
                                                        onOpenManga(group.manga.id)
                                                    }
                                                }.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        MangaCoverImage(
                                            mangaId = group.manga.id,
                                            contentDescription = group.manga.title,
                                            modifier =
                                                Modifier
                                                    .width(48.dp)
                                                    .aspectRatio(0.7f)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { onOpenManga(group.manga.id) },
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = group.manga.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (isMultiple) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier =
                                                            Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                                    ) {
                                                        Text(
                                                            text = "+${group.chapters.size} chapter baru",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                    }
                                                    Text(
                                                        text = "Terbaru: ${group.chapters.first().name}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            } else {
                                                val singleCh = group.chapters.first()
                                                Text(
                                                    text = singleCh.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = timeFormatter.format(Instant.ofEpochSecond(singleCh.fetchedAt)),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        if (isMultiple) {
                                            IconButton(onClick = { expandedGroups[group.groupKey] = !isExpanded }) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                                    contentDescription = if (isExpanded) "Tutup daftar chapter" else "Buka daftar chapter",
                                                )
                                            }
                                        }
                                    }

                                    if (isMultiple && isExpanded) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                        ) {
                                            group.chapters.forEachIndexed { idx, ch ->
                                                Row(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxWidth()
                                                            .clickable { onOpenManga(group.manga.id) }
                                                            .padding(vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = ch.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = timeFormatter.format(Instant.ofEpochSecond(ch.fetchedAt)),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (idx < group.chapters.lastIndex) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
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
}
