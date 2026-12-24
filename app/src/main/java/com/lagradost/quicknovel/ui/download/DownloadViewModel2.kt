package com.lagradost.quicknovel.ui.download

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream4.AppSettings
import com.lagradost.cloudstream4.state.ActionHandler
import com.lagradost.cloudstream4.state.DebounceQuery
import com.lagradost.cloudstream4.state.DefaultStateContainer
import com.lagradost.cloudstream4.state.StateContainer
import com.lagradost.quicknovel.BaseApplication.Companion.getKey
import com.lagradost.quicknovel.BaseApplication.Companion.getKeys
import com.lagradost.quicknovel.BaseApplication.Companion.removeKey
import com.lagradost.quicknovel.BookDownloader2
import com.lagradost.quicknovel.BookDownloader2Helper.IMPORT_SOURCE_PDF
import com.lagradost.quicknovel.RESULT_BOOKMARK
import com.lagradost.quicknovel.RESULT_BOOKMARK_STATE
import com.lagradost.quicknovel.downloader.BookAction
import com.lagradost.quicknovel.downloader.BookDownloadListPayload
import com.lagradost.quicknovel.downloader.BookDownloadPackage
import com.lagradost.quicknovel.downloader.BookDownloadPayload
import com.lagradost.quicknovel.downloader.BookDownloadStatus
import com.lagradost.quicknovel.downloader.BookDownloader
import com.lagradost.quicknovel.downloader.BookNotifications
import com.lagradost.quicknovel.downloader.BookReader
import com.lagradost.quicknovel.downloader.BookRefreshListPayload
import com.lagradost.quicknovel.downloader.BookState
import com.lagradost.quicknovel.downloader.BookState.setupMutex
import com.lagradost.quicknovel.downloader.BookStateChanged
import com.lagradost.quicknovel.ui.ReadType
import com.lagradost.quicknovel.ui.common.ImmutableSearchList
import com.lagradost.quicknovel.ui.common.LibraryFilter
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import com.lagradost.quicknovel.ui.common.SearchResponseAction
import com.lagradost.quicknovel.ui.common.SearchResponseOperation
import com.lagradost.quicknovel.ui.common.SortingMethodType
import com.lagradost.quicknovel.ui.download.DownloadDialog.DeleteBookmark
import com.lagradost.quicknovel.ui.download.DownloadDialog.DeleteItem
import com.lagradost.quicknovel.util.ResultCached
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

const val LAST_ACCES_SORT = 7
const val REVERSE_LAST_ACCES_SORT = 8
const val CHAPTER_SORT = 11
const val REVERSE_CHAPTER_SORT = 12

@Immutable
data class DownloadPageState(
    val query: String = "",
    val page: ImmutableSearchList = ImmutableSearchList(),
    val sortingMethod: SortingMethodType = SortingMethodType.Default,
    val filters: Set<LibraryFilter> = emptySet(),
    /** False until the first load is done, so the empty state does not flash before it */
    val loaded: Boolean = false,
    /** null -> not shown */
    val dialog: DownloadDialog? = null,
)

@Immutable
sealed class DownloadDialog {
    object Sorting : DownloadDialog()
    object Filters : DownloadDialog()
    data class DeleteItem(val item: ImmutableSearchResponse) : DownloadDialog()
    data class DeleteBookmark(val item: ImmutableSearchResponse) : DownloadDialog()
}

@Immutable
sealed class DownloadPageAction {
    object Refresh : DownloadPageAction()
    data class Search(val query: String) : DownloadPageAction()
    data class ResultAction(val action: SearchResponseAction) : DownloadPageAction()
    object ShowSorting : DownloadPageAction()
    object ShowFilters : DownloadPageAction()
    object DismissDialog : DownloadPageAction()
    data class SelectSortingMethod(val sortingMethod: SortingMethodType) : DownloadPageAction()
    data class SetFilters(val filters: Set<LibraryFilter>) : DownloadPageAction()
}

class DownloadViewModel2(
    val appSettings: AppSettings
) : ViewModel(), ActionHandler<DownloadPageAction>,
    StateContainer<DownloadPageState> by DefaultStateContainer(DownloadPageState()) {
    private val searchPipe = DebounceQuery()
    override fun onAction(action: DownloadPageAction) {
        when (action) {
            is DownloadPageAction.Refresh -> {
                viewModelScope.launch {
                    refreshDownloads()
                    refreshBookmarks()
                }
            }

            is DownloadPageAction.Search -> {
                viewModelScope.launch {
                    searchPipe.emit(action.query)
                }
            }

            is DownloadPageAction.ResultAction -> {
                resultAction(action.action)
            }

            DownloadPageAction.ShowSorting -> {
                updateState {
                    copy(dialog = DownloadDialog.Sorting)
                }
            }

            DownloadPageAction.ShowFilters -> {
                updateState {
                    copy(dialog = DownloadDialog.Filters)
                }
            }

            is DownloadPageAction.SetFilters -> {
                appSettings.downloads.libraryFilters.set(action.filters.map { it.name }.toSet())
                updateState {
                    copy(filters = action.filters, dialog = null)
                }
            }

            DownloadPageAction.DismissDialog -> {
                updateState {
                    copy(dialog = null)
                }
            }

            is DownloadPageAction.SelectSortingMethod -> {
                updateState {
                    appSettings.downloads.downloadSortingMethod.set(action.sortingMethod)
                    copy(
                        sortingMethod = action.sortingMethod,
                        page = page.search(sortingMethod = action.sortingMethod)
                    )
                }
            }
        }
    }

    private fun onRefreshingChanged(item: BookDownloader2.RefreshQuery) = viewModelScope.launch {
        // This is a hijack of the "generating" system, however we assume that it is fine
        updateState {
            copy(
                page = page.update(item.id) {
                    copy(generating = item.refreshing)
                },
            )
        }
    }

    private fun onBookmarkChanged(id: Int) = viewModelScope.launch {
        val result = getKey<ResultCached>(RESULT_BOOKMARK, id.toString())
        val readType = ReadType.fromSpinner(getKey<Int>(RESULT_BOOKMARK_STATE, id.toString()))
            .takeIf { it != ReadType.NONE }

        updateState {
            val existing = page.data[id]
            /** A download owns the row; the bookmark only carries a reading status */
            if (existing?.downloadState != null) {
                return@updateState copy(page = page.update(id) { copy(readType = readType) })
            }

            if (result == null || readType == null) {
                copy(page = page.delete(id))
            } else {
                val response = ImmutableSearchResponse.from(result).copy(readType = readType)
                copy(
                    page = if (existing == null) {
                        page.insert(id, response)
                    } else {
                        page.update(id) { response }
                    }
                )
            }
        }
    }

    private fun readEpub(response: ImmutableSearchResponse) = viewModelScope.launch {
        val id = response.id!!
        try {
            if (BookReader.openStoredChapters(response)) return@launch
            BookReader.readEpub(response, generating = {
                updateState {
                    copy(page = page.update(id) { copy(generating = true) })
                }
            })
        } finally {
            updateState {
                copy(page = page.update(id) { copy(generating = false) })
            }
        }
    }

    private fun streamEpub(response: ImmutableSearchResponse) = viewModelScope.launch {
        val id = response.id!!
        try {
            BookReader.streamRead(response, generating = {
                updateState {
                    copy(page = page.update(id) { copy(generating = true) })
                }
            })
        } finally {
            updateState {
                copy(page = page.update(id) { copy(generating = false) })
            }
        }
    }

    private fun resultAction(action: SearchResponseAction) {
        when (action.operation) {
            SearchResponseOperation.Read -> {
                readEpub(action.response)
            }

            SearchResponseOperation.Open, SearchResponseOperation.NoOp -> {
                action.doAction()
            }

            SearchResponseOperation.Stream -> {
                streamEpub(action.response)
            }

            SearchResponseOperation.AskDelete -> {
                if (action.response.downloadState != null) {
                    updateState { copy(dialog = DeleteItem(action.response)) }
                } else {
                    updateState { copy(dialog = DeleteBookmark(action.response)) }
                }
            }

            SearchResponseOperation.Delete -> {
                val id = action.response.id!!
                if (action.response.downloadState != null) {
                    viewModelScope.launch {
                        BookDownloader.delete(id)
                    }
                } else {
                    removeKey(RESULT_BOOKMARK, id.toString())
                    removeKey(RESULT_BOOKMARK_STATE, id.toString())
                    updateState {
                        copy(page = page.delete(id))
                    }
                }
            }

            SearchResponseOperation.Metadata -> {
                action.doAction()
            }

            SearchResponseOperation.Download -> {
                BookDownloader.download(
                    response = action.response,
                    bookPackage = BookDownloadPackage.AfterOffset(
                        offset = action.response.downloadState?.downloadOffset ?: 0
                    )
                )
            }

            SearchResponseOperation.Pause -> {
                val id = action.response.id!!
                BookNotifications.notify(
                    id,
                    BookAction.Pause
                )
            }

            SearchResponseOperation.Resume -> {
                val id = action.response.id!!
                BookNotifications.notify(
                    id,
                    BookAction.Resume
                )
            }

            SearchResponseOperation.Stop -> {
                val id = action.response.id!!
                BookNotifications.notify(
                    id,
                    BookAction.Stop
                )
            }
        }
    }


    suspend fun refreshBookmarks() = withContext(Dispatchers.Default) {
        val pageData = state.value.page
        val bookmarked = pageData.sorted
            .mapNotNull { id -> pageData.data[id] }
            .filter { response -> response.id?.let { id -> getKey<Int>(RESULT_BOOKMARK_STATE, id.toString()) } != null }
            .toPersistentList()
        if (bookmarked.isEmpty()) return@withContext
        BookDownloader.refreshBookmarks(
            data = BookRefreshListPayload(responses = bookmarked, page = 0)
        )
    }

    suspend fun refreshDownloads() = withContext(Dispatchers.Default) {
        val downloadPage = state.value.page

        val values =
            /** Only refresh the selected ones */
            downloadPage.sorted.mapNotNull { index -> downloadPage.data[index] }.filter { card ->
                val notImported = !card.isImported && card.apiName != IMPORT_SOURCE_PDF
                val downloadState = card.downloadState ?: return@filter false
                val canDownload = (card.downloadPercentage ?: return@filter false) > 0.9f
                val notDownloading =
                    downloadState.downloadStatus != BookDownloadStatus.Downloading
                notImported && canDownload && notDownloading
            }

        /*
        downloadInfoMutex.withLock {
            for ((id, _) in values) {
                downloadProgress[id]?.apply {
                    state = DownloadState.IsPending
                    lastUpdatedMs = System.currentTimeMillis()
                    downloadProgressChanged.invoke(id to this@apply)
                }
            }
        }*/
        BookDownloader.downloadList(
            payload = BookDownloadListPayload(payloads = values.map { response ->
                BookDownloadPayload(
                    response = response, bookPackage = BookDownloadPackage.AfterOffset(
                        response.downloadState?.downloadOffset ?: 0
                    )
                )
            }.toPersistentList()),
        )
    }

    init {
        viewModelScope.launch {
            searchPipe.launch { newQuery ->
                updateState {
                    copy(
                        query = newQuery,
                        page = page.search(newQuery)
                    )
                }
            }
        }
        viewModelScope.launch {
            loadAll()
        }
        BookState.onRemoved += this::onDownloadRemoved
        BookState.onStatusChanged += this::onDownloadAdded

        BookDownloader2.bookmarkChanged += this::onBookmarkChanged
        BookDownloader2.refreshingChanged += this::onRefreshingChanged
        BookDownloader2.chapterReadChanged += this::onChapterChanged
        BookDownloader2.openChanged += this::onOpen
    }

    override fun onCleared() {
        BookState.onRemoved -= this::onDownloadRemoved
        BookState.onStatusChanged -= this::onDownloadAdded

        BookDownloader2.bookmarkChanged -= this::onBookmarkChanged
        BookDownloader2.refreshingChanged -= this::onRefreshingChanged
        BookDownloader2.chapterReadChanged -= this::onChapterChanged
        BookDownloader2.openChanged -= this::onOpen
    }

    fun onOpen(id: Int) {
        updateState {
            copy(page = page.update(id) {
                copy(
                    lastChaptersRead = ImmutableSearchResponse.lastChaptersRead(name, id),
                    timeOfPageOpened = ImmutableSearchResponse.timeOfPageOpened(id),
                    epubSize = ImmutableSearchResponse.epubSize(id)
                )
            })
        }
    }

    fun onChapterChanged(name: String) {
        updateState {
            var out = page
            val ids = out.data.filter { it.value.name == name }
            for (id in ids.keys) {
                out = out.update(id) {
                    copy(
                        lastChaptersRead = ImmutableSearchResponse.lastChaptersRead(name, id),
                        chaptersRead = ImmutableSearchResponse.chaptersRead(id),
                        timeOfPageOpened = ImmutableSearchResponse.timeOfPageOpened(id),
                        epubSize = ImmutableSearchResponse.epubSize(id)
                    )
                }
            }
            copy(page = out)
        }
    }

    fun onDownloadAdded(item: BookStateChanged) = viewModelScope.launch {
        updateState {
            val newResponse = item.response
            copy(
                page = if (page.data.containsKey(item.id)) {
                    page.update(item.id) {
                        /** We want to keep the uuid stuff here, and avoid setting loadData,
                         * as that causes a cache problem */
                        newResponse.copy(
                            timeOfPageOpened = timeOfPageOpened,
                            randomUuid = randomUuid,
                            loadData = null,
                        )
                    }
                } else {
                    page.insert(item.id, newResponse.copy(loadData = null))
                },
            )
        }
    }

    fun onDownloadRemoved(id: Int) = viewModelScope.launch {
        val bookmark = getKey<ResultCached>(RESULT_BOOKMARK, id.toString())
        val bookmarkState = getKey<Int>(RESULT_BOOKMARK_STATE, id.toString())
        val readType = ReadType.fromSpinner(bookmarkState).takeIf { it != ReadType.NONE }
        val bookmarkResponse = bookmark
            ?.takeIf { readType != null }
            ?.let { ImmutableSearchResponse.from(it.copy(id = id)).copy(readType = readType) }

        updateState {
            copy(
                page = when {
                    bookmarkResponse == null -> page.delete(id)
                    page.data.containsKey(id) -> page.update(id) { bookmarkResponse }
                    else -> page.insert(id, bookmarkResponse)
                },
            )
        }
    }

    suspend fun loadAll() = withContext(Dispatchers.Default) {
        run {
            val newSortingMethod = appSettings.downloads.downloadSortingMethod.get()
            val newQuery = ""
            val newFilters = appSettings.downloads.libraryFilters.get()
                .mapNotNullTo(mutableSetOf(), LibraryFilter::fromName)
            updateState {
                copy(
                    query = newQuery,
                    sortingMethod = newSortingMethod,
                    filters = newFilters
                )
            }
        }

        val bookmarks = hashMapOf<Int, ImmutableSearchResponse>()
        val keys = getKeys(RESULT_BOOKMARK_STATE)
        for (key in keys ?: emptyList()) {
            val type = getKey<Int>(key) ?: continue
            val readType = ReadType.fromSpinner(type)
            if (readType == ReadType.NONE) continue
            val id = key.replaceFirst(
                RESULT_BOOKMARK_STATE,
                RESULT_BOOKMARK
            )
            val cached = getKey<ResultCached>(id) ?: continue
            // Very weird issue tbh
            val correctId = key.removePrefix("$RESULT_BOOKMARK_STATE/").toIntOrNull() ?: cached.id
            bookmarks[correctId] = ImmutableSearchResponse.from(cached.copy(id = correctId))
                .copy(readType = readType)
        }

        /** Somewhat racy here, but we assume that setupMutex is taken by the BookDownloader3 first */
        val downloads = setupMutex.withLock {
            BookState.currentStatusMap.entries.associate { it.key to it.value.response }
        }

        val stateValue = state.value

        /**
         * A novel is one row even when it is both downloaded and bookmarked; the download wins
         * the row while the bookmark still supplies the reading status.
         */
        val merged = (bookmarks + downloads)
            .mapValues { (id, response) -> response.copy(readType = bookmarks[id]?.readType) }
            .toPersistentMap()

        updateState {
            copy(
                page = ImmutableSearchList.new(
                    merged,
                    stateValue.query,
                    stateValue.sortingMethod
                ),
                loaded = true
            )
        }
    }
}