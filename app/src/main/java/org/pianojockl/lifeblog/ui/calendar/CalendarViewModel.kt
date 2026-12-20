package org.pianojockl.lifeblog.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.CalendarOccurrenceItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class CalendarViewMode { MONTH, WEEK, DAY }

data class CalendarUiState(
    val mode: CalendarViewMode = CalendarViewMode.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val items: List<CalendarOccurrenceItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
)

fun calendarVisibleRange(mode: CalendarViewMode, anchor: LocalDate): Pair<LocalDate, LocalDate> =
    when (mode) {
        CalendarViewMode.MONTH -> {
            val ym = YearMonth.from(anchor)
            val first = ym.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val last = ym.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            first to last
        }
        CalendarViewMode.WEEK -> {
            val monday = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            monday to monday.plusDays(6)
        }
        CalendarViewMode.DAY -> anchor to anchor
    }

class CalendarViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(CalendarUiState())
    val state: StateFlow<CalendarUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init { reload() }

    fun refresh() = reload()

    fun previous() = shift(-1)

    fun next() = shift(1)

    private fun shift(step: Long) {
        val cur = _state.value
        val newDate = when (cur.mode) {
            CalendarViewMode.MONTH -> cur.anchorDate.plusMonths(step)
            CalendarViewMode.WEEK -> cur.anchorDate.plusWeeks(step)
            CalendarViewMode.DAY -> cur.anchorDate.plusDays(step)
        }
        _state.update { it.copy(anchorDate = newDate, selectedDate = newDate) }
        reload()
    }

    fun goToday() {
        val today = LocalDate.now()
        val cur = _state.value
        if (cur.anchorDate == today && cur.selectedDate == today && !cur.loading) return
        _state.update { it.copy(anchorDate = today, selectedDate = today) }
        reload()
    }

    fun jumpToDate(date: LocalDate) {
        _state.update { it.copy(anchorDate = date, selectedDate = date) }
        reload()
    }

    fun setMode(mode: CalendarViewMode) {
        val cur = _state.value
        if (cur.mode == mode) return
        val (oldFrom, oldTo) = calendarVisibleRange(cur.mode, cur.anchorDate)
        val anchor = cur.selectedDate
        val (newFrom, newTo) = calendarVisibleRange(mode, anchor)
        _state.update { it.copy(mode = mode, anchorDate = anchor, selectedDate = anchor) }
        if (oldFrom != newFrom || oldTo != newTo) reload()
    }

    /** Tap on a day in the month grid or week strip. */
    fun selectDate(date: LocalDate) {
        val cur = _state.value
        val (oldFrom, oldTo) = calendarVisibleRange(cur.mode, cur.anchorDate)
        val (newFrom, newTo) = calendarVisibleRange(cur.mode, date)
        _state.update { it.copy(anchorDate = date, selectedDate = date) }
        if (oldFrom != newFrom || oldTo != newTo) reload()
    }

    private fun reload() {
        loadJob?.cancel()
        val snapshot = _state.value
        val (from, to) = calendarVisibleRange(snapshot.mode, snapshot.anchorDate)
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, items = emptyList()) }
            try {
                val settings = container.settings.current()
                val api = container.api(settings)
                val all = mutableListOf<CalendarOccurrenceItem>()
                var cursor: String? = null
                var guard = 0
                while (guard < 20) {
                    val page = withContext(Dispatchers.IO) {
                        api.calendar(
                            from = from.toString(),
                            to = to.toString(),
                            cursor = cursor,
                            limit = 500,
                        )
                    }
                    all += page.items
                    cursor = page.nextCursor
                    if (!page.hasMore || cursor == null) break
                    guard++
                }
                _state.update { st ->
                    val (nowFrom, nowTo) = calendarVisibleRange(st.mode, st.anchorDate)
                    if (nowFrom != from || nowTo != to) st
                    else st.copy(
                        items = all.distinctBy { it.occurrenceId },
                        loading = false,
                        error = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { st ->
                    val (nowFrom, nowTo) = calendarVisibleRange(st.mode, st.anchorDate)
                    if (nowFrom != from || nowTo != to) st
                    else st.copy(
                        loading = false,
                        error = e.message ?: "Verbindung fehlgeschlagen",
                    )
                }
            }
        }
    }
}
