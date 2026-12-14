package cc.liqs.fain.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cc.liqs.fain.data.NewsRepository
import cc.liqs.fain.data.model.NewsItem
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

class FeedViewModel(private val repository: NewsRepository) : ViewModel() {

    data class UiState(
        val items: List<NewsItem> = emptyList(),
        val readIds: Map<String, Long> = emptyMap(),
        val lastUpdated: String? = null,
        val syncing: Boolean = true,
        val error: Boolean = false,
    )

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
        )
    }

    /** Ручная синхронизация (старт приложения): с индикацией состояния. */
    fun refresh() {
        viewModelScope.launch { sync(showInitialStatus = true) }
    }

    /**
     * Тихый опрос раз в 10 секунд: без индикаторов и без ошибок.
     * Если ничего не изменилось, состояние не трогаем.
     */
    suspend fun pollForUpdates() {
        if (!syncMutex.tryLock()) return
        try {
            repository.refresh().onSuccess { sync ->
                val previous = _state.value
                val newOnes = if (initialSyncDone) {
                    newUnreadItems(previous.items.mapTo(HashSet()) { it.id }, sync.items, previous.readIds)
                } else {
                    emptyList()
                }
                initialSyncDone = true
                _state.update { current ->
                    if (sync.items == current.items && sync.lastUpdated == current.lastUpdated) {
                        current
                    } else {
                        current.copy(
                            items = sync.items,
                            lastUpdated = sync.lastUpdated,
                            readIds = repository.readIdsNow(),
                            error = false,
                        )
                    }
                }
                if (newOnes.isNotEmpty()) _newItems.tryEmit(newOnes)
            }
        } finally {
            syncMutex.unlock()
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
        _state.update { it.copy(readIds = it.readIds + (id to System.currentTimeMillis())) }
    }

    companion object {
        const val POLL_INTERVAL_MS = 10_000L

        fun factory(repository: NewsRepository) = viewModelFactory {
            initializer { FeedViewModel(repository) }
        }
    }
}
