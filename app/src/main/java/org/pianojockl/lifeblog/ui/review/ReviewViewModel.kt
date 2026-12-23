package org.pianojockl.lifeblog.ui.review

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
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.data.FeedbackItem
import org.pianojockl.lifeblog.data.ReviewSummary

data class ReviewKind(val key: String, val label: String)

val REVIEW_KINDS = listOf(
    ReviewKind("feedback", "Feedback"),
    ReviewKind("missing_media", "Fehlende Medien"),
    ReviewKind("undated", "Ohne Datum"),
    ReviewKind("empty", "Leere Nachrichten"),
)

data class ReviewUiState(
    val kind: String = "feedback",
    val summary: ReviewSummary? = null,
    val feedbackItems: List<FeedbackItem> = emptyList(),
    val entries: List<EntrySummary> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val busyEntryId: Int? = null,
    val message: String? = null,
)

class ReviewViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    init { load() }

    fun setKind(kind: String) {
        if (_state.value.kind == kind) return
        _state.update { it.copy(kind = kind) }
        loadContent()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val summary = withContext(Dispatchers.IO) { api.reviewSummary() }
                _state.update { it.copy(summary = summary) }
                loadContentInternal(api)
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }

    fun loadContent() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val summary = withContext(Dispatchers.IO) { api.reviewSummary() }
                _state.update { it.copy(summary = summary) }
                loadContentInternal(api)
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }

    private suspend fun loadContentInternal(api: org.pianojockl.lifeblog.data.LifeblogApi) {
        val kind = _state.value.kind
        if (kind == "feedback") {
            val items = withContext(Dispatchers.IO) { api.feedbackList() }
            _state.update {
                it.copy(feedbackItems = items, entries = emptyList(), loading = false, error = null)
            }
        } else {
            val entries = withContext(Dispatchers.IO) { api.reviewEntries(kind) }
            _state.update {
                it.copy(entries = entries, feedbackItems = emptyList(), loading = false, error = null)
            }
        }
    }

    fun setFeedbackStatus(item: FeedbackItem, status: String) {
        viewModelScope.launch {
            _state.update { it.copy(busyEntryId = item.entryId, message = null) }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                withContext(Dispatchers.IO) {
                    api.saveFeedback(item.entryId, item.body, status = status, category = item.category)
                }
                _state.update {
                    it.copy(busyEntryId = null,
                        message = if (status == "done") "Als erledigt markiert" else "Wieder geöffnet")
                }
                loadContent()
            } catch (e: Exception) {
                _state.update {
                    it.copy(busyEntryId = null,
                        message = "Fehler: ${e.message ?: "Status konnte nicht geändert werden"}")
                }
            }
        }
    }
}
