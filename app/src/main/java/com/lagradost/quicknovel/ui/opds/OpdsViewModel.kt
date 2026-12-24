package com.lagradost.quicknovel.ui.opds

import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lagradost.cloudstream4.state.ActionHandler
import com.lagradost.cloudstream4.state.DefaultEffectContainer
import com.lagradost.cloudstream4.state.DefaultStateContainer
import com.lagradost.cloudstream4.state.EffectContainer
import com.lagradost.cloudstream4.state.StateContainer
import com.lagradost.quicknovel.ErrorLoadingException
import com.lagradost.quicknovel.downloader.BookDownloadPackage
import com.lagradost.quicknovel.downloader.BookDownloader
import com.lagradost.quicknovel.opds.OpdsAcquisition
import com.lagradost.quicknovel.opds.OpdsEntry
import com.lagradost.quicknovel.opds.OpdsFeed
import com.lagradost.quicknovel.opds.OpdsLibrary
import com.lagradost.quicknovel.providers.OpdsProvider
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import com.lagradost.quicknovel.util.Apis
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.CancellationException

/** One download the user can pick, either from an entry or from its detail feed. */
@Immutable
data class OpdsChoice(
    val title: String,
    val label: String?,
    val url: String,
    val entry: OpdsEntry,
)

@Immutable
data class OpdsState(
    val catalogName: String,
    val trail: PersistentList<String> = persistentListOf(),
    val entries: PersistentList<OpdsEntry> = persistentListOf(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: Throwable? = null,
    val hasMore: Boolean = false,
    val choices: PersistentList<OpdsChoice>? = null,
    val searchOpen: Boolean = false,
    val query: String = "",
) {
    val section: String? get() = trail.lastOrNull()
    val canGoUp: Boolean get() = trail.size > 1
}

sealed class OpdsAction {
    data class Open(val entry: OpdsEntry) : OpdsAction()
    data class Download(val choice: OpdsChoice) : OpdsAction()
    object Up : OpdsAction()
    object Refresh : OpdsAction()
    object LoadMore : OpdsAction()
    object DismissChoices : OpdsAction()
    object OpenSearch : OpdsAction()
    object CloseSearch : OpdsAction()
    data class SetQuery(val query: String) : OpdsAction()
    object SubmitSearch : OpdsAction()
}

sealed class OpdsEffect {
    data class Downloading(val name: String) : OpdsEffect()
    data class Failed(val error: Throwable) : OpdsEffect()

    /** The catalog declares no OpenSearch template, so it cannot be searched. */
    object NoSearch : OpdsEffect()
}

class OpdsViewModel(private val api: OpdsProvider?) : ViewModel(),
    StateContainer<OpdsState> by DefaultStateContainer(
        OpdsState(catalogName = api?.catalog?.name.orEmpty())
    ),
    EffectContainer<OpdsEffect> by DefaultEffectContainer(),
    ActionHandler<OpdsAction> {

    companion object {
        fun provideFactory(bundle: Bundle) = viewModelFactory {
            initializer {
                val apiName = bundle.getString("apiName")
                OpdsViewModel(Apis.getApiFromNameNull(apiName) as? OpdsProvider)
            }
        }
    }

    /** Stack of the feeds the user walked through, the last one being on screen. */
    private val pages = mutableListOf<OpdsFeed>()

    init {
        viewModelScope.launch {
            val catalog = api?.catalog
            if (catalog == null) {
                updateState { copy(loading = false, error = ErrorLoadingException()) }
            } else {
                load(catalog.url)
            }
        }
    }

    override fun onAction(action: OpdsAction) {
        when (action) {
            is OpdsAction.Open -> open(action.entry)
            is OpdsAction.Download -> download(action.choice)
            OpdsAction.Up -> goUp()
            OpdsAction.Refresh -> viewModelScope.launch { reload() }
            OpdsAction.LoadMore -> viewModelScope.launch { loadMore() }
            OpdsAction.DismissChoices -> updateState { copy(choices = null) }
            OpdsAction.OpenSearch -> updateState { copy(searchOpen = true) }
            OpdsAction.CloseSearch -> updateState { copy(searchOpen = false) }
            is OpdsAction.SetQuery -> updateState { copy(query = action.query) }
            OpdsAction.SubmitSearch -> search()
        }
    }

    private suspend fun load(url: String) {
        updateState { copy(loading = true, error = null) }
        try {
            val feed = fetch(url)
            pages.add(feed)
            render()
        } catch (t: Throwable) {
            fail(t)
        }
    }

    private suspend fun reload() {
        val current = pages.lastOrNull() ?: return
        updateState { copy(loading = true, error = null) }
        try {
            pages[pages.lastIndex] = fetch(current.url)
            render()
        } catch (t: Throwable) {
            fail(t)
        }
    }

    private suspend fun loadMore() {
        val current = pages.lastOrNull() ?: return
        val next = current.nextUrl ?: return
        updateState { copy(loadingMore = true) }
        try {
            val feed = fetch(next)
            pages[pages.lastIndex] = current.copy(
                entries = (current.entries + feed.entries).distinctBy { it.id },
                nextUrl = feed.nextUrl,
            )
            render()
        } catch (t: Throwable) {
            fail(t)
        } finally {
            updateState { copy(loadingMore = false) }
        }
    }

    /**
     * Pushes the catalog's own search feed as another page, so that going up returns to
     * whatever the user was browsing before.
     * */
    private fun search() {
        val query = state.value.query.trim()
        val provider = api ?: return
        if (query.isEmpty()) return

        viewModelScope.launch {
            updateState { copy(searchOpen = false, loading = true, error = null) }
            try {
                val results = provider.searchFeed(query)
                if (results == null) {
                    updateState { copy(loading = false) }
                    postEffect { OpdsEffect.NoSearch }
                    return@launch
                }
                pages.add(results)
                render()
            } catch (t: Throwable) {
                fail(t)
            }
        }
    }

    private fun open(entry: OpdsEntry) {
        if (entry.isDownloadable) {
            offer(entry.title, entry, entry.acquisitions)
            return
        }
        val section = entry.sectionUrl ?: return
        viewModelScope.launch {
            updateState { copy(loading = true, error = null) }
            try {
                val feed = fetch(section)
                val books = feed.entries.filter { it.isDownloadable }
                // A feed whose entries are all the same book is that book's page, so the
                // formats belong in the sheet; anything else is a list to browse.
                val isBookPage = books.isNotEmpty() &&
                        feed.entries.size == books.size &&
                        books.map { it.title }.distinct().size == 1
                if (isBookPage) {
                    val choices = books.flatMap { book ->
                        book.acquisitions.map { acquisition ->
                            OpdsChoice(book.title, acquisition.label, acquisition.url, book)
                        }
                    }.toPersistentList()
                    updateState { copy(loading = false, choices = choices) }
                } else {
                    pages.add(feed)
                    render()
                }
            } catch (t: Throwable) {
                fail(t)
            }
        }
    }

    /** Skips the sheet when a book only offers one file. */
    private fun offer(title: String, entry: OpdsEntry, acquisitions: List<OpdsAcquisition>) {
        val choices = acquisitions.map { acquisition ->
            OpdsChoice(title, acquisition.label, acquisition.url, entry)
        }
        if (choices.size == 1) {
            download(choices.single())
        } else {
            updateState { copy(choices = choices.toPersistentList()) }
        }
    }

    private fun download(choice: OpdsChoice) {
        updateState { copy(choices = null) }
        val provider = api ?: return
        // The entry is kept with the book, so opening it from the library does not have to
        // find the feed again — many catalogs point their ids at plain pages, not feeds.
        val siblings = pages.lastOrNull()?.entries.orEmpty()
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { OpdsLibrary.save(choice.entry, siblings) }
                val epub = provider.toEpubResponse(
                    choice.entry.copy(
                        title = choice.title,
                        acquisitions = listOf(OpdsAcquisition(choice.url, choice.label, null)),
                    )
                )
                BookDownloader.download(
                    response = ImmutableSearchResponse.from(epub),
                    bookPackage = BookDownloadPackage.AfterOffset(0),
                )
                postEffect { OpdsEffect.Downloading(choice.title) }
            } catch (t: Throwable) {
                postEffect { OpdsEffect.Failed(t) }
            }
        }
    }

    private fun goUp() {
        if (pages.size <= 1) return
        pages.removeAt(pages.lastIndex)
        render()
    }

    private fun render() {
        val current = pages.lastOrNull() ?: return
        updateState {
            copy(
                trail = pages.map { it.title }.toPersistentList(),
                entries = current.entries.toPersistentList(),
                loading = false,
                error = null,
                hasMore = current.nextUrl != null,
            )
        }
    }

    private suspend fun fail(t: Throwable) {
        if (t is CancellationException) return
        updateState { copy(loading = false, error = t) }
        postEffect { OpdsEffect.Failed(t) }
    }

    private suspend fun fetch(url: String): OpdsFeed = withContext(Dispatchers.IO) {
        api?.feed(url) ?: throw ErrorLoadingException()
    }
}
