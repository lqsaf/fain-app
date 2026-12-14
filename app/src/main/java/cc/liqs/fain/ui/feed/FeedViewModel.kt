package cc.liqs.fain.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cc.liqs.fain.data.NewsRepository
import cc.liqs.fain.data.model.NewsItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FeedViewModel(private val repository: NewsRepository) : ViewModel() {

    data class UiState(
        val items: List<NewsItem> = emptyList(),
        val readIds: Map<String, Long> = emptyMap(),
        val lastUpdated: String? = null,
        val syncing: Boolean = true,
        val refreshing: Boolean = false,
        val error: Boolean = false,
    )

    private val _state = MutableStateFlow(loadInitial())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        refresh(userInitiated = false)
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

    fun refresh(userInitiated: Boolean = true) {
        viewModelScope.launch {
            _state.update { it.copy(syncing = true, refreshing = it.refreshing || userInitiated) }
            val result = repository.refresh()
            _state.update { current ->
                result.fold(
                    onSuccess = { sync ->
                        current.copy(
                            items = sync.items,
                            lastUpdated = sync.lastUpdated,
                            readIds = repository.readIdsNow(),
                            syncing = false,
                            refreshing = false,
                            error = false,
                        )
                    },
                    onFailure = {
                        current.copy(syncing = false, refreshing = false, error = true)
                    },
                )
            }
        }
    }

    fun markRead(id: String) {
        repository.markRead(id)
        _state.update { it.copy(readIds = it.readIds + (id to System.currentTimeMillis())) }
    }

    companion object {
        fun factory(repository: NewsRepository) = viewModelFactory {
            initializer { FeedViewModel(repository) }
        }
    }
}
