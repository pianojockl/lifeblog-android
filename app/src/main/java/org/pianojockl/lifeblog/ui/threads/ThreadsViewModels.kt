package org.pianojockl.lifeblog.ui.threads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.data.ThreadDetail
import org.pianojockl.lifeblog.data.ThreadSummary

data class ThreadsUiState(
    val items: List<ThreadSummary> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val query: String = "",
    val hasMore: Boolean = false,
    val nextCursor: Int? = null,
)

class ThreadsViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ThreadsUiState())
    val state: StateFlow<ThreadsUiState> = _state.asStateFlow()
    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init { load(reset = true) }

    fun refresh() = load(reset = true)

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            load(reset = true)
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.nextCursor == null) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        if (reset) loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = _state.value
            _state.update {
                if (reset) it.copy(loading = true, error = null)
                else it.copy(loadingMore = true, error = null)
            }
            try {
                val settings = container.settings.current()
                val (items, next) = withContext(Dispatchers.IO) {
                    container.api(settings).threads(
                        query = current.query.takeIf { it.isNotBlank() },
                        cursor = if (reset) null else current.nextCursor,
                        limit = 100,
                    )
                }
                _state.update { st ->
                    val merged = if (reset) items else (st.items + items).distinctBy { it.id }
                    st.copy(
                        items = merged,
                        loading = false,
                        loadingMore = false,
                        hasMore = next != null,
                        nextCursor = next,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, loadingMore = false,
                        error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}

data class ThreadDetailState(
    val thread: ThreadDetail? = null,
    val items: List<EntrySummary> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
)

class ThreadDetailViewModel(
    private val container: AppContainer,
    private val threadId: Int,
) : ViewModel() {
    private val _state = MutableStateFlow(ThreadDetailState())
    val state: StateFlow<ThreadDetailState> = _state.asStateFlow()

    init { load(reset = true) }

    fun load(reset: Boolean = true) {
        viewModelScope.launch {
            val current = _state.value
            _state.update {
                if (reset) it.copy(loading = true, error = null)
                else it.copy(loadingMore = true, error = null)
            }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val result = withContext(Dispatchers.IO) {
                    val thread = if (reset) api.threadDetail(threadId) else current.thread
                    val page = api.timeline(
                        threadId = threadId,
                        cursor = if (reset) null else current.nextCursor,
                        limit = 50,
                    )
                    thread to page
                }
                val (thread, page) = result
                _state.update { st ->
                    val merged = if (reset) page.items else (st.items + page.items).distinctBy { it.id }
                    st.copy(
                        thread = thread,
                        items = merged,
                        loading = false,
                        loadingMore = false,
                        hasMore = page.hasMore,
                        nextCursor = page.nextCursor,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, loadingMore = false,
                        error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.nextCursor == null) return
        load(reset = false)
    }
}
