package org.pianojockl.lifeblog.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.EntryDetail

data class EntryDetailState(
    val detail: EntryDetail? = null,
    val loading: Boolean = true,
    val error: String? = null,
)

class EntryDetailViewModel(
    private val container: AppContainer,
    private val entryId: Int,
) : ViewModel() {
    private val _state = MutableStateFlow(EntryDetailState())
    val state: StateFlow<EntryDetailState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val detail = withContext(Dispatchers.IO) {
                    container.api(settings).entryDetail(entryId)
                }
                _state.value = EntryDetailState(detail = detail, loading = false, error = null)
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
