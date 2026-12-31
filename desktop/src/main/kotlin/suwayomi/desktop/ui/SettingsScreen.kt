package suwayomi.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.network.DohProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import suwayomi.desktop.core.AppLanguage
import suwayomi.desktop.core.DesktopPreferences
import suwayomi.desktop.core.GridCardSize
import suwayomi.desktop.core.KomikkuThemePreset
import suwayomi.desktop.core.LibraryDisplayMode
import suwayomi.desktop.core.ReaderBackground
import suwayomi.desktop.core.ReaderMode
import suwayomi.desktop.core.ReaderPreloadMode
import suwayomi.desktop.core.SuwayomiEngine
import suwayomi.desktop.core.ThemeMode
import suwayomi.desktop.core.commonSourceLanguages
import suwayomi.desktop.core.stringsFor
import suwayomi.desktop.core.tr
import suwayomi.tachidesk.manga.impl.backup.proto.ProtoBackupImport
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass
import suwayomi.tachidesk.manga.model.dataclass.TrackerDataClass
import suwayomi.tachidesk.server.serverConfig
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import java.time.LocalDate

private enum class SettingsSection(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    Appearance("Appearance", "Tema, warna Komikku, mode AMOLED", Icons.Filled.Palette),
    Library("Library", "Tampilan grid, badge, auto-update", Icons.Filled.CollectionsBookmark),
    Reader("Reader", "Mode baca, background, lebar halaman", Icons.AutoMirrored.Filled.MenuBook),
    Downloads("Downloads", "Folder download, format CBZ", Icons.Filled.CloudDownload),
    Browse("Browse & Extensions", "NSFW, repo, pengaturan tiap extension", Icons.Filled.Explore),
    Tracking("Tracking", "Sinkronisasi AniList, MAL, Kitsu, dll.", Icons.Filled.Sync),
    DataStorage("Data & Backup", "Export/Import .tachibk, cache, folder", Icons.Filled.Storage),
    Advanced("Network & Advanced", "User-Agent, Cookies, DoH, Proxy, KCEF", Icons.Filled.Tune),
    About("About", "Info aplikasi & arsitektur native", Icons.Filled.Info),
}

@Composable
fun SettingsScreen() {
    val strings = stringsFor(DesktopPreferences.appLanguage)
    var selectedSection by remember { mutableStateOf(SettingsSection.Appearance) }
    var activeSourceSettings by remember { mutableStateOf<SourceDataClass?>(null) }

    fun sectionTitle(section: SettingsSection): String =
        when (section) {
            SettingsSection.Appearance -> strings.secAppearance
            SettingsSection.Library -> strings.secLibrary
            SettingsSection.Reader -> strings.secReader
            SettingsSection.Downloads -> strings.secDownloads
            SettingsSection.Browse -> strings.secBrowse
            SettingsSection.Tracking -> strings.secTracking
            SettingsSection.DataStorage -> strings.secDataStorage
            SettingsSection.Advanced -> strings.secAdvanced
            SettingsSection.About -> strings.secAbout
        }

    fun sectionSubtitle(section: SettingsSection): String =
        when (section) {
            SettingsSection.Appearance -> strings.secAppearanceSub
            SettingsSection.Library -> strings.secLibrarySub
            SettingsSection.Reader -> strings.secReaderSub
            SettingsSection.Downloads -> strings.secDownloadsSub
            SettingsSection.Browse -> strings.secBrowseSub
            SettingsSection.Tracking -> strings.secTrackingSub
            SettingsSection.DataStorage -> strings.secDataStorageSub
            SettingsSection.Advanced -> strings.secAdvancedSub
            SettingsSection.About -> strings.secAboutSub
        }

    Row(modifier = Modifier.fillMaxSize()) {
        // Left Komikku Settings Category List
        Column(
            modifier =
                Modifier
                    .width(270.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
            SettingsSection.entries.forEach { section ->
                val isSelected = selectedSection == section
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            ).clickable { selectedSection = section }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = sectionTitle(section),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = sectionSubtitle(section),
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                }
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

        // Right Settings Detail Pane
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(sectionTitle(selectedSection), style = MaterialTheme.typography.headlineMedium)

            when (selectedSection) {
                SettingsSection.Appearance -> AppearanceSettingsPane()
                SettingsSection.Library -> LibrarySettingsPane()
                SettingsSection.Reader -> ReaderSettingsPane()
                SettingsSection.Downloads -> DownloadsSettingsPane()
                SettingsSection.Browse -> BrowseExtensionsSettingsPane(onOpenSourceSettings = { activeSourceSettings = it })
                SettingsSection.Tracking -> TrackingSettingsPane()
                SettingsSection.DataStorage -> DataBackupSettingsPane()
                SettingsSection.Advanced -> NetworkAdvancedSettingsPane()
                SettingsSection.About -> AboutSettingsPane()
            }
        }
    }

    activeSourceSettings?.let { src ->
        SourceSettingsDialog(
            sourceId = src.id.toLong(),
            sourceName = "${src.name} (${src.lang.uppercase()})",
            onDismiss = { activeSourceSettings = null },
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppearanceSettingsPane() {
    val strings = stringsFor(DesktopPreferences.appLanguage)

    SettingsGroupCard(strings.appLanguageTitle) {
        Text(
            text = strings.appLanguageSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.chunked(4).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { lang ->
                        FilterChip(
                            selected = DesktopPreferences.appLanguage == lang,
                            onClick = { DesktopPreferences.updateAppLanguage(lang) },
                            label = { Text(lang.label) },
                        )
                    }
                }
            }
        }
    }

    SettingsGroupCard(tr("Theme Mode", "Mode Tema", "テーマモード", "Modo de tema", "Modo de tema", "테마 모드", "主题模式")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = DesktopPreferences.themeMode == mode,
                    onClick = { DesktopPreferences.updateThemeMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
    }

    SettingsGroupCard(tr("Komikku Color Palette", "Palet Warna Komikku", "カラーパレット", "Paleta de colores", "Paleta de cores", "색상 팔레트", "配色方案")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KomikkuThemePreset.entries.chunked(3).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { preset ->
                        FilterChip(
                            selected = DesktopPreferences.themePreset == preset,
                            onClick = { DesktopPreferences.updateThemePreset(preset) },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySettingsPane() {
    val updateInterval by serverConfig.globalUpdateInterval.collectAsState()
    val maxParallel by serverConfig.maxSourcesInParallel.collectAsState()

    SettingsGroupCard("Tampilan Library") {
        Text("Mode Tampilan", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryDisplayMode.entries.forEach { mode ->
                FilterChip(
                    selected = DesktopPreferences.libraryDisplayMode == mode,
                    onClick = { DesktopPreferences.updateLibraryDisplayMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }

        Text("Ukuran Kartu Grid", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GridCardSize.entries.forEach { size ->
                FilterChip(
                    selected = DesktopPreferences.libraryGridSize == size,
                    onClick = { DesktopPreferences.updateLibraryGridSize(size) },
                    label = { Text(size.label) },
                )
            }
        }

        HorizontalDivider()
        SwitchSettingRow(
            title = tr("Show Unread Badge", "Tampilkan Badge Unread"),
            subtitle = tr("Display unread chapter count badge on manga covers.", "Menampilkan jumlah chapter yang belum dibaca di sudut cover manga."),
            checked = DesktopPreferences.showUnreadBadge,
            onCheckedChange = { DesktopPreferences.updateShowUnreadBadge(it) },
        )
        SwitchSettingRow(
            title = tr("Show Downloaded Badge", "Tampilkan Badge Downloaded"),
            subtitle = tr("Display downloaded chapter count badge on manga covers.", "Menampilkan jumlah chapter yang sudah diunduh di sudut cover manga."),
            checked = DesktopPreferences.showDownloadBadge,
            onCheckedChange = { DesktopPreferences.updateShowDownloadBadge(it) },
        )
    }

    SettingsGroupCard(tr("Smart Update (Mihon / Komikku)", "Smart Update (ala Mihon / Komikku)")) {
        Text(
            text = tr("Enable filters below to make Library Update faster and avoid overloading sources.", "Aktifkan filter berikut agar tombol Update Library lebih cepat dan tidak membebani source secara berlebihan."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SwitchSettingRow(
            title = tr("Skip Completed manga", "Lewati manga berstatus Completed"),
            subtitle = tr("Do not check manga marked as Completed.", "Tidak mengecek ulang manga yang statusnya sudah tamat (Completed)."),
            checked = DesktopPreferences.smartUpdateSkipCompleted,
            onCheckedChange = { DesktopPreferences.updateSmartUpdateSkipCompleted(it) },
        )
        SwitchSettingRow(
            title = tr("Skip manga with Unread chapters", "Lewati manga yang masih punya chapter Unread"),
            subtitle = tr("Only update manga where all chapters have been read.", "Hanya perbarui manga yang semua chapternya sudah selesai Anda baca."),
            checked = DesktopPreferences.smartUpdateSkipUnread,
            onCheckedChange = { DesktopPreferences.updateSmartUpdateSkipUnread(it) },
        )
        SwitchSettingRow(
            title = tr("Skip Not Started manga", "Lewati manga yang belum mulai dibaca"),
            subtitle = tr("Do not check manga that have never been started.", "Tidak mengecek ulang manga yang sama sekali belum pernah dibaca."),
            checked = DesktopPreferences.smartUpdateSkipNotStarted,
            onCheckedChange = { DesktopPreferences.updateSmartUpdateSkipNotStarted(it) },
        )
    }

    SettingsGroupCard("Global Library Update (Suwayomi Core)") {
        Text(tr("Auto-Update Interval: ${if (updateInterval <= 0.0) "Disabled" else "${updateInterval.toInt()} hours"}", "Interval Auto-Update: ${if (updateInterval <= 0.0) "Nonaktif" else "${updateInterval.toInt()} jam"}"))
        Slider(
            value = updateInterval.toFloat().coerceIn(0f, 72f),
            onValueChange = { serverConfig.globalUpdateInterval.value = it.toInt().toDouble() },
            valueRange = 0f..72f,
        )
        Text(tr("Max Parallel Sources: $maxParallel", "Maksimal Source Paralel: $maxParallel"))
        Slider(
            value = maxParallel.toFloat().coerceIn(1f, 20f),
            onValueChange = { serverConfig.maxSourcesInParallel.value = it.toInt().coerceAtLeast(1) },
            valueRange = 1f..20f,
        )
    }
}

@Composable
private fun ReaderSettingsPane() {
    SettingsGroupCard(tr("Default Reading Mode", "Mode Membaca Default")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderMode.entries.forEach { mode ->
                FilterChip(
                    selected = DesktopPreferences.readerMode == mode,
                    onClick = { DesktopPreferences.updateReaderMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
    }

    SettingsGroupCard(tr("Reader Display & Behavior", "Tampilan Reader")) {
        Text(tr("Background Color", "Warna Background"), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderBackground.entries.forEach { bg ->
                FilterChip(
                    selected = DesktopPreferences.readerBackground == bg,
                    onClick = { DesktopPreferences.updateReaderBackground(bg) },
                    label = { Text(bg.label) },
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(tr("Webtoon Page Width: ${DesktopPreferences.readerWidthPercent}% of screen", "Lebar Halaman Webtoon: ${DesktopPreferences.readerWidthPercent}% layar"))
        Slider(
            value = DesktopPreferences.readerWidthPercent.toFloat(),
            onValueChange = { DesktopPreferences.updateReaderWidthPercent(it.toInt()) },
            valueRange = 40f..100f,
        )

        SwitchSettingRow(
            title = tr("Gapless Webtoon (Seamless)", "Webtoon Tanpa Celah (Seamless)"),
            subtitle = tr("Stitch consecutive pages seamlessly with 0dp spacing in Webtoon mode.", "Menyambung gambar antar halaman tanpa celah/jarak sama sekali saat mode Webtoon."),
            checked = DesktopPreferences.readerSeamlessWebtoon,
            onCheckedChange = { DesktopPreferences.updateReaderSeamlessWebtoon(it) },
        )

        SwitchSettingRow(
            title = tr("Crop Borders", "Crop Borders (Potong Pinggiran)"),
            subtitle = tr("Automatically trim excess white or black margins on manga/manhwa pages.", "Otomatis memotong pinggiran putih atau hitam berlebih pada halaman manga/manhwa."),
            checked = DesktopPreferences.readerCropBorders,
            onCheckedChange = { DesktopPreferences.updateReaderCropBorders(it) },
        )

        SwitchSettingRow(
            title = tr("Shift Double Page (+1 Cover)", "Geser Halaman Ganda (+1 Cover)"),
            subtitle = tr("Show page 1 alone as a cover so double-page spreads align properly.", "Menampilkan halaman 1 sendiri sebagai cover agar pasangan 2 halaman (spread) sejajar rapi."),
            checked = DesktopPreferences.readerDoublePageShift,
            onCheckedChange = { DesktopPreferences.updateReaderDoublePageShift(it) },
        )

        SwitchSettingRow(
            title = tr("Incognito Mode", "Mode Incognito"),
            subtitle = tr("Read without saving chapter progress or reading history.", "Membaca tanpa menyimpan progres halaman maupun riwayat bacaan (History)."),
            checked = DesktopPreferences.incognitoMode,
            onCheckedChange = { DesktopPreferences.updateIncognitoMode(it) },
        )

        SwitchSettingRow(
            title = tr("Show Page Number", "Tampilkan Nomor Halaman"),
            subtitle = tr("Display the current page indicator while reading.", "Menampilkan indikator halaman saat membaca."),
            checked = DesktopPreferences.readerShowPageNumber,
            onCheckedChange = { DesktopPreferences.updateReaderShowPageNumber(it) },
        )

        HorizontalDivider()
        Text(tr("Chapter Page Preload", "Preload Halaman Chapter"), style = MaterialTheme.typography.labelLarge)
        Text(
            text = tr("Number of upcoming pages preloaded in the background. Choose 'All Chapter Pages' for instant scrolling (uses more RAM).", "Jumlah halaman berikutnya yang dimuat otomatis di latar belakang. Pilih 'Semua Halaman' agar seluruh chapter siap dibaca instan (memakai RAM lebih besar)."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReaderPreloadMode.entries.forEach { preload ->
                FilterChip(
                    selected = DesktopPreferences.readerPreloadMode == preload,
                    onClick = { DesktopPreferences.updateReaderPreloadMode(preload) },
                    label = { Text(preload.label) },
                )
            }
        }
    }
}

@Composable
private fun DownloadsSettingsPane() {
    val downloadAsCbz by serverConfig.downloadAsCbz.collectAsState()
    val downloadsPath by serverConfig.downloadsPath.collectAsState()
    var pathDraft by remember(downloadsPath) { mutableStateOf(downloadsPath) }

    SettingsGroupCard("Pengaturan Download") {
        SwitchSettingRow(
            title = "Simpan sebagai arsip CBZ",
            subtitle = "Mengemas chapter yang diunduh ke format .cbz agar rapi dan mudah dibaca.",
            checked = downloadAsCbz,
            onCheckedChange = { serverConfig.downloadAsCbz.value = it },
        )
        HorizontalDivider()
        Text("Folder Download (kosongkan untuk default: ${SuwayomiEngine.getDownloadsRoot()})", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = pathDraft,
                onValueChange = { pathDraft = it },
                singleLine = true,
                placeholder = { Text(SuwayomiEngine.getDownloadsRoot()) },
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { serverConfig.downloadsPath.value = pathDraft.trim() }) {
                Text("Simpan")
            }
            OutlinedButton(onClick = { runCatching { Desktop.getDesktop().open(File(SuwayomiEngine.getDownloadsRoot())) } }) {
                Text("Buka Folder")
            }
        }
    }
}

@Composable
private fun BrowseExtensionsSettingsPane(
    onOpenSourceSettings: (SourceDataClass) -> Unit,
) {
    var sources by remember { mutableStateOf<List<SourceDataClass>>(emptyList()) }

    LaunchedEffect(Unit) {
        runCatching { SuwayomiEngine.getSources() }.onSuccess { sources = it }
    }

    SettingsGroupCard(tr("Content & Language Filters", "Filter Konten")) {
        val strings = stringsFor(DesktopPreferences.appLanguage)
        SwitchSettingRow(
            title = tr("Show NSFW (18+) Sources & Extensions", "Tampilkan Source & Extension NSFW (18+)"),
            subtitle = tr("Show or hide 18+ sources in Browse & Extensions.", "Menampilkan atau menyembunyikan source bertanda 18+ di tab Browse & Extensions."),
            checked = DesktopPreferences.showNsfw,
            onCheckedChange = { DesktopPreferences.updateShowNsfw(it) },
        )
        HorizontalDivider()
        Text(strings.sourceLanguagesTitle, style = MaterialTheme.typography.labelLarge)
        Text(
            text = strings.sourceLanguagesSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val enabledLangs = DesktopPreferences.enabledSourceLangs
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = enabledLangs.isEmpty(),
                    onClick = { DesktopPreferences.updateEnabledSourceLangs(emptySet()) },
                    label = { Text(strings.allLanguages) },
                )
            }
            commonSourceLanguages.chunked(4).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (code, label) ->
                        val selected = code.lowercase() in enabledLangs.map { it.lowercase() }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next =
                                    if (selected) {
                                        enabledLangs.filterNot { it.equals(code, ignoreCase = true) }.toSet()
                                    } else {
                                        enabledLangs + code
                                    }
                                DesktopPreferences.updateEnabledSourceLangs(next)
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    }

    SettingsGroupCard("Pengaturan Tiap Extension / Source") {
        val configurable = sources.filter { it.isConfigurable }
        if (configurable.isEmpty()) {
            Text(
                text = "Belum ada extension terpasang yang memiliki pengaturan khusus. Install extension di menu Browse → Extensions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = "Klik ikon gear untuk mengatur preferensi spesifik tiap extension (bahasa, kualitas gambar, mirror URL, login, dll.):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            configurable.forEach { src ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSourceSettings(src) }
                            .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(src.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Lang: ${src.lang.uppercase()}" + (src.baseUrl?.let { "  •  $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onOpenSourceSettings(src) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan ${src.name}")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun DataBackupSettingsPane() {
    val scope = rememberCoroutineScope()
    val backupInterval by serverConfig.backupInterval.collectAsState()
    val backupTTL by serverConfig.backupTTL.collectAsState()
    var statusMsg by remember { mutableStateOf<String?>(null) }

    SettingsGroupCard("Komikku / Tachiyomi Backup (.tachibk)") {
        Text(
            text = "Kompatibel penuh dengan file backup Komikku, Mihon, Tachiyomi, dan Suwayomi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val dialog = FileDialog(null as Frame?, "Export Backup (.tachibk)", FileDialog.SAVE)
                    dialog.file = "komikku-desktop-${LocalDate.now()}.tachibk"
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        scope.launch {
                            statusMsg = "Membuat backup..."
                            runCatching { SuwayomiEngine.exportTachibkBackup(File(dir, file)) }
                                .onSuccess { statusMsg = "Backup berhasil disimpan ke $dir$file" }
                                .onFailure { statusMsg = "Gagal export backup: ${it.message}" }
                        }
                    }
                },
            ) {
                Text("Export Backup (.tachibk)")
            }

            OutlinedButton(
                onClick = {
                    val dialog = FileDialog(null as Frame?, "Import Backup (.tachibk / .proto.gz)", FileDialog.LOAD)
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        scope.launch {
                            statusMsg = "Membaca file backup..."
                            runCatching { SuwayomiEngine.importTachibkBackup(File(dir, file)) }
                                .onSuccess { restoreId ->
                                    statusMsg = "Memulihkan backup..."
                                    while (true) {
                                        delay(400)
                                        when (val st = SuwayomiEngine.getBackupRestoreState(restoreId)) {
                                            is ProtoBackupImport.BackupRestoreState.RestoringCategories -> {
                                                statusMsg = "Memulihkan kategori (${st.current}/${st.totalManga})..."
                                            }

                                            is ProtoBackupImport.BackupRestoreState.RestoringMeta -> {
                                                statusMsg = "Memulihkan metadata..."
                                            }

                                            is ProtoBackupImport.BackupRestoreState.RestoringSettings,
                                            is ProtoBackupImport.BackupRestoreState.RestoringUserSettings,
                                            -> {
                                                statusMsg = "Memulihkan pengaturan..."
                                            }

                                            is ProtoBackupImport.BackupRestoreState.RestoringManga -> {
                                                statusMsg = "Memulihkan manga (${st.current}/${st.totalManga}): ${st.title}"
                                            }

                                            is ProtoBackupImport.BackupRestoreState.Success -> {
                                                statusMsg = "Restore selesai! Buka Library untuk melihat hasilnya."
                                                break
                                            }

                                            is ProtoBackupImport.BackupRestoreState.Failure -> {
                                                statusMsg = "Restore gagal! Pastikan file .tachibk / .proto.gz valid."
                                                break
                                            }

                                            else -> {
                                                // Idle / queued
                                            }
                                        }
                                    }
                                }.onFailure { statusMsg = "Gagal restore backup: ${it.message}" }
                        }
                    }
                },
            ) {
                Text("Import Backup (.tachibk)")
            }
        }
        statusMsg?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider()
        Text("Auto-Backup setiap: ${if (backupInterval == 0) "Nonaktif" else "$backupInterval hari"} (Simpan selama $backupTTL hari)")
        Slider(
            value = backupInterval.toFloat().coerceIn(0f, 14f),
            onValueChange = { serverConfig.backupInterval.value = it.toInt() },
            valueRange = 0f..14f,
        )
    }

    SettingsGroupCard("Penyimpanan & Cache") {
        Text("Data Root: ${SuwayomiEngine.getDataRoot()}", style = MaterialTheme.typography.bodySmall)
        Text("Local Manga: ${SuwayomiEngine.getLocalMangaRoot()}", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { runCatching { Desktop.getDesktop().open(File(SuwayomiEngine.getDataRoot())) } }) {
                Text("Buka Folder Data")
            }
            OutlinedButton(onClick = { runCatching { Desktop.getDesktop().open(File(SuwayomiEngine.getLocalMangaRoot())) } }) {
                Text("Buka Local Manga")
            }
            Button(
                onClick = {
                    DesktopImageCache.clearAll()
                    statusMsg = "Cache gambar di RAM dibersihkan."
                },
            ) {
                Text("Bersihkan RAM Cache")
            }
        }
    }
}

@Composable
private fun TrackingSettingsPane() {
    val scope = rememberCoroutineScope()
    var trackers by remember { mutableStateOf<List<TrackerDataClass>>(emptyList()) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var loginDialogTracker by remember { mutableStateOf<TrackerDataClass?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun reloadTrackers() {
        scope.launch {
            runCatching { SuwayomiEngine.getTrackers() }
                .onSuccess { trackers = it }
                .onFailure { statusMsg = "Gagal memuat daftar tracker: ${it.message}" }
        }
    }

    LaunchedEffect(Unit) { reloadTrackers() }

    SettingsGroupCard(tr("Tracking Services (Cross-Device Sync)", "Layanan Tracking (Sinkronisasi HP ↔ PC)")) {
        Text(
            text = tr("Connect AniList, MyAnimeList, Kitsu, or MangaUpdates to keep your reading progress synced across devices.", "Hubungkan akun AniList, MyAnimeList, Kitsu, atau MangaUpdates agar progres baca otomatis tersinkronisasi lintas perangkat."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        statusMsg?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        if (trackers.isEmpty()) {
            Text("Memuat daftar tracker...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            trackers.forEach { tr ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (tr.isLogin) "Terhubung" else "Belum login",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (tr.isLogin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (tr.isLogin) {
                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                scope.launch {
                                    busy = true
                                    runCatching { SuwayomiEngine.logoutTracker(tr.id) }
                                        .onSuccess {
                                            statusMsg = "Berhasil logout dari ${tr.name}."
                                            reloadTrackers()
                                        }.onFailure { err ->
                                            statusMsg = "Gagal logout ${tr.name}: ${err.message}"
                                        }
                                    busy = false
                                }
                            },
                        ) {
                            Text("Logout")
                        }
                    } else {
                        Button(
                            enabled = !busy,
                            onClick = { loginDialogTracker = tr },
                        ) {
                            Text("Login")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            }
        }
    }

    loginDialogTracker?.let { tr ->
        val isOAuth = !tr.authUrl.isNullOrBlank()
        var callbackUrl by remember(tr.id) { mutableStateOf("") }
        var username by remember(tr.id) { mutableStateOf("") }
        var password by remember(tr.id) { mutableStateOf("") }
        var dialogErr by remember(tr.id) { mutableStateOf<String?>(null) }
        var loggingIn by remember(tr.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!loggingIn) loginDialogTracker = null },
            title = { Text("Login ${tr.name}") },
            text = {
                Column(modifier = Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isOAuth) {
                        Text(
                            text = "1. Klik tombol di bawah untuk login & klik Authorize di browser.\n2. Setelah diarahkan (walau halaman redirect tidak terbuka), salin seluruh URL dari address bar browser.\n3. Tempel URL tersebut di kolom bawah lalu klik Selesaikan Login.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                runCatching { Desktop.getDesktop().browse(URI(tr.authUrl!!)) }
                                    .onFailure { dialogErr = "Gagal membuka browser: ${it.message}" }
                            },
                        ) {
                            Text("Buka Halaman Login ${tr.name} di Browser")
                        }
                        OutlinedTextField(
                            value = callbackUrl,
                            onValueChange = { callbackUrl = it },
                            label = { Text("Callback URL hasil redirect") },
                            placeholder = { Text("https://... atau tachiyomi://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username / Email") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    dialogErr?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !loggingIn && (if (isOAuth) callbackUrl.isNotBlank() else username.isNotBlank() && password.isNotBlank()),
                    onClick = {
                        scope.launch {
                            loggingIn = true
                            dialogErr = null
                            runCatching {
                                if (isOAuth) {
                                    SuwayomiEngine.loginTrackerOAuth(tr.id, callbackUrl)
                                } else {
                                    SuwayomiEngine.loginTrackerCredentials(tr.id, username, password)
                                }
                            }.onSuccess {
                                loggingIn = false
                                loginDialogTracker = null
                                statusMsg = "Berhasil login ke ${tr.name}!"
                                reloadTrackers()
                            }.onFailure { err ->
                                loggingIn = false
                                dialogErr = "Login gagal: ${err.message}"
                            }
                        }
                    },
                ) {
                    Text(if (loggingIn) "Memproses..." else "Selesaikan Login")
                }
            },
            dismissButton = {
                TextButton(enabled = !loggingIn, onClick = { loginDialogTracker = null }) { Text("Batal") }
            },
        )
    }
}

@Composable
private fun NetworkAdvancedSettingsPane() {
    val flareEnabled by serverConfig.flareSolverrEnabled.collectAsState()
    val flareUrl by serverConfig.flareSolverrUrl.collectAsState()
    val kcefEnabled by serverConfig.kcefEnabled.collectAsState()
    val socksEnabled by serverConfig.socksProxyEnabled.collectAsState()
    val socksHost by serverConfig.socksProxyHost.collectAsState()
    val socksPort by serverConfig.socksProxyPort.collectAsState()
    val debugLogs by serverConfig.debugLogsEnabled.collectAsState()

    var flareUrlDraft by remember(flareUrl) { mutableStateOf(flareUrl) }
    var socksHostDraft by remember(socksHost) { mutableStateOf(socksHost) }
    var socksPortDraft by remember(socksPort) { mutableStateOf(socksPort) }
    var userAgentDraft by remember { mutableStateOf(DesktopPreferences.customUserAgent) }
    var networkMsg by remember { mutableStateOf<String?>(null) }

    SettingsGroupCard("User-Agent & Cookies") {
        Text(
            text = tr("Changing your User-Agent or clearing cookies often helps when a source rejects default requests.", "Mengubah User-Agent atau membersihkan cookies sering membantu jika ada source yang menolak koneksi default."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = userAgentDraft,
            onValueChange = { userAgentDraft = it },
            label = { Text(tr("Custom User-Agent (leave blank for default)", "Custom User-Agent (kosongkan untuk default)")) },
            placeholder = { Text(SuwayomiEngine.getEffectiveUserAgent()) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = userAgentDraft.isBlank(),
                onClick = { userAgentDraft = "" },
                label = { Text("Default") },
            )
            FilterChip(
                selected = userAgentDraft.contains("Windows NT 10.0") && userAgentDraft.contains("Chrome/"),
                onClick = {
                    userAgentDraft =
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
                },
                label = { Text("Chrome Windows") },
            )
            FilterChip(
                selected = userAgentDraft.contains("Android 14"),
                onClick = {
                    userAgentDraft =
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Mobile Safari/537.36"
                },
                label = { Text("Chrome Android") },
            )
            FilterChip(
                selected = userAgentDraft.contains("Firefox/"),
                onClick = {
                    userAgentDraft =
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:138.0) Gecko/20100101 Firefox/138.0"
                },
                label = { Text("Firefox Windows") },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    SuwayomiEngine.setCustomUserAgent(userAgentDraft)
                    networkMsg =
                        if (userAgentDraft.isBlank()) {
                            "User-Agent dikembalikan ke default."
                        } else {
                            "Custom User-Agent disimpan & langsung aktif."
                        }
                },
            ) {
                Text("Simpan User-Agent")
            }
            OutlinedButton(
                onClick = {
                    SuwayomiEngine.clearAllCookies()
                    networkMsg = "Semua cookies berhasil dibersihkan."
                },
            ) {
                Text("Clear Cookies")
            }
        }
        networkMsg?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }

    SettingsGroupCard("DNS over HTTPS (DoH)") {
        Text(
            text = "Mengenkripsi permintaan DNS seperti di Komikku HP (membantu mengatasi error SSL/PKIX atau handshake akibat DNS ISP).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DohProvider.entries.chunked(3).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { provider ->
                        FilterChip(
                            selected = DesktopPreferences.dohProvider == provider,
                            onClick = { SuwayomiEngine.setDohProvider(provider) },
                            label = { Text(provider.label) },
                        )
                    }
                }
            }
        }
    }

    SettingsGroupCard("Cloudflare & WebView (KCEF / FlareSolverr)") {
        SwitchSettingRow(
            title = "Aktifkan KCEF WebView",
            subtitle = "Browser tertanam untuk membantu extension yang membutuhkan JavaScript / Cloudflare.",
            checked = kcefEnabled,
            onCheckedChange = { serverConfig.kcefEnabled.value = it },
        )
        HorizontalDivider()
        SwitchSettingRow(
            title = "Aktifkan FlareSolverr",
            subtitle = "Gunakan FlareSolverr untuk bypass proteksi Cloudflare yang ketat.",
            checked = flareEnabled,
            onCheckedChange = { serverConfig.flareSolverrEnabled.value = it },
        )
        if (flareEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = flareUrlDraft,
                    onValueChange = { flareUrlDraft = it },
                    label = { Text("FlareSolverr URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { serverConfig.flareSolverrUrl.value = flareUrlDraft.trim() }) { Text("Simpan") }
            }
        }
    }

    SettingsGroupCard("SOCKS Proxy") {
        SwitchSettingRow(
            title = "Aktifkan SOCKS Proxy",
            subtitle = "Arahkan koneksi network ekstensi melalui SOCKS5 proxy.",
            checked = socksEnabled,
            onCheckedChange = { serverConfig.socksProxyEnabled.value = it },
        )
        if (socksEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = socksHostDraft,
                    onValueChange = { socksHostDraft = it },
                    label = { Text("Host") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = socksPortDraft,
                    onValueChange = { socksPortDraft = it },
                    label = { Text("Port") },
                    singleLine = true,
                    modifier = Modifier.width(120.dp),
                )
                Button(
                    onClick = {
                        serverConfig.socksProxyHost.value = socksHostDraft.trim()
                        serverConfig.socksProxyPort.value = socksPortDraft.trim()
                    },
                ) { Text("Simpan") }
            }
        }
    }

    SettingsGroupCard("Diagnostics") {
        SwitchSettingRow(
            title = "Debug Logging",
            subtitle = "Simpan log detail ke folder data untuk troubleshooting extension.",
            checked = debugLogs,
            onCheckedChange = { serverConfig.debugLogsEnabled.value = it },
        )
    }
}

@Composable
private fun AboutSettingsPane() {
    SettingsGroupCard("Suwayomi Desktop (Serverless Native Core)") {
        Text(tr("Architecture: 100% Native Desktop (Serverless — 0 HTTP servers, 0 localhost ports)", "Arsitektur: 100% Native Desktop (Serverless — 0 HTTP server, 0 port localhost)"), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = tr("Combines a Komikku-inspired Compose Desktop UI with Suwayomi-Server's Android .apk extension engine directly inside a single JVM process.", "Menggabungkan UI & seluruh pengaturan khas Komikku dengan engine pemuat ekstensi .apk Android milik Suwayomi secara langsung di dalam satu proses JVM."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    SettingsGroupCard(tr("Help, FAQ & Repository Guides", "Bantuan, FAQ & Referensi Repository")) {
        Text(
            text = tr("Open official guides for extension/Cloudflare troubleshooting or finding community repository URLs (index.min.json).", "Buka panduan resmi untuk troubleshooting ekstensi/Cloudflare atau mencari daftar URL repository (index.min.json)."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { runCatching { Desktop.getDesktop().browse(URI("https://mihon.app/docs/faq/")) } },
            ) {
                Text(tr("Open Mihon FAQ", "Buka Mihon FAQ"))
            }
            OutlinedButton(
                onClick = { runCatching { Desktop.getDesktop().browse(URI("https://wotaku.wiki/")) } },
            ) {
                Text(tr("Open Wotaku.wiki", "Buka Wotaku.wiki"))
            }
        }
    }
}
