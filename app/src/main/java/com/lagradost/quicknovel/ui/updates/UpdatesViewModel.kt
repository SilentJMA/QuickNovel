package com.lagradost.quicknovel.ui.updates

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lagradost.cloudstream4.state.ActionHandler
import com.lagradost.cloudstream4.state.DefaultStateContainer
import com.lagradost.cloudstream4.state.StateContainer
import com.lagradost.quicknovel.downloader.BookAction
import com.lagradost.quicknovel.downloader.BookNotifications
import com.lagradost.quicknovel.downloader.BookReader
import com.lagradost.quicknovel.downloader.BookState
import com.lagradost.quicknovel.downloader.BookState.setupMutex
import com.lagradost.quicknovel.downloader.BookStateChanged
import com.lagradost.quicknovel.ui.common.ImmutableSearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Immutable
data class UpdatesPageState(
    val buckets: UpdatesBuckets = UpdatesBuckets(emptyList(), emptyList(), emptyList(), emptyList()),
    val isLoading: Boolean = true,
)

@Immutable
sealed class UpdatesPageAction {
    object Reload : UpdatesPageAction()
    data class Read(val item: ImmutableSearchResponse) : UpdatesPageAction()
    data class Control(val item: ImmutableSearchResponse, val action: BookAction) : UpdatesPageAction()
}

class UpdatesViewModel : ViewModel(),
    StateContainer<UpdatesPageState> by DefaultStateContainer(UpdatesPageState()),
    ActionHandler<UpdatesPageAction> {

    private var loadJob: Job? = null

    private val reloadOnStatusChanged: (BookStateChanged) -> Unit = { updateBuckets() }
    private val reloadOnRemoved: (Int) -> Unit = { updateBuckets() }

    init {
        BookState.onStatusChanged += reloadOnStatusChanged
        BookState.onRemoved += reloadOnRemoved
        updateBuckets()
    }

    override fun onCleared() {
        BookState.onStatusChanged -= reloadOnStatusChanged
        BookState.onRemoved -= reloadOnRemoved
        super.onCleared()
    }

    override fun onAction(action: UpdatesPageAction) {
        when (action) {
            is UpdatesPageAction.Reload -> updateBuckets()
            is UpdatesPageAction.Read -> read(action.item)
            is UpdatesPageAction.Control -> action.item.id?.let { id ->
                BookNotifications.notify(id, action.action)
            }
        }
    }

    private fun read(item: ImmutableSearchResponse) {
        if (item.id == null) return
        viewModelScope.launch {
            if (BookReader.openStoredChapters(item)) return@launch
            BookReader.readEpub(item)
        }
    }

    private fun updateBuckets() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val buckets = withContext(Dispatchers.Default) {
                val items = setupMutex.withLock {
                    BookState.currentStatusMap.values.map { it.response }
                }
                buildUpdatesBuckets(items, System.currentTimeMillis())
            }
            updateState { copy(buckets = buckets, isLoading = false) }
        }
    }
}
