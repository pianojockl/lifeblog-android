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
    val feedbackSaving: Boolean = false,
    val feedbackMessage: String? = null,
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
                _state.update { st ->
                    st.copy(detail = detail, loading = false, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(loading = false, error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }

    fun saveFeedback(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(feedbackSaving = true, feedbackMessage = null) }
            try {
                val settings = container.settings.current()
                val saved = withContext(Dispatchers.IO) {
                    container.api(settings).saveFeedback(entryId, trimmed)
                }
                _state.update { st ->
                    st.copy(
                        detail = st.detail?.copy(feedback = saved),
                        feedbackSaving = false,
                        feedbackMessage = "Feedback gespeichert",
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        feedbackSaving = false,
                        feedbackMessage = "Fehler: ${e.message ?: "Speichern fehlgeschlagen"}",
                    )
                }
            }
        }
    }

    fun deleteFeedback() {
        viewModelScope.launch {
            _state.update { it.copy(feedbackSaving = true, feedbackMessage = null) }
            try {
                val settings = container.settings.current()
                withContext(Dispatchers.IO) {
                    container.api(settings).deleteFeedback(entryId)
                }
                _state.update { st ->
                    st.copy(
                        detail = st.detail?.copy(feedback = null),
                        feedbackSaving = false,
                        feedbackMessage = "Feedback gelöscht",
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        feedbackSaving = false,
                        feedbackMessage = "Fehler: ${e.message ?: "Löschen fehlgeschlagen"}",
                    )
                }
            }
        }
    }

    fun clearFeedbackMessage() {
        _state.update { it.copy(feedbackMessage = null) }
    }
}
