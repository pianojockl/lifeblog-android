package org.pianojockl.lifeblog.ui.calendar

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
import org.pianojockl.lifeblog.data.CalendarOccurrenceItem
import java.time.YearMonth

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val items: List<CalendarOccurrenceItem> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
)

class CalendarViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()

    init { load(reset = true) }

    fun previousMonth() {
        _state.update { it.copy(month = it.month.minusMonths(1)) }
        load(reset = true)
    }

    fun nextMonth() {
        _state.update { it.copy(month = it.month.plusMonths(1)) }
        load(reset = true)
    }

    fun refresh() = load(reset = true)

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.nextCursor == null) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        viewModelScope.launch {
            val current = _state.value
            _state.update {
                if (reset) it.copy(loading = true, loadingMore = false, error = null)
                else it.copy(loadingMore = true, error = null)
            }
            try {
                val settings = container.settings.current()
                val from = current.month.atDay(1).toString()
                val to = current.month.atEndOfMonth().toString()
                val page = withContext(Dispatchers.IO) {
                    container.api(settings).calendar(
                        from = from, to = to,
                        cursor = if (reset) null else current.nextCursor,
                    )
                }
                _state.update { st ->
                    val merged = if (reset) page.items else (st.items + page.items).distinctBy { it.occurrenceId }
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
                    it.copy(loading = false, loadingMore = false,
                        error = e.message ?: "Verbindung fehlgeschlagen")
                }
            }
        }
    }
}
