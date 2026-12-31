package suwayomi.desktop.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.network.DohProvider
import java.io.File
import java.util.Properties

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("Pure Black (AMOLED)"),
    LIGHT("Light"),
}

enum class KomikkuThemePreset(val label: String) {
    DEFAULT_BLUE("Komikku Blue"),
    MIDNIGHT_DUSK("Midnight Dusk"),
    STRAWBERRY_DAIQUIRI("Strawberry Daiquiri"),
    TAKO("Tako"),
    TEAL_TURQUOISE("Teal & Turquoise"),
    LAVENDER("Lavender"),
    MONOCHROME("Monochrome"),
}

enum class LibraryDisplayMode(val label: String) {
    COMPACT_GRID("Compact Grid"),
    COMFORTABLE_GRID("Comfortable Grid"),
    LIST("List"),
}

enum class GridCardSize(val label: String, val minDp: Int) {
    SMALL("Small", 130),
    MEDIUM("Medium", 160),
    LARGE("Large", 200),
}

enum class ReaderMode(val label: String) {
    WEBTOON("Webtoon (Continuous Vertical)"),
    SINGLE_LTR("Single Page (LTR)"),
    SINGLE_RTL("Single Page (RTL)"),
    DOUBLE_LTR("Double Page (LTR)"),
    DOUBLE_RTL("Double Page (RTL)"),
}

enum class LibrarySortMode(val label: String) {
    TITLE("Judul"),
    UNREAD("Jumlah Unread"),
    CHAPTER_COUNT("Total Chapter"),
    DATE_ADDED("Tanggal Ditambahkan"),
}

enum class ReaderBackground(val label: String) {
    BLACK("Black"),
    DARK_GRAY("Dark Gray"),
    WHITE("White"),
}

enum class ReaderPreloadMode(val label: String, val count: Int) {
    PAGES_3("3 Halaman", 3),
    PAGES_5("5 Halaman", 5),
    PAGES_10("10 Halaman", 10),
    PAGES_20("20 Halaman", 20),
    ALL_CHAPTER("Semua Halaman", Int.MAX_VALUE),
}

object DesktopPreferences {
    private var prefsFile: File? = null

    var themeMode by mutableStateOf(ThemeMode.DARK)
        private set
    var themePreset by mutableStateOf(KomikkuThemePreset.MIDNIGHT_DUSK)
        private set
    var libraryDisplayMode by mutableStateOf(LibraryDisplayMode.COMPACT_GRID)
        private set
    var libraryGridSize by mutableStateOf(GridCardSize.MEDIUM)
        private set
    var showUnreadBadge by mutableStateOf(true)
        private set
    var showDownloadBadge by mutableStateOf(true)
        private set
    var showNsfw by mutableStateOf(true)
        private set
    var readerMode by mutableStateOf(ReaderMode.WEBTOON)
        private set
    var readerBackground by mutableStateOf(ReaderBackground.BLACK)
        private set
    var readerWidthPercent by mutableStateOf(75)
        private set
    var readerShowPageNumber by mutableStateOf(true)
        private set
    var readerSeamlessWebtoon by mutableStateOf(true)
        private set
    var dohProvider by mutableStateOf(DohProvider.CLOUDFLARE)
        private set
    var librarySortMode by mutableStateOf(LibrarySortMode.TITLE)
        private set
    var librarySortAscending by mutableStateOf(true)
        private set
    var readerBrightness by mutableStateOf(1.0f)
        private set
    var readerWarmTint by mutableStateOf(false)
        private set
    var readerCropBorders by mutableStateOf(false)
        private set
    var readerDoublePageShift by mutableStateOf(false)
        private set
    var incognitoMode by mutableStateOf(false)
        private set
    var readerPreloadMode by mutableStateOf(ReaderPreloadMode.PAGES_3)
        private set
    var migrationSourceOrder by mutableStateOf<List<String>>(emptyList())
        private set
    var customUserAgent by mutableStateOf("")
        private set
    var smartUpdateSkipCompleted by mutableStateOf(false)
        private set
    var smartUpdateSkipUnread by mutableStateOf(false)
        private set
    var smartUpdateSkipNotStarted by mutableStateOf(false)
        private set
    var appLanguage by mutableStateOf(AppLanguage.EN)
        private set
    var enabledSourceLangs by mutableStateOf<Set<String>>(emptySet())
        private set

    fun load(dataRoot: String) {
        val file = File(dataRoot, "komikku-desktop.properties")
        prefsFile = file
        if (!file.exists()) return
        val props = Properties()
        runCatching {
            file.inputStream().use { props.load(it) }
            props.getProperty("themeMode")?.let { v -> runCatching { themeMode = ThemeMode.valueOf(v) } }
            props.getProperty("themePreset")?.let { v -> runCatching { themePreset = KomikkuThemePreset.valueOf(v) } }
            props.getProperty("libraryDisplayMode")?.let { v -> runCatching { libraryDisplayMode = LibraryDisplayMode.valueOf(v) } }
            props.getProperty("libraryGridSize")?.let { v -> runCatching { libraryGridSize = GridCardSize.valueOf(v) } }
            props.getProperty("showUnreadBadge")?.let { showUnreadBadge = it.toBoolean() }
            props.getProperty("showDownloadBadge")?.let { showDownloadBadge = it.toBoolean() }
            props.getProperty("showNsfw")?.let { showNsfw = it.toBoolean() }
            props.getProperty("readerMode")?.let { v -> runCatching { readerMode = ReaderMode.valueOf(v) } }
            props.getProperty("readerBackground")?.let { v -> runCatching { readerBackground = ReaderBackground.valueOf(v) } }
            props.getProperty("readerWidthPercent")?.toIntOrNull()?.let { readerWidthPercent = it.coerceIn(40, 100) }
            props.getProperty("readerShowPageNumber")?.let { readerShowPageNumber = it.toBoolean() }
            props.getProperty("readerSeamlessWebtoon")?.let { readerSeamlessWebtoon = it.toBoolean() }
            props.getProperty("dohProvider")?.let { v -> runCatching { dohProvider = DohProvider.valueOf(v) } }
            props.getProperty("librarySortMode")?.let { v -> runCatching { librarySortMode = LibrarySortMode.valueOf(v) } }
            props.getProperty("librarySortAscending")?.let { librarySortAscending = it.toBoolean() }
            props.getProperty("readerBrightness")?.toFloatOrNull()?.let { readerBrightness = it.coerceIn(0.3f, 1.0f) }
            props.getProperty("readerWarmTint")?.let { readerWarmTint = it.toBoolean() }
            props.getProperty("readerCropBorders")?.let { readerCropBorders = it.toBoolean() }
            props.getProperty("readerDoublePageShift")?.let { readerDoublePageShift = it.toBoolean() }
            props.getProperty("incognitoMode")?.let { incognitoMode = it.toBoolean() }
            props.getProperty("readerPreloadMode")?.let { v -> runCatching { readerPreloadMode = ReaderPreloadMode.valueOf(v) } }
            props.getProperty("migrationSourceOrder")?.let { v ->
                migrationSourceOrder = v.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            }
            props.getProperty("customUserAgent")?.let { customUserAgent = it }
            props.getProperty("smartUpdateSkipCompleted")?.let { smartUpdateSkipCompleted = it.toBoolean() }
            props.getProperty("smartUpdateSkipUnread")?.let { smartUpdateSkipUnread = it.toBoolean() }
            props.getProperty("smartUpdateSkipNotStarted")?.let { smartUpdateSkipNotStarted = it.toBoolean() }
            props.getProperty("appLanguage")?.let { v -> runCatching { appLanguage = AppLanguage.valueOf(v) } }
            props.getProperty("enabledSourceLangs")?.let { v ->
                enabledSourceLangs = v.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            }
        }
    }

    private fun save() {
        val file = prefsFile ?: return
        val props =
            Properties().apply {
                setProperty("themeMode", themeMode.name)
                setProperty("themePreset", themePreset.name)
                setProperty("libraryDisplayMode", libraryDisplayMode.name)
                setProperty("libraryGridSize", libraryGridSize.name)
                setProperty("showUnreadBadge", showUnreadBadge.toString())
                setProperty("showDownloadBadge", showDownloadBadge.toString())
                setProperty("showNsfw", showNsfw.toString())
                setProperty("readerMode", readerMode.name)
                setProperty("readerBackground", readerBackground.name)
                setProperty("readerWidthPercent", readerWidthPercent.toString())
                setProperty("readerShowPageNumber", readerShowPageNumber.toString())
                setProperty("readerSeamlessWebtoon", readerSeamlessWebtoon.toString())
                setProperty("dohProvider", dohProvider.name)
                setProperty("librarySortMode", librarySortMode.name)
                setProperty("librarySortAscending", librarySortAscending.toString())
                setProperty("readerBrightness", readerBrightness.toString())
                setProperty("readerWarmTint", readerWarmTint.toString())
                setProperty("readerCropBorders", readerCropBorders.toString())
                setProperty("readerDoublePageShift", readerDoublePageShift.toString())
                setProperty("incognitoMode", incognitoMode.toString())
                setProperty("readerPreloadMode", readerPreloadMode.name)
                if (migrationSourceOrder.isNotEmpty()) {
                    setProperty("migrationSourceOrder", migrationSourceOrder.joinToString(","))
                }
                setProperty("customUserAgent", customUserAgent)
                setProperty("smartUpdateSkipCompleted", smartUpdateSkipCompleted.toString())
                setProperty("smartUpdateSkipUnread", smartUpdateSkipUnread.toString())
                setProperty("smartUpdateSkipNotStarted", smartUpdateSkipNotStarted.toString())
                setProperty("appLanguage", appLanguage.name)
                setProperty("enabledSourceLangs", enabledSourceLangs.joinToString(","))
            }
        runCatching {
            file.parentFile?.mkdirs()
            file.outputStream().use { props.store(it, "Komikku Desktop Preferences") }
        }
    }

    fun updateThemeMode(value: ThemeMode) {
        themeMode = value
        save()
    }

    fun updateThemePreset(value: KomikkuThemePreset) {
        themePreset = value
        save()
    }

    fun updateLibraryDisplayMode(value: LibraryDisplayMode) {
        libraryDisplayMode = value
        save()
    }

    fun updateLibraryGridSize(value: GridCardSize) {
        libraryGridSize = value
        save()
    }

    fun updateShowUnreadBadge(value: Boolean) {
        showUnreadBadge = value
        save()
    }

    fun updateShowDownloadBadge(value: Boolean) {
        showDownloadBadge = value
        save()
    }

    fun updateShowNsfw(value: Boolean) {
        showNsfw = value
        save()
    }

    fun updateReaderMode(value: ReaderMode) {
        readerMode = value
        save()
    }

    fun updateReaderBackground(value: ReaderBackground) {
        readerBackground = value
        save()
    }

    fun updateReaderWidthPercent(value: Int) {
        readerWidthPercent = value.coerceIn(40, 100)
        save()
    }

    fun updateReaderShowPageNumber(value: Boolean) {
        readerShowPageNumber = value
        save()
    }

    fun updateReaderSeamlessWebtoon(value: Boolean) {
        readerSeamlessWebtoon = value
        save()
    }

    fun updateDohProvider(value: DohProvider) {
        dohProvider = value
        save()
    }

    fun updateLibrarySort(
        mode: LibrarySortMode,
        ascending: Boolean,
    ) {
        librarySortMode = mode
        librarySortAscending = ascending
        save()
    }

    fun updateReaderBrightness(value: Float) {
        readerBrightness = value.coerceIn(0.3f, 1.0f)
        save()
    }

    fun updateReaderWarmTint(value: Boolean) {
        readerWarmTint = value
        save()
    }

    fun updateReaderCropBorders(value: Boolean) {
        readerCropBorders = value
        save()
    }

    fun updateReaderDoublePageShift(value: Boolean) {
        readerDoublePageShift = value
        save()
    }

    fun updateIncognitoMode(value: Boolean) {
        incognitoMode = value
        save()
    }

    fun updateReaderPreloadMode(value: ReaderPreloadMode) {
        readerPreloadMode = value
        save()
    }

    fun updateMigrationSourceOrder(order: List<String>) {
        migrationSourceOrder = order
        save()
    }

    fun updateCustomUserAgent(ua: String) {
        customUserAgent = ua.trim()
        save()
    }

    fun updateSmartUpdateSkipCompleted(value: Boolean) {
        smartUpdateSkipCompleted = value
        save()
    }

    fun updateSmartUpdateSkipUnread(value: Boolean) {
        smartUpdateSkipUnread = value
        save()
    }

    fun updateSmartUpdateSkipNotStarted(value: Boolean) {
        smartUpdateSkipNotStarted = value
        save()
    }

    fun updateAppLanguage(lang: AppLanguage) {
        appLanguage = lang
        save()
    }

    fun updateEnabledSourceLangs(langs: Set<String>) {
        enabledSourceLangs = langs
        save()
    }
}
