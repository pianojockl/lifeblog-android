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
                _state.value = ContactDetailState(detail = detail, loading = false, error = null)
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
