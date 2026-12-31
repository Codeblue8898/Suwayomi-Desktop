package suwayomi.desktop.core

import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.network.DohProvider
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.model.FilterList
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.innerJoin
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import suwayomi.tachidesk.manga.impl.Category
import suwayomi.tachidesk.manga.impl.CategoryManga
import suwayomi.tachidesk.manga.impl.Chapter
import suwayomi.tachidesk.manga.impl.Library
import suwayomi.tachidesk.manga.impl.Manga
import suwayomi.tachidesk.manga.impl.MangaList
import suwayomi.tachidesk.manga.impl.MangaList.processEntries
import suwayomi.tachidesk.manga.impl.Page
import suwayomi.tachidesk.manga.impl.Search
import suwayomi.tachidesk.manga.impl.Source
import suwayomi.tachidesk.manga.impl.util.source.GetSource.getSourceOrStub
import suwayomi.tachidesk.manga.impl.backup.BackupFlags
import suwayomi.tachidesk.manga.impl.backup.proto.ProtoBackupExport
import suwayomi.tachidesk.manga.impl.backup.proto.ProtoBackupImport
import suwayomi.tachidesk.manga.impl.chapter.getChapterDownloadReadyById
import suwayomi.tachidesk.manga.impl.download.DownloadManager
import suwayomi.tachidesk.manga.impl.download.model.OldDownloadStatus
import suwayomi.tachidesk.manga.impl.extension.Extension
import suwayomi.tachidesk.manga.impl.extension.ExtensionStoreService
import suwayomi.tachidesk.manga.impl.extension.ExtensionsList
import suwayomi.tachidesk.manga.impl.track.Track
import suwayomi.tachidesk.manga.impl.update.IUpdater
import suwayomi.tachidesk.manga.impl.update.JobStatus
import suwayomi.tachidesk.manga.impl.update.UpdateUpdates
import suwayomi.tachidesk.manga.model.dataclass.CategoryDataClass
import suwayomi.tachidesk.manga.model.dataclass.ChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.ExtensionDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaChapterDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaDataClass
import suwayomi.tachidesk.manga.model.dataclass.MangaTrackerDataClass
import suwayomi.tachidesk.manga.model.dataclass.PagedMangaListDataClass
import suwayomi.tachidesk.manga.model.dataclass.SourceDataClass
import suwayomi.tachidesk.manga.model.dataclass.TrackSearchDataClass
import suwayomi.tachidesk.manga.model.dataclass.TrackerDataClass
import suwayomi.tachidesk.manga.model.table.ChapterTable
import suwayomi.tachidesk.manga.model.table.ChapterUserTable
import suwayomi.tachidesk.manga.model.table.ExtensionTable
import suwayomi.tachidesk.manga.model.table.MangaTable
import suwayomi.tachidesk.manga.model.table.MangaUserTable
import suwayomi.tachidesk.manga.model.table.SourceTable
import suwayomi.tachidesk.manga.model.table.getWithUserData
import suwayomi.tachidesk.manga.model.table.toDataClass
import suwayomi.tachidesk.server.ApplicationDirs
import suwayomi.tachidesk.server.applicationSetup
import suwayomi.tachidesk.server.serverConfig
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

sealed class SourcePreferenceItem {
    abstract val position: Int
    abstract val title: String
    abstract val summary: String?
    abstract val isEnabled: Boolean

    data class SwitchPref(
        override val position: Int,
        override val title: String,
        override val summary: String?,
        override val isEnabled: Boolean,
        val checked: Boolean,
    ) : SourcePreferenceItem()

    data class CheckBoxPref(
        override val position: Int,
        override val title: String,
        override val summary: String?,
        override val isEnabled: Boolean,
        val checked: Boolean,
    ) : SourcePreferenceItem()

    data class EditTextPref(
        override val position: Int,
        override val title: String,
        override val summary: String?,
        override val isEnabled: Boolean,
        val value: String,
        val dialogTitle: String?,
    ) : SourcePreferenceItem()

    data class ListPref(
        override val position: Int,
        override val title: String,
        override val summary: String?,
        override val isEnabled: Boolean,
        val value: String,
        val entries: List<String>,
        val entryValues: List<String>,
    ) : SourcePreferenceItem()

    data class MultiSelectPref(
        override val position: Int,
        override val title: String,
        override val summary: String?,
        override val isEnabled: Boolean,
        val values: Set<String>,
        val entries: List<String>,
        val entryValues: List<String>,
    ) : SourcePreferenceItem()
}

data class HistoryEntry(
    val manga: MangaDataClass,
    val chapter: ChapterDataClass,
    val lastReadAt: Long,
)

enum class MigrationCriteria(val label: String, val description: String) {
    MOST_CHAPTERS("Chapter Terbanyak", "Pilih source dengan total chapter paling banyak"),
    LATEST_UPDATE("Update Chapter Terbaru", "Pilih source dengan tanggal rilis chapter terakhir paling baru"),
    HIGHEST_CHAPTER_NUMBER("Nomor Chapter Tertinggi", "Pilih source dengan angka chapter terbesar"),
    FIRST_MATCH("Urutan Source Pertama", "Pilih source pertama yang menemukan judul yang cocok"),
}

data class MigrationCandidate(
    val source: SourceDataClass,
    val manga: MangaDataClass,
    val chapterCount: Int,
    val highestChapterNumber: Float,
    val latestUploadDate: Long,
    val titleScore: Double,
)

data class LibraryUpdateJobEntry(
    val manga: MangaDataClass,
    val sourceName: String,
    val status: JobStatus,
    val errorMessage: String?,
)

data class LibraryUpdateReport(
    val isRunning: Boolean,
    val total: Int,
    val completed: List<LibraryUpdateJobEntry>,
    val failed: List<LibraryUpdateJobEntry>,
    val skippedCount: Int,
)

/**
 * Direct in-process facade over Suwayomi's Kotlin core.
 * Calls [applicationSetup] WITHOUT starting Javalin HTTP server or GraphQL.
 */
object SuwayomiEngine {
    private val logger = KotlinLogging.logger {}
    const val DEFAULT_USER_ID = 1

    @Volatile
    var isInitialized: Boolean = false
        private set

    suspend fun initialize() =
        withContext(Dispatchers.IO) {
            if (isInitialized) return@withContext
            System.setProperty("suwayomi.tachidesk.config.server.systemTrayEnabled", "false")
            System.setProperty("suwayomi.tachidesk.config.server.initialOpenInBrowserEnabled", "false")
            logger.info { "Initializing Suwayomi Core in Serverless Native Desktop Mode..." }
            applicationSetup()
            DesktopPreferences.load(getDataRoot())
            val networkHelper = Injekt.get<NetworkHelper>()
            networkHelper.dohProvider = DesktopPreferences.dohProvider
            if (DesktopPreferences.customUserAgent.isNotBlank()) {
                networkHelper.setUserAgent(DesktopPreferences.customUserAgent)
            }
            isInitialized = true
            logger.info { "Suwayomi Core initialized (0 HTTP servers started)." }
            // Pre-warm CEF on a background thread so extensions opening WebView
            // from Dispatchers.Main (Swing EDT) never deadlock waiting for CEF startup.
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                if (serverConfig.kcefEnabled.value) {
                    repeat(30) {
                        val starter = xyz.nulldev.androidcompat.webkit.CefHelper.requestStart
                        if (starter != null) {
                            starter.invoke()
                            return@launch
                        }
                        delay(200)
                    }
                }
            }
        }

    fun getDataRoot(): String = Injekt.get<ApplicationDirs>().dataRoot

    fun getLocalMangaRoot(): String = Injekt.get<ApplicationDirs>().localMangaRoot

    fun getDownloadsRoot(): String = Injekt.get<ApplicationDirs>().downloadsRoot

    fun getBackupRoot(): String = Injekt.get<ApplicationDirs>().automatedBackupRoot

    fun setDohProvider(provider: DohProvider) {
        DesktopPreferences.updateDohProvider(provider)
        Injekt.get<NetworkHelper>().dohProvider = provider
    }

    fun setCustomUserAgent(ua: String) {
        DesktopPreferences.updateCustomUserAgent(ua)
        Injekt.get<NetworkHelper>().setUserAgent(ua)
    }

    fun getEffectiveUserAgent(): String = Injekt.get<NetworkHelper>().defaultUserAgentProvider()

    fun clearAllCookies() {
        Injekt.get<NetworkHelper>().clearAllCookies()
    }

    suspend fun getLibraryManga(): List<MangaDataClass> =
        withContext(Dispatchers.IO) {
            transaction {
                MangaTable
                    .getWithUserData(DEFAULT_USER_ID)
                    .selectAll()
                    .where { MangaUserTable.inLibrary eq true }
                    .map { row ->
                        val base = MangaTable.toDataClass(row)
                        val mangaId = base.id
                        val total =
                            ChapterTable
                                .selectAll()
                                .where { ChapterTable.manga eq mangaId }
                                .count()
                        val readCount =
                            (ChapterTable innerJoin ChapterUserTable)
                                .selectAll()
                                .where {
                                    (ChapterTable.manga eq mangaId) and
                                        (ChapterUserTable.user eq DEFAULT_USER_ID) and
                                        (ChapterUserTable.isRead eq true)
                                }.count()
                        val downloadedCount =
                            ChapterTable
                                .selectAll()
                                .where { (ChapterTable.manga eq mangaId) and (ChapterTable.isDownloaded eq true) }
                                .count()
                        base.copy(
                            chapterCount = total,
                            unreadCount = (total - readCount).coerceAtLeast(0),
                            downloadCount = downloadedCount,
                        )
                    }.sortedBy { it.title.lowercase() }
            }
        }

    suspend fun isInLibrary(mangaId: Int): Boolean =
        withContext(Dispatchers.IO) {
            transaction {
                MangaUserTable
                    .selectAll()
                    .where {
                        (MangaUserTable.user eq DEFAULT_USER_ID) and
                            (MangaUserTable.manga eq mangaId) and
                            (MangaUserTable.inLibrary eq true)
                    }.any()
            }
        }

    suspend fun setInLibrary(
        mangaId: Int,
        inLibrary: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (inLibrary) {
            Library.addMangaToLibrary(DEFAULT_USER_ID, mangaId)
        } else {
            Library.removeMangaFromLibrary(DEFAULT_USER_ID, mangaId)
        }
    }

    suspend fun getSources(): List<SourceDataClass> =
        withContext(Dispatchers.IO) {
            Source.getSourceList().sortedWith(
                compareBy<SourceDataClass> { it.lang != "id" && it.lang != "en" }.thenBy { it.name.lowercase() },
            )
        }

    suspend fun getSourcesForExtension(pkgName: String): List<SourceDataClass> =
        withContext(Dispatchers.IO) {
            val sourceIds =
                transaction {
                    val extId =
                        ExtensionTable
                            .selectAll()
                            .where { ExtensionTable.pkgName eq pkgName }
                            .firstOrNull()
                            ?.get(ExtensionTable.id)
                            ?: return@transaction emptyList()
                    SourceTable
                        .selectAll()
                        .where { SourceTable.extension eq extId }
                        .map { it[SourceTable.id].value }
                }
            sourceIds.mapNotNull { Source.getSource(it) }
        }

    suspend fun getSourcePreferences(sourceId: Long): List<SourcePreferenceItem> =
        withContext(Dispatchers.IO) {
            val rawList: List<Preference> = Source.getSourcePreferencesRaw(sourceId)
            rawList.mapIndexedNotNull { idx, pref ->
                if (!pref.visible) return@mapIndexedNotNull null
                val title = pref.title?.toString()?.takeIf { it.isNotBlank() } ?: pref.key ?: "Option #${idx + 1}"
                val rawSummary = runCatching { pref.summary?.toString() }.getOrNull()
                when (pref) {
                    is SwitchPreferenceCompat -> {
                        val checked = (runCatching { pref.currentValue }.getOrNull() as? Boolean) ?: false
                        SourcePreferenceItem.SwitchPref(
                            position = idx,
                            title = title,
                            summary = rawSummary,
                            isEnabled = pref.isEnabled,
                            checked = checked,
                        )
                    }

                    is CheckBoxPreference -> {
                        val checked = (runCatching { pref.currentValue }.getOrNull() as? Boolean) ?: false
                        SourcePreferenceItem.CheckBoxPref(
                            position = idx,
                            title = title,
                            summary = rawSummary,
                            isEnabled = pref.isEnabled,
                            checked = checked,
                        )
                    }

                    is EditTextPreference -> {
                        val current = (runCatching { pref.currentValue }.getOrNull() as? String).orEmpty()
                        SourcePreferenceItem.EditTextPref(
                            position = idx,
                            title = title,
                            summary = rawSummary?.replace("%s", current),
                            isEnabled = pref.isEnabled,
                            value = current,
                            dialogTitle = pref.dialogTitle?.toString(),
                        )
                    }

                    is ListPreference -> {
                        val entries = pref.entries?.map { it.toString() }.orEmpty()
                        val entryValues = pref.entryValues?.map { it.toString() }.orEmpty()
                        val current = (runCatching { pref.currentValue }.getOrNull() as? String).orEmpty()
                        val selectedLabel = entryValues.indexOf(current).takeIf { it in entries.indices }?.let { entries[it] } ?: current
                        SourcePreferenceItem.ListPref(
                            position = idx,
                            title = title,
                            summary = rawSummary?.replace("%s", selectedLabel) ?: selectedLabel,
                            isEnabled = pref.isEnabled,
                            value = current,
                            entries = entries,
                            entryValues = entryValues,
                        )
                    }

                    is MultiSelectListPreference -> {
                        val entries = pref.entries?.map { it.toString() }.orEmpty()
                        val entryValues = pref.entryValues?.map { it.toString() }.orEmpty()
                        @Suppress("UNCHECKED_CAST")
                        val current = (runCatching { pref.currentValue }.getOrNull() as? Set<String>).orEmpty()
                        SourcePreferenceItem.MultiSelectPref(
                            position = idx,
                            title = title,
                            summary = rawSummary ?: "${current.size} dipilih",
                            isEnabled = pref.isEnabled,
                            values = current,
                            entries = entries,
                            entryValues = entryValues,
                        )
                    }

                    else -> null
                }
            }
        }

    suspend fun updateSourcePreference(
        sourceId: Long,
        position: Int,
        newValue: Any,
    ) = withContext(Dispatchers.IO) {
        Source.setSourcePreference(
            sourceId = sourceId,
            position = position,
            value = newValue.toString(),
            getValue = { newValue },
        )
    }

    suspend fun getMangaList(
        sourceId: Long,
        pageNum: Int = 1,
        popular: Boolean = true,
    ): PagedMangaListDataClass =
        withContext(Dispatchers.IO) {
            MangaList.getMangaList(sourceId = sourceId, pageNum = pageNum, popular = popular)
        }

    suspend fun searchManga(
        sourceId: Long,
        query: String,
        pageNum: Int = 1,
    ): PagedMangaListDataClass =
        withContext(Dispatchers.IO) {
            Search.sourceSearch(sourceId = sourceId, searchTerm = query, pageNum = pageNum)
        }

    suspend fun getSourceFilterList(sourceId: Long): FilterList =
        withContext(Dispatchers.IO) {
            getSourceOrStub(sourceId).getFilterList()
        }

    suspend fun searchMangaWithFilters(
        sourceId: Long,
        query: String,
        pageNum: Int,
        filterList: FilterList,
    ): PagedMangaListDataClass =
        withContext(Dispatchers.IO) {
            val source = getSourceOrStub(sourceId)
            source.getSearchManga(pageNum, query, filterList).processEntries(sourceId)
        }

    suspend fun getMangaDetails(
        mangaId: Int,
        onlineFetch: Boolean = false,
    ): MangaDataClass =
        withContext(Dispatchers.IO) {
            Manga.getManga(mangaId = mangaId, onlineFetch = onlineFetch)
        }

    suspend fun getChapters(
        mangaId: Int,
        onlineFetch: Boolean = false,
    ): List<ChapterDataClass> =
        withContext(Dispatchers.IO) {
            val baseChapters = Chapter.getChapterList(mangaId = mangaId, onlineFetch = onlineFetch)
            val userStates =
                transaction {
                    (ChapterTable innerJoin ChapterUserTable)
                        .selectAll()
                        .where {
                            (ChapterTable.manga eq mangaId) and
                                (ChapterUserTable.user eq DEFAULT_USER_ID)
                        }.associate {
                            it[ChapterTable.id].value to
                                Triple(
                                    it[ChapterUserTable.isRead],
                                    it[ChapterUserTable.isBookmarked],
                                    it[ChapterUserTable.lastPageRead],
                                )
                        }
                }
            baseChapters.map { ch ->
                val state = userStates[ch.id]
                if (state != null) {
                    ch.copy(read = state.first, bookmarked = state.second, lastPageRead = state.third)
                } else {
                    ch
                }
            }
        }

    suspend fun getRecentUpdates(pageNum: Int = 1): List<MangaChapterDataClass> =
        withContext(Dispatchers.IO) {
            Chapter.getRecentChapters(DEFAULT_USER_ID, pageNum).page
        }

    suspend fun getAllRecentUpdates(): List<MangaChapterDataClass> =
        withContext(Dispatchers.IO) {
            transaction {
                (ChapterTable innerJoin MangaTable.getWithUserData(DEFAULT_USER_ID))
                    .selectAll()
                    .where {
                        (MangaUserTable.inLibrary eq true) and
                            (ChapterTable.fetchedAt greater MangaUserTable.inLibraryAt)
                    }.orderBy(ChapterTable.fetchedAt to SortOrder.DESC)
                    .map {
                        MangaChapterDataClass(
                            MangaTable.toDataClass(it),
                            ChapterTable.toDataClass(it),
                        )
                    }
            }
        }

    suspend fun getReadingHistory(limit: Int = 100): List<HistoryEntry> =
        withContext(Dispatchers.IO) {
            transaction {
                (ChapterUserTable innerJoin ChapterTable innerJoin MangaTable)
                    .selectAll()
                    .where {
                        (ChapterUserTable.user eq DEFAULT_USER_ID) and
                            (ChapterUserTable.lastReadAt greater 0L)
                    }.orderBy(ChapterUserTable.lastReadAt to SortOrder.DESC)
                    .limit(limit)
                    .map { row ->
                        HistoryEntry(
                            manga = MangaTable.toDataClass(row),
                            chapter = ChapterTable.toDataClass(row),
                            lastReadAt = row[ChapterUserTable.lastReadAt],
                        )
                    }
            }
        }

    suspend fun clearHistoryEntry(chapterId: Int) =
        withContext(Dispatchers.IO) {
            transaction {
                ChapterUserTable.update({
                    (ChapterUserTable.user eq DEFAULT_USER_ID) and (ChapterUserTable.chapter eq chapterId)
                }) {
                    it[lastReadAt] = 0L
                }
            }
        }

    suspend fun markChapterRead(
        mangaId: Int,
        chapterIndex: Int,
        isRead: Boolean,
    ) = withContext(Dispatchers.IO) {
        Chapter.modifyChapter(
            userId = DEFAULT_USER_ID,
            mangaId = mangaId,
            chapterIndex = chapterIndex,
            isRead = isRead,
            isBookmarked = null,
            markPrevRead = null,
            lastPageRead = null,
        )
    }

    suspend fun markChapterBookmarked(
        mangaId: Int,
        chapterIndex: Int,
        isBookmarked: Boolean,
    ) = withContext(Dispatchers.IO) {
        Chapter.modifyChapter(
            userId = DEFAULT_USER_ID,
            mangaId = mangaId,
            chapterIndex = chapterIndex,
            isRead = null,
            isBookmarked = isBookmarked,
            markPrevRead = null,
            lastPageRead = null,
        )
    }

    suspend fun markPreviousChaptersRead(
        mangaId: Int,
        chapterIndex: Int,
    ) = withContext(Dispatchers.IO) {
        Chapter.modifyChapter(
            userId = DEFAULT_USER_ID,
            mangaId = mangaId,
            chapterIndex = chapterIndex,
            isRead = null,
            isBookmarked = null,
            markPrevRead = true,
            lastPageRead = null,
        )
    }

    suspend fun enqueueChapterDownloads(chapterIds: List<Int>) =
        withContext(Dispatchers.IO) {
            if (chapterIds.isNotEmpty()) {
                DownloadManager.enqueue(DEFAULT_USER_ID, chapterIds)
            }
        }

    suspend fun enqueueChapterDownload(chapterId: Int) =
        withContext(Dispatchers.IO) {
            DownloadManager.enqueue(DEFAULT_USER_ID, listOf(chapterId))
        }

    suspend fun deleteChapterDownload(
        mangaId: Int,
        chapterIndex: Int,
    ) = withContext(Dispatchers.IO) {
        Chapter.deleteChapter(DEFAULT_USER_ID, mangaId, chapterIndex)
    }

    suspend fun prepareChapterPages(chapterId: Int): ChapterDataClass =
        withContext(Dispatchers.IO) {
            getChapterDownloadReadyById(userId = DEFAULT_USER_ID, chapterId = chapterId)
        }

    suspend fun loadThumbnailBytes(mangaId: Int): ByteArray =
        withContext(Dispatchers.IO) {
            val (stream, _) = Manga.getMangaThumbnail(mangaId)
            stream.use { it.readBytes() }
        }

    suspend fun loadPageBytes(
        mangaId: Int,
        chapterId: Int,
        pageIndex: Int,
    ): ByteArray =
        withContext(Dispatchers.IO) {
            val (stream, _) =
                Page.getPageImage(
                    mangaId = mangaId,
                    chapterId = chapterId,
                    index = pageIndex,
                )
            stream.use { it.readBytes() }
        }

    suspend fun saveChapterProgress(
        mangaId: Int,
        chapterIndex: Int,
        pageNo: Int,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            Chapter.updateChapterProgress(
                userId = DEFAULT_USER_ID,
                mangaId = mangaId,
                chapterIndex = chapterIndex,
                pageNo = pageNo,
            )
        }
    }

    fun getExtensionRepos(): List<String> = serverConfig.extensionStores.value

    suspend fun addExtensionRepo(repoUrl: String) =
        withContext(Dispatchers.IO) {
            val cleaned = repoUrl.trim()
            if (cleaned.isEmpty()) return@withContext
            val current = serverConfig.extensionStores.value
            if (cleaned !in current) {
                serverConfig.extensionStores.value = current + cleaned
                ExtensionStoreService.syncPrefsToDb()
            }
        }

    suspend fun removeExtensionRepo(repoUrl: String) =
        withContext(Dispatchers.IO) {
            serverConfig.extensionStores.value = serverConfig.extensionStores.value.filterNot { it == repoUrl }
            ExtensionStoreService.syncPrefsToDb()
        }

    private val extensionMutex = Mutex()

    suspend fun getExtensions(forceRefresh: Boolean = false): List<ExtensionDataClass> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                val cached = ExtensionsList.extensionTableAsDataClass()
                if (cached.isNotEmpty()) return@withContext cached
            }
            extensionMutex.withLock {
                ExtensionsList.fetchExtensions()
                ExtensionsList.extensionTableAsDataClass()
            }
        }

    suspend fun installExtension(pkgName: String) =
        withContext(Dispatchers.IO) {
            extensionMutex.withLock {
                Extension.installExtension(pkgName)
            }
        }

    suspend fun uninstallExtension(pkgName: String) =
        withContext(Dispatchers.IO) {
            extensionMutex.withLock {
                Extension.uninstallExtension(pkgName)
            }
        }

    suspend fun updateExtension(pkgName: String) =
        withContext(Dispatchers.IO) {
            extensionMutex.withLock {
                Extension.updateExtension(pkgName)
            }
        }

    suspend fun loadExtensionIconBytes(pkgName: String): ByteArray =
        withContext(Dispatchers.IO) {
            val (stream, _) = Extension.getExtensionIcon(pkgName)
            stream.use { it.readBytes() }
        }

    suspend fun getSourcePkgNameMap(): Map<String, String> =
        withContext(Dispatchers.IO) {
            transaction {
                (SourceTable innerJoin ExtensionTable)
                    .selectAll()
                    .associate { it[SourceTable.id].value.toString() to it[ExtensionTable.pkgName] }
            }
        }

    // --- Full Library Update ---
    suspend fun startFullLibraryUpdate(categoryId: Int? = null): Int =
        withContext(Dispatchers.IO) {
            val updater = Injekt.get<IUpdater>()
            val allLibrary = getLibraryManga()
            val baseTargets =
                if (categoryId == null) {
                    allLibrary
                } else {
                    val catIds = getCategoryManga(categoryId).map { it.id }.toSet()
                    allLibrary.filter { it.id in catIds }
                }
            val skipCompleted = DesktopPreferences.smartUpdateSkipCompleted
            val skipUnread = DesktopPreferences.smartUpdateSkipUnread
            val skipNotStarted = DesktopPreferences.smartUpdateSkipNotStarted
            val targets =
                baseTargets.filter { m ->
                    val total = m.chapterCount ?: 0L
                    val unread = m.unreadCount ?: 0L
                    val isCompleted = m.status.equals("COMPLETED", ignoreCase = true)
                    val hasUnread = unread > 0L
                    val isNotStarted = total > 0L && unread >= total
                    !(skipCompleted && isCompleted) &&
                        !(skipUnread && hasUnread) &&
                        !(skipNotStarted && isNotStarted)
                }
            if (targets.isEmpty()) return@withContext 0
            updater.reset()
            updater.addMangasToQueue(targets, DEFAULT_USER_ID)
            targets.size
        }

    fun getLibraryUpdateStatus(): UpdateUpdates = Injekt.get<IUpdater>().getStatus()

    suspend fun getLibraryUpdateReport(): LibraryUpdateReport =
        withContext(Dispatchers.IO) {
            val st = Injekt.get<IUpdater>().getStatus()
            val sourcesById = runCatching { Source.getSourceList() }.getOrDefault(emptyList()).associateBy { it.id }
            val entries =
                st.mangaUpdates.map { job ->
                    val src = sourcesById[job.manga.sourceId]
                    val srcLabel = src?.let { "${it.name} (${it.lang.uppercase()})" } ?: "Source #${job.manga.sourceId}"
                    LibraryUpdateJobEntry(
                        manga = job.manga,
                        sourceName = srcLabel,
                        status = job.status,
                        errorMessage = job.errorMessage,
                    )
                }
            LibraryUpdateReport(
                isRunning = st.isRunning,
                total = st.totalJobs,
                completed = entries.filter { it.status == JobStatus.COMPLETE }.sortedBy { it.manga.title.lowercase() },
                failed = entries.filter { it.status == JobStatus.FAILED }.sortedBy { it.manga.title.lowercase() },
                skippedCount = st.skippedMangasCount,
            )
        }

    suspend fun retryFailedLibraryUpdates(mangas: List<MangaDataClass>) =
        withContext(Dispatchers.IO) {
            if (mangas.isEmpty()) return@withContext
            val updater = Injekt.get<IUpdater>()
            updater.reset()
            updater.addMangasToQueue(mangas, DEFAULT_USER_ID)
        }

    fun writeLibraryUpdateErrorLog(report: LibraryUpdateReport): File {
        val logFile = File(getDataRoot(), "library-update-errors.txt")
        val sb = StringBuilder()
        sb.appendLine("Suwayomi Desktop — Library Update Error Log")
        sb.appendLine("Tanggal : ${java.time.LocalDateTime.now()}")
        sb.appendLine("Total   : ${report.total} manga | Selesai: ${report.completed.size} | Error: ${report.failed.size}")
        sb.appendLine("=".repeat(72))
        if (report.failed.isEmpty()) {
            sb.appendLine("Tidak ada error.")
        } else {
            report.failed.forEachIndexed { idx, entry ->
                sb.appendLine("${idx + 1}. ${entry.manga.title}")
                sb.appendLine("   Source : ${entry.sourceName}")
                sb.appendLine("   Error  : ${entry.errorMessage ?: "Unknown error"}")
                sb.appendLine()
            }
        }
        logFile.parentFile?.mkdirs()
        logFile.writeText(sb.toString(), Charsets.UTF_8)
        return logFile
    }

    fun stopLibraryUpdate() {
        Injekt.get<IUpdater>().reset()
    }

    suspend fun getLatestChapterNumberMap(mangaIds: List<Int>): Map<Int, Float> =
        withContext(Dispatchers.IO) {
            if (mangaIds.isEmpty()) return@withContext emptyMap()
            transaction {
                ChapterTable
                    .selectAll()
                    .where { ChapterTable.manga inList mangaIds }
                    .groupBy { it[ChapterTable.manga].value }
                    .mapValues { (_, rows) ->
                        rows.maxOfOrNull { it[ChapterTable.chapter_number] } ?: -1f
                    }
            }
        }

    // --- Library Migration (Komikku-style) ---
    suspend fun migrateManga(
        oldMangaId: Int,
        newMangaId: Int,
        copyChaptersRead: Boolean = true,
        copyCategories: Boolean = true,
        removeOldFromLibrary: Boolean = true,
    ) = withContext(Dispatchers.IO) {
        if (oldMangaId == newMangaId) return@withContext
        // Ensure new manga details & chapters are fetched
        runCatching { Manga.getManga(newMangaId, onlineFetch = true) }
        val newChapters = runCatching { Chapter.getChapterList(newMangaId, onlineFetch = true) }.getOrDefault(emptyList())

        // Add new manga to library
        Library.addMangaToLibrary(DEFAULT_USER_ID, newMangaId)

        // Copy categories
        if (copyCategories) {
            val oldCats = CategoryManga.getMangaCategories(DEFAULT_USER_ID, oldMangaId).map { it.id }
            if (oldCats.isNotEmpty()) {
                CategoryManga.addMangaToCategories(DEFAULT_USER_ID, newMangaId, oldCats)
            }
        }

        // Copy read chapter progress by chapter number
        if (copyChaptersRead && newChapters.isNotEmpty()) {
            val oldChapters = getChapters(oldMangaId, onlineFetch = false)
            val maxReadNumber = oldChapters.filter { it.read }.maxOfOrNull { it.chapterNumber } ?: -1f
            val readNumbers = oldChapters.filter { it.read && it.chapterNumber >= 0f }.map { it.chapterNumber }.toSet()
            newChapters.forEach { newCh ->
                val shouldMarkRead =
                    (newCh.chapterNumber >= 0f && newCh.chapterNumber in readNumbers) ||
                        (maxReadNumber >= 0f && newCh.chapterNumber >= 0f && newCh.chapterNumber <= maxReadNumber)
                if (shouldMarkRead) {
                    Chapter.modifyChapter(
                        userId = DEFAULT_USER_ID,
                        mangaId = newMangaId,
                        chapterIndex = newCh.index,
                        isRead = true,
                        isBookmarked = null,
                        markPrevRead = null,
                        lastPageRead = null,
                    )
                }
            }
        }

        // Remove old manga from library
        if (removeOldFromLibrary) {
            Library.removeMangaFromLibrary(DEFAULT_USER_ID, oldMangaId)
        }
    }

    private fun normalizeTitle(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun titleSimilarity(
        a: String,
        b: String,
    ): Double {
        val na = normalizeTitle(a)
        val nb = normalizeTitle(b)
        if (na.isEmpty() || nb.isEmpty()) return 0.0
        if (na == nb) return 1.0
        if (na.contains(nb) || nb.contains(na)) return 0.85
        val wa = na.split(" ").filter { it.length > 1 }.toSet()
        val wb = nb.split(" ").filter { it.length > 1 }.toSet()
        if (wa.isEmpty() || wb.isEmpty()) return 0.0
        val inter = wa.intersect(wb).size.toDouble()
        val union = wa.union(wb).size.toDouble()
        return inter / union
    }

    suspend fun buildMigrationCandidate(
        source: SourceDataClass,
        manga: MangaDataClass,
        referenceTitle: String,
    ): MigrationCandidate =
        withContext(Dispatchers.IO) {
            val chapters =
                runCatching { Chapter.getChapterList(manga.id, onlineFetch = true) }
                    .getOrDefault(emptyList())
            val chapterCount = chapters.size
            val highestNum = chapters.maxOfOrNull { it.chapterNumber } ?: -1f
            val latestUpload = chapters.maxOfOrNull { it.uploadDate } ?: 0L
            MigrationCandidate(
                source = source,
                manga = manga,
                chapterCount = chapterCount,
                highestChapterNumber = highestNum,
                latestUploadDate = latestUpload,
                titleScore = titleSimilarity(referenceTitle, manga.title),
            )
        }

    suspend fun findMigrationCandidates(
        oldManga: MangaDataClass,
        targetSources: List<SourceDataClass>,
        criteria: MigrationCriteria,
        strictTitleMatch: Boolean = true,
    ): List<MigrationCandidate> =
        withContext(Dispatchers.IO) {
            val sem = Semaphore(4)
            val candidates =
                coroutineScope {
                    targetSources
                        .mapIndexed { idx, src ->
                            async {
                                sem.withPermit {
                                    val page =
                                        runCatching { Search.sourceSearch(src.id.toLong(), oldManga.title, 1) }
                                            .getOrNull()
                                            ?: return@withPermit null
                                    if (page.mangaList.isEmpty()) return@withPermit null

                                    val scored =
                                        page.mangaList
                                            .map { m -> m to titleSimilarity(oldManga.title, m.title) }
                                            .sortedByDescending { it.second }

                                    val (bestManga, bestScore) = scored.first()
                                    val minThreshold = if (strictTitleMatch) 0.45 else 0.15
                                    if (bestScore < minThreshold) return@withPermit null

                                    val chapters =
                                        runCatching { Chapter.getChapterList(bestManga.id, onlineFetch = true) }
                                            .getOrDefault(emptyList())

                                    val chapterCount = chapters.size
                                    val highestNum = chapters.maxOfOrNull { it.chapterNumber } ?: -1f
                                    val latestUpload = chapters.maxOfOrNull { it.uploadDate } ?: 0L

                                    idx to
                                        MigrationCandidate(
                                            source = src,
                                            manga = bestManga,
                                            chapterCount = chapterCount,
                                            highestChapterNumber = highestNum,
                                            latestUploadDate = latestUpload,
                                            titleScore = bestScore,
                                        )
                                }
                            }
                        }.awaitAll()
                        .filterNotNull()
                }

            val sorted =
                when (criteria) {
                    MigrationCriteria.MOST_CHAPTERS ->
                        candidates.sortedWith(
                            compareByDescending<Pair<Int, MigrationCandidate>> { it.second.chapterCount }
                                .thenByDescending { it.second.highestChapterNumber }
                                .thenByDescending { it.second.titleScore }
                                .thenBy { it.first },
                        )

                    MigrationCriteria.LATEST_UPDATE ->
                        candidates.sortedWith(
                            compareByDescending<Pair<Int, MigrationCandidate>> { it.second.latestUploadDate }
                                .thenByDescending { it.second.chapterCount }
                                .thenByDescending { it.second.titleScore }
                                .thenBy { it.first },
                        )

                    MigrationCriteria.HIGHEST_CHAPTER_NUMBER ->
                        candidates.sortedWith(
                            compareByDescending<Pair<Int, MigrationCandidate>> { it.second.highestChapterNumber }
                                .thenByDescending { it.second.chapterCount }
                                .thenByDescending { it.second.titleScore }
                                .thenBy { it.first },
                        )

                    MigrationCriteria.FIRST_MATCH ->
                        candidates.sortedBy { it.first }
                }

            sorted.map { it.second }
        }

    suspend fun exportTachibkBackup(targetFile: File) =
        withContext(Dispatchers.IO) {
            val stream = ProtoBackupExport.createBackup(DEFAULT_USER_ID, BackupFlags.DEFAULT)
            stream.use { input ->
                targetFile.outputStream().use { output -> input.copyTo(output) }
            }
        }

    suspend fun importTachibkBackup(sourceFile: File): String =
        withContext(Dispatchers.IO) {
            // Read all bytes upfront so the stream is NOT closed before
            // ProtoBackupImport's async background restore coroutine reads it!
            val bytes = sourceFile.readBytes()
            ProtoBackupImport.restore(
                DEFAULT_USER_ID,
                java.io.ByteArrayInputStream(bytes),
                BackupFlags.DEFAULT,
            )
        }

    fun getBackupRestoreState(restoreId: String): ProtoBackupImport.BackupRestoreState? =
        ProtoBackupImport.getRestoreState(restoreId)

    // --- Categories ---
    suspend fun getCategories(): List<CategoryDataClass> =
        withContext(Dispatchers.IO) {
            Category.getCategoryList(DEFAULT_USER_ID)
        }

    suspend fun createCategory(name: String): Int =
        withContext(Dispatchers.IO) {
            Category.createCategory(DEFAULT_USER_ID, name.trim())
        }

    suspend fun deleteCategory(categoryId: Int) =
        withContext(Dispatchers.IO) {
            Category.removeCategory(DEFAULT_USER_ID, categoryId)
        }

    suspend fun getCategoryManga(categoryId: Int): List<MangaDataClass> =
        withContext(Dispatchers.IO) {
            CategoryManga.getCategoryMangaList(DEFAULT_USER_ID, categoryId).sortedBy { it.title.lowercase() }
        }

    suspend fun getMangaCategories(mangaId: Int): List<CategoryDataClass> =
        withContext(Dispatchers.IO) {
            CategoryManga.getMangaCategories(DEFAULT_USER_ID, mangaId)
        }

    suspend fun setMangaCategories(
        mangaId: Int,
        targetCategoryIds: Set<Int>,
    ) = withContext(Dispatchers.IO) {
        val current = CategoryManga.getMangaCategories(DEFAULT_USER_ID, mangaId).map { it.id }.toSet()
        val toAdd = targetCategoryIds - current
        val toRemove = current - targetCategoryIds
        if (toAdd.isNotEmpty()) {
            CategoryManga.addMangaToCategories(DEFAULT_USER_ID, mangaId, toAdd.toList())
        }
        toRemove.forEach { catId ->
            CategoryManga.removeMangaFromCategory(DEFAULT_USER_ID, mangaId, catId)
        }
    }

    // --- Download Queue ---
    suspend fun getDownloadQueueStatus(): OldDownloadStatus =
        withContext(Dispatchers.IO) {
            DownloadManager.getOldStatus(DownloadManager.getStatus())
        }

    suspend fun startDownloads() =
        withContext(Dispatchers.IO) {
            DownloadManager.start()
        }

    suspend fun stopDownloads() =
        withContext(Dispatchers.IO) {
            DownloadManager.stop()
        }

    suspend fun clearDownloads() =
        withContext(Dispatchers.IO) {
            DownloadManager.clear()
        }

    suspend fun dequeueDownload(chapterId: Int) =
        withContext(Dispatchers.IO) {
            DownloadManager.dequeue(listOf(chapterId))
        }

    // --- Tracking (AniList, MyAnimeList, Kitsu, MangaUpdates, etc.) ---
    suspend fun getTrackers(): List<TrackerDataClass> =
        withContext(Dispatchers.IO) {
            Track.getTrackerList(DEFAULT_USER_ID)
        }

    suspend fun loginTrackerOAuth(
        trackerId: Int,
        callbackUrl: String,
    ) = withContext(Dispatchers.IO) {
        Track.login(
            DEFAULT_USER_ID,
            Track.LoginInput(trackerId = trackerId, callbackUrl = callbackUrl.trim()),
        )
    }

    suspend fun loginTrackerCredentials(
        trackerId: Int,
        username: String,
        password: String,
    ) = withContext(Dispatchers.IO) {
        Track.login(
            DEFAULT_USER_ID,
            Track.LoginInput(trackerId = trackerId, username = username.trim(), password = password),
        )
    }

    suspend fun logoutTracker(trackerId: Int) =
        withContext(Dispatchers.IO) {
            Track.logout(DEFAULT_USER_ID, Track.LogoutInput(trackerId = trackerId))
        }

    suspend fun getMangaTrackRecords(mangaId: Int): List<MangaTrackerDataClass> =
        withContext(Dispatchers.IO) {
            Track.getTrackRecordsByMangaId(DEFAULT_USER_ID, mangaId)
        }

    suspend fun searchTracker(
        trackerId: Int,
        title: String,
    ): List<TrackSearchDataClass> =
        withContext(Dispatchers.IO) {
            Track.search(DEFAULT_USER_ID, Track.SearchInput(trackerId = trackerId, title = title.trim()))
        }

    suspend fun bindTracker(
        mangaId: Int,
        trackerId: Int,
        remoteId: Long,
    ) = withContext(Dispatchers.IO) {
        Track.bind(
            userId = DEFAULT_USER_ID,
            mangaId = mangaId,
            trackerId = trackerId,
            remoteId = remoteId,
            private = false,
        )
    }

    suspend fun updateTrackRecord(
        recordId: Int,
        status: Int? = null,
        lastChapterRead: Double? = null,
        scoreString: String? = null,
    ) = withContext(Dispatchers.IO) {
        Track.update(
            DEFAULT_USER_ID,
            Track.UpdateInput(
                recordId = recordId,
                status = status,
                lastChapterRead = lastChapterRead,
                scoreString = scoreString,
            ),
        )
    }

    suspend fun refreshTrackRecord(recordId: Int) =
        withContext(Dispatchers.IO) {
            Track.refresh(DEFAULT_USER_ID, recordId)
        }

    suspend fun unbindTracker(recordId: Int) =
        withContext(Dispatchers.IO) {
            Track.unbind(DEFAULT_USER_ID, recordId, deleteRemoteTrack = false)
        }
}
