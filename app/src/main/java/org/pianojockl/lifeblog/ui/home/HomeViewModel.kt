package org.pianojockl.lifeblog.ui.home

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
import org.pianojockl.lifeblog.data.ArchiveStats
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.data.ReviewSummary

data class HomeUiState(
    val stats: ArchiveStats? = null,
    val review: ReviewSummary? = null,
    val recent: List<EntrySummary> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val (stats, recent, review) = withContext(Dispatchers.IO) {
                    val api = container.api(settings)
                    Triple(api.stats(), api.timeline(limit = 8).items, api.reviewSummary())
                }
                _state.update {
                    it.copy(stats = stats, recent = recent, review = review,
                        loading = false, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
