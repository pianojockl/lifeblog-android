package org.pianojockl.lifeblog.ui.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.SourceInfo
import org.pianojockl.lifeblog.data.YearInfo

data class TimelineUiState(
    val items: List<EntrySummary> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val query: String = "",
    val channel: String? = null,
    val contactId: Int? = null,
    val threadId: Int? = null,
    val from: String? = null,
    val to: String? = null,
    val entryType: String? = null,
    val direction: String? = null,
    val hideUndated: Boolean = false,
    val sourceKey: String? = null,
    val collectionSlug: String? = null,
    val sources: List<SourceInfo> = emptyList(),
    val sourcesLoading: Boolean = false,
    val sourcesError: String? = null,
    val collections: List<CollectionInfo> = emptyList(),
    val collectionsLoading: Boolean = false,
    val collectionsError: String? = null,
    val years: Set<Int> = emptySet(),
    val availableYears: List<YearInfo> = emptyList(),
    val yearsLoading: Boolean = false,
    val yearsError: String? = null,
)

class TimelineViewModel(
    private val container: AppContainer,
    private val fixedContactId: Int? = null,
    private val fixedThreadId: Int? = null,
    initialCollectionSlug: String? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        TimelineUiState(
            contactId = fixedContactId,
            threadId = fixedThreadId,
            collectionSlug = initialCollectionSlug,
        )
    )
    val state: StateFlow<TimelineUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        load(reset = true)
        loadSources()
        loadCollections()
        loadYears()
    }

    fun refresh() {
        load(reset = true)
        loadSources()
        loadCollections()
        loadYears()
    }

    fun loadCollections() {
        if (_state.value.collectionsLoading) return
        viewModelScope.launch {
            _state.update { it.copy(collectionsLoading = true, collectionsError = null) }
            try {
                val settings = container.settings.current()
                val list = withContext(Dispatchers.IO) { container.api(settings).collections() }
                _state.update {
                    it.copy(collections = list, collectionsLoading = false, collectionsError = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(collectionsLoading = false,
                        collectionsError = e.message ?: "Batches konnten nicht geladen werden")
                }
            }
        }
    }

    fun setCollection(slug: String?) {
        val cur = _state.value
        if (cur.collectionSlug == slug && cur.sourceKey == null) return
        _state.update { it.copy(collectionSlug = slug, sourceKey = null) }
        load(reset = true)
    }

    fun loadYears() {
        if (_state.value.yearsLoading) return
        viewModelScope.launch {
            _state.update { it.copy(yearsLoading = true, yearsError = null) }
            try {
                val settings = container.settings.current()
                val list = withContext(Dispatchers.IO) { container.api(settings).years() }
                _state.update { it.copy(availableYears = list, yearsLoading = false, yearsError = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(yearsLoading = false,
                        yearsError = e.message ?: "Jahre konnten nicht geladen werden")
                }
            }
        }
    }

    fun setYears(years: Set<Int>) {
        if (_state.value.years == years) return
        _state.update { it.copy(years = years) }
        load(reset = true)
    }

    fun loadSources() {
        if (_state.value.sourcesLoading) return
        viewModelScope.launch {
            _state.update { it.copy(sourcesLoading = true, sourcesError = null) }
            try {
                val settings = container.settings.current()
                val list = withContext(Dispatchers.IO) { container.api(settings).sources() }
                _state.update { it.copy(sources = list, sourcesLoading = false, sourcesError = null) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(sourcesLoading = false,
                        sourcesError = e.message ?: "Quellen konnten nicht geladen werden")
                }
            }
        }
    }

    fun setSource(sourceKey: String?) {
        val cur = _state.value
        if (cur.sourceKey == sourceKey && cur.collectionSlug == null) return
        _state.update { it.copy(sourceKey = sourceKey, collectionSlug = null) }
        load(reset = true)
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            load(reset = true)
        }
    }

    fun setChannel(channel: String?) {
        if (_state.value.channel == channel) return
        _state.update { it.copy(channel = channel) }
        load(reset = true)
    }

    fun setDateRange(from: String?, to: String?) {
        _state.update { it.copy(from = from, to = to) }
        load(reset = true)
    }

    fun setEntryType(entryType: String?) {
        if (_state.value.entryType == entryType) return
        _state.update { it.copy(entryType = entryType) }
        load(reset = true)
    }

    fun setDirection(direction: String?) {
        if (_state.value.direction == direction) return
        _state.update { it.copy(direction = direction) }
        load(reset = true)
    }

    fun setHideUndated(hide: Boolean) {
        if (_state.value.hideUndated == hide) return
        _state.update { it.copy(hideUndated = hide) }
        load(reset = true)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.nextCursor == null) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        if (reset) {
            loadJob?.cancel()
        }
        loadJob = viewModelScope.launch {
            val current = _state.value
            _state.update {
                if (reset) it.copy(loading = true, error = null)
                else it.copy(loadingMore = true, error = null)
            }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val page = withContext(Dispatchers.IO) {
                    api.timeline(
                        channel = current.channel,
                        query = current.query.takeIf { it.isNotBlank() },
                        contactId = fixedContactId,
                        threadId = fixedThreadId,
                        sourceKey = current.sourceKey,
                        collections = current.collectionSlug?.let { setOf(it) } ?: emptySet(),
                        from = current.from,
                        to = current.to,
                        entryType = current.entryType,
                        direction = current.direction,
                        hideUndated = current.hideUndated,
                        years = current.years,
                        cursor = if (reset) null else current.nextCursor,
                        limit = 50,
                    )
                }
                _state.update { st ->
                    val merged = if (reset) page.items else (st.items + page.items).distinctBy { it.id }
                    st.copy(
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
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        error = e.message ?: "Verbindung fehlgeschlagen",
                    )
                }
            }
        }
    }
}
