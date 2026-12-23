package org.pianojockl.lifeblog.ui.contacts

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
import org.pianojockl.lifeblog.data.ContactDetail
import org.pianojockl.lifeblog.data.ContactSummary

data class ContactsUiState(
    val items: List<ContactSummary> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val query: String = "",
    val hasMore: Boolean = false,
    val nextCursor: Int? = null,
)

class ContactsViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ContactsUiState())
    val state: StateFlow<ContactsUiState> = _state.asStateFlow()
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
                val api = container.api(settings)
                val (items, next) = withContext(Dispatchers.IO) {
                    api.contacts(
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

data class ContactDetailState(
    val detail: ContactDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val mergeCandidates: List<ContactSummary> = emptyList(),
    val mergeLoading: Boolean = false,
    val mergePreview: ContactDetail? = null,
    val mergePreviewLoading: Boolean = false,
    val lastSplitNewId: Int? = null,
)

class ContactDetailViewModel(
    private val container: AppContainer,
    private val contactId: Int,
) : ViewModel() {
    private val _state = MutableStateFlow(ContactDetailState())
    val state: StateFlow<ContactDetailState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).contactDetail(contactId)
                }
                _state.update {
                    it.copy(detail = detail, loading = false, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }

    fun setOverride(name: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).setDisplayNameOverride(contactId, name)
                }
                _state.update {
                    it.copy(detail = detail, busy = false,
                        message = if (name == null) "Override entfernt" else "Anzeigename gespeichert")
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = "Fehler: ${e.message ?: "Speichern fehlgeschlagen"}") }
            }
        }
    }

    fun setNotes(notes: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, message = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).setContactNotes(contactId, notes)
                }
                _state.update {
                    it.copy(detail = detail, busy = false,
                        message = if (notes == null) "Notizen entfernt" else "Notizen gespeichert")
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = "Fehler: ${e.message ?: "Speichern fehlgeschlagen"}") }
            }
        }
    }

    fun searchMergeContacts(query: String) {
        viewModelScope.launch {
            _state.update { it.copy(mergeLoading = true) }
            try {
                val settings = container.settings.current()
                val (items, _) = withContext(Dispatchers.IO) {
                    container.api(settings).contacts(query = query.takeIf { it.isNotBlank() }, limit = 30)
                }
                _state.update { it.copy(mergeCandidates = items.filter { c -> c.id != contactId }, mergeLoading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(mergeLoading = false, message = "Fehler: ${e.message ?: "Suche fehlgeschlagen"}") }
            }
        }
    }

    fun previewMerge(otherId: Int) {
        viewModelScope.launch {
            _state.update { it.copy(mergePreviewLoading = true, mergePreview = null) }
            try {
                val settings = container.settings.current()
                val other = withContext(Dispatchers.IO) {
                    container.api(settings).contactDetail(otherId)
                }
                _state.update { it.copy(mergePreview = other, mergePreviewLoading = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(mergePreviewLoading = false,
                        message = "Fehler: ${e.message ?: "Vorschau fehlgeschlagen"}")
                }
            }
        }
    }

    fun clearMergePreview() {
        _state.update { it.copy(mergePreview = null, mergePreviewLoading = false) }
    }

    fun mergeWith(otherId: Int) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, error = null, mergePreview = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).mergeContacts(contactId, otherId)
                }
                _state.update {
                    it.copy(detail = detail, busy = false, mergeCandidates = emptyList(),
                        mergePreview = null, mergePreviewLoading = false,
                        message = "Person zusammengeführt")
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = "Fehler: ${e.message ?: "Zusammenführen fehlgeschlagen"}") }
            }
        }
    }

    fun split(identifiers: List<Pair<String, String>>, newName: String?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null, error = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).splitContact(contactId, identifiers, newName)
                }
                _state.update {
                    it.copy(detail = detail, busy = false,
                        lastSplitNewId = detail.newContactId,
                        message = "Neue Person #${detail.newContactId ?: "?"} angelegt")
                }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = "Fehler: ${e.message ?: "Aufteilen fehlgeschlagen"}") }
            }
        }
    }

    fun clearMessage() { _state.update { it.copy(message = null) } }
}
