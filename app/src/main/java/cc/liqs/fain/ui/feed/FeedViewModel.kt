package cc.liqs.fain.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cc.liqs.fain.data.NewsRepository
import cc.liqs.fain.data.local.BookmarksRepository
import cc.liqs.fain.data.model.NewsItem
import cc.liqs.fain.domain.FeedView
import cc.liqs.fain.domain.newUnreadItems
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

class FeedViewModel(
    private val repository: NewsRepository,
    private val bookmarks: BookmarksRepository,
) : ViewModel() {

    data class UiState(
        val items: List<NewsItem> = emptyList(),
        val readIds: Map<String, Long> = emptyMap(),
        val lastUpdated: String? = null,
        val syncing: Boolean = true,
        val error: Boolean = false,
        val bookmarks: Set<String> = emptySet(),
        val bookmarksOnly: Boolean = false,
        val pendingItems: List<NewsItem> = emptyList(),
    ) {
        val hasPending: Boolean get() = pendingItems.isNotEmpty()
    }

    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val syncMutex = Mutex()

    /** Новые непрочитанные новости после первичной синхронизации (для уведомлений). */
    private val _newItems = MutableSharedFlow<List<NewsItem>>(extraBufferCapacity = 1)
    val newItems: SharedFlow<List<NewsItem>> = _newItems.asSharedFlow()
    private var initialSyncDone = false

    init {
        viewModelScope.launch { sync(showInitialStatus = true) }
    }

    private fun loadInitial(): UiState {
        val snapshot = repository.loadCached()
        return UiState(
            items = snapshot.items,
            readIds = snapshot.readIds,
            lastUpdated = snapshot.lastUpdated,
            syncing = true,
            bookmarks = bookmarks.load(),
        )
    }

    fun refresh() {
        viewModelScope.launch { sync(showInitialStatus = true) }
    }

    /**
     * Тихый опрос раз в 10 секунд: новые новости не вставляются под пальцем,
     * а копятся в [UiState.pendingItems] до нажатия «к новым».
     */
    suspend fun pollForUpdates() {
        if (!syncMutex.tryLock()) return
        try {
            repository.refresh().onSuccess { sync ->
                val previous = _state.value
                val knownIds = (previous.items + previous.pendingItems).mapTo(HashSet()) { it.id }
                val newOnes = if (initialSyncDone) {
                    newUnreadItems(knownIds, sync.items, previous.readIds)
                } else {
                    emptyList()
                }
                initialSyncDone = true
                _state.update { current ->
                    current.copy(
                        pendingItems = FeedView.mergePending(current.pendingItems, newOnes),
                        readIds = repository.readIdsNow(),
                        lastUpdated = sync.lastUpdated,
                        error = false,
                    )
                }
                if (newOnes.isNotEmpty()) _newItems.tryEmit(newOnes)
            }
        } finally {
            syncMutex.unlock()
        }
    }

    /** Показать накопленные новые новости. */
    fun applyPending() {
        _state.update {
            it.copy(
                items = FeedView.mergePending(it.items, it.pendingItems),
                pendingItems = emptyList(),
            )
        }
    }

    private suspend fun sync(showInitialStatus: Boolean) {
        if (!syncMutex.tryLock()) return
        try {
            if (showInitialStatus) _state.update { it.copy(syncing = true) }
            val result = repository.refresh()
            _state.update { current ->
                result.fold(
                    onSuccess = { sync ->
                        initialSyncDone = true
                        current.copy(
                            items = sync.items,
                            lastUpdated = sync.lastUpdated,
                            readIds = repository.readIdsNow(),
                            syncing = false,
                            error = false,
                            pendingItems = emptyList(),
                        )
                    },
                    onFailure = {
                        current.copy(syncing = false, error = true)
                    },
                )
            }
        } finally {
            syncMutex.unlock()
        }
    }

    fun markRead(id: String) {
        repository.markRead(id)
        _state.update {
            it.copy(
                readIds = it.readIds + (id to System.currentTimeMillis()),
                pendingItems = it.pendingItems.filterNot { pending -> pending.id == id },
            )
        }
    }

    fun toggleBookmark(id: String) {
        _state.update { it.copy(bookmarks = bookmarks.toggle(id)) }
    }

    fun setBookmarksOnly(enabled: Boolean) {
        _state.update { it.copy(bookmarksOnly = enabled) }
    }

    companion object {
        const val POLL_INTERVAL_MS = 10_000L

        fun factory(repository: NewsRepository, bookmarks: BookmarksRepository) = viewModelFactory {
            initializer { FeedViewModel(repository, bookmarks) }
        }
    }
}
