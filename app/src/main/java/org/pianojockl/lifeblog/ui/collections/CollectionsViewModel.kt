package org.pianojockl.lifeblog.ui.collections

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
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.SourceInfo

data class CollectionsUiState(
    val collections: List<CollectionInfo> = emptyList(),
    val sources: List<SourceInfo> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class CollectionsViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(CollectionsUiState())
    val state: StateFlow<CollectionsUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val (cols, srcs) = withContext(Dispatchers.IO) {
                    val api = container.api(settings)
                    api.collections() to api.sources()
                }
                _state.update {
                    it.copy(collections = cols, sources = srcs, loading = false, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
