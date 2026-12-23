package org.pianojockl.lifeblog.ui.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.ContactSummary
import org.pianojockl.lifeblog.data.GalleryItem
import org.pianojockl.lifeblog.data.YearInfo

data class MediaGalleryUiState(
    val items: List<GalleryItem> = emptyList(),
    val kind: String? = null,
    val collectionSlug: String? = null,
    val years: Set<Int> = emptySet(),
    val channel: String? = null,
    val contactId: Int? = null,
    val contactName: String? = null,
    val contactCandidates: List<ContactSummary> = emptyList(),
    val contactSearchLoading: Boolean = false,
    val collections: List<CollectionInfo> = emptyList(),
    val availableYears: List<YearInfo> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextOffset: Int? = null,
)

class MediaGalleryViewModel(
    private val container: AppContainer,
    initialContactId: Int? = null,
    initialContactName: String? = null,
    initialCollectionSlug: String? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        MediaGalleryUiState(
            contactId = initialContactId,
            contactName = initialContactName,
            collectionSlug = initialCollectionSlug,
        )
    )
    val state: StateFlow<MediaGalleryUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadFilters()
        reload()
    }

    fun loadFilters() {
        viewModelScope.launch {
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val (cols, yrs) = withContext(Dispatchers.IO) {
                    api.collections() to api.years()
                }
                val cid = _state.value.contactId
                val resolvedName = if (cid != null && _state.value.contactName == null) {
                    withContext(Dispatchers.IO) {
                        runCatching { api.contactDetail(cid).summary.displayName }.getOrNull()
                    }
                } else null
                _state.update {
                    it.copy(
                        collections = cols,
                        availableYears = yrs,
                        contactName = resolvedName ?: it.contactName,
                    )
                }
            } catch (_: Exception) {
                // filter lists are optional; gallery still works without them
            }
        }
    }

    fun refresh() {
        loadFilters()
        reload()
    }

    fun setKind(kind: String?) {
        if (_state.value.kind == kind) return
        _state.update { it.copy(kind = kind) }
        reload()
    }

    fun setCollection(slug: String?) {
        if (_state.value.collectionSlug == slug) return
        _state.update { it.copy(collectionSlug = slug) }
        reload()
    }

    fun setYears(years: Set<Int>) {
        if (_state.value.years == years) return
        _state.update { it.copy(years = years) }
        reload()
    }

    fun setChannel(channel: String?) {
        if (_state.value.channel == channel) return
        _state.update { it.copy(channel = channel) }
        reload()
    }

    fun setContact(contactId: Int?, name: String?) {
        if (_state.value.contactId == contactId) return
        _state.update { it.copy(contactId = contactId, contactName = name) }
        reload()
    }

    fun searchContacts(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(contactSearchLoading = true) }
            try {
                val settings = container.settings.current()
                val list = withContext(Dispatchers.IO) {
                    container.api(settings).contacts(
                        query = query.takeIf { it.isNotBlank() }, limit = 30,
                    ).first
                }
                _state.update { it.copy(contactCandidates = list, contactSearchLoading = false) }
            } catch (_: Exception) {
                _state.update { it.copy(contactSearchLoading = false) }
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.nextOffset == null) return
        load(reset = false)
    }

    private fun reload() {
        load(reset = true)
    }

    private fun load(reset: Boolean) {
        if (reset) loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = _state.value
            _state.update {
                if (reset) it.copy(loading = true, loadingMore = false, error = null, items = emptyList())
                else it.copy(loadingMore = true, error = null)
            }
            try {
                val settings = container.settings.current()
                val page = withContext(Dispatchers.IO) {
                    container.api(settings).gallery(
                        kind = current.kind,
                        collections = current.collectionSlug?.let { setOf(it) } ?: emptySet(),
                        years = current.years,
                        channel = current.channel,
                        contactId = current.contactId,
                        limit = 60,
                        offset = if (reset) 0 else (current.nextOffset ?: 0),
                    )
                }
                _state.update { st ->
                    val merged = if (reset) page.items else (st.items + page.items).distinctBy { it.attachmentId to it.entryId }
                    st.copy(
                        items = merged,
                        loading = false,
                        loadingMore = false,
                        hasMore = page.hasMore,
                        nextOffset = page.nextOffset,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.update {
                    it.copy(loading = false, loadingMore = false,
                        error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
