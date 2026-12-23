@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.calendar

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.CalendarOccurrenceItem
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.components.LifeblogBottomBar
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDate
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatTime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)
private val fullDayFormatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", Locale.GERMAN)
private val dayMonthFormatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN)
private val shortDayFormatter = DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)
private val shortDayYearFormatter = DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN)
private val inputDateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
private val weekdayLabels = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

private fun capitalize(s: String): String =
    if (s.isEmpty()) s else s.replaceFirstChar { it.uppercase(Locale.GERMAN) }

private fun parseDateInput(text: String): LocalDate? {
    val t = text.trim()
    Regex("""(\d{1,2})\.(\d{1,2})\.(\d{2,4})""").matchEntire(t)?.let { m ->
        val day = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        var year = m.groupValues[3].toInt()
        if (year < 100) year += 2000
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }
    Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""").matchEntire(t)?.let { m ->
        return runCatching {
            LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }.getOrNull()
    }
    return null
}

private fun localDateOf(item: CalendarOccurrenceItem): LocalDate? {
    val iso = item.startLocalIso ?: item.startUtc ?: return null
    return runCatching { OffsetDateTime.parse(iso).toLocalDate() }
        .getOrElse { runCatching { LocalDate.parse(iso.take(10)) }.getOrNull() }
}

private fun dateCounts(items: List<CalendarOccurrenceItem>): Map<LocalDate, Int> {
    val counts = mutableMapOf<LocalDate, Int>()
    items.forEach { item ->
        localDateOf(item)?.let { date -> counts[date] = (counts[date] ?: 0) + 1 }
    }
    return counts
}

private fun timeLabel(item: CalendarOccurrenceItem): String {
    if (item.allDay) return "Ganztägig"
    val start = item.startLocalIso ?: item.startUtc
    val end = item.endLocalIso ?: item.endUtc
    return if (end != null && start != null && formatDate(end) == formatDate(start)) {
        "${formatTime(start)}–${formatTime(end)}"
    } else {
        formatDateTime(start)
    }
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onModeChange: (CalendarViewMode) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToDate: (LocalDate) -> Unit,
    onRefresh: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (AppDestination) -> Unit,
) {
    val context = LocalContext.current
    var showJumpDialog by remember { mutableStateOf(false) }

    val byDate = remember(state.items) {
        state.items.groupBy { localDateOf(it) }
    }
    val counts = remember(state.items) { dateCounts(state.items) }

    val periodLabel = when (state.mode) {
        CalendarViewMode.MONTH ->
            capitalize(YearMonth.from(state.anchorDate).format(monthFormatter))
        CalendarViewMode.WEEK -> {
            val (start, end) = calendarVisibleRange(CalendarViewMode.WEEK, state.anchorDate)
            val kw = start.get(WeekFields.ISO.weekOfWeekBasedYear())
            val endText = if (start.year == end.year) end.format(shortDayFormatter)
            else end.format(shortDayYearFormatter)
            "KW $kw · ${start.format(shortDayFormatter)} – $endText"
        }
        CalendarViewMode.DAY -> capitalize(state.anchorDate.format(fullDayFormatter))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalender") },
                actions = {
                    TextButton(onClick = onToday) { Text("Heute") }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Einstellungen")
                    }
                },
            )
        },
        bottomBar = { LifeblogBottomBar(selected = AppDestination.CALENDAR, onSelect = onSelectTab) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                }
                Text(
                    periodLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNext) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Vor")
                }
                IconButton(onClick = { showJumpDialog = true }) {
                    Icon(Icons.Default.DateRange, contentDescription = "Zu Datum springen")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.mode == CalendarViewMode.MONTH,
                    onClick = { onModeChange(CalendarViewMode.MONTH) },
                    label = { Text("Monat") },
                )
                FilterChip(
                    selected = state.mode == CalendarViewMode.WEEK,
                    onClick = { onModeChange(CalendarViewMode.WEEK) },
                    label = { Text("Woche") },
                )
                FilterChip(
                    selected = state.mode == CalendarViewMode.DAY,
                    onClick = { onModeChange(CalendarViewMode.DAY) },
                    label = { Text("Tag") },
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showJumpDialog = true }) { Text("Datum…") }
            }
            if (state.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp))
            }
            if (state.error != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Fehler: ${state.error}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRefresh) { Text("Erneut") }
                }
            }
            val today = LocalDate.now()
            val listState = rememberLazyListState()
            Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (state.mode) {
                    CalendarViewMode.MONTH -> {
                        item(key = "month-grid") {
                            MonthGrid(
                                anchor = state.anchorDate,
                                selected = state.selectedDate,
                                today = today,
                                counts = counts,
                                onSelectDate = onSelectDate,
                            )
                        }
                        item(key = "selected-day") {
                            DayHeader(
                                date = state.selectedDate,
                                count = byDate[state.selectedDate].orEmpty().size,
                                isToday = state.selectedDate == today,
                                isSelected = true,
                            )
                        }
                        val dayItems = byDate[state.selectedDate].orEmpty()
                        if (dayItems.isEmpty()) {
                            item(key = "selected-empty") { EmptyDayHint() }
                        } else {
                            items(dayItems, key = { "occ-${it.occurrenceId}" }) { occ ->
                                CalendarCard(occ, onClick = { onOpenEntry(occ.entryId) })
                            }
                        }
                    }

                    CalendarViewMode.WEEK -> {
                        val (start, _) = calendarVisibleRange(CalendarViewMode.WEEK, state.anchorDate)
                        item(key = "week-strip") {
                            WeekStrip(
                                weekStart = start,
                                selected = state.selectedDate,
                                today = today,
                                counts = counts,
                                onSelectDate = onSelectDate,
                            )
                        }
                        for (offset in 0L..6L) {
                            val date = start.plusDays(offset)
                            val dayItems = byDate[date].orEmpty()
                            item(key = "day-$date") {
                                DayHeader(
                                    date = date,
                                    count = dayItems.size,
                                    isToday = date == today,
                                    isSelected = date == state.selectedDate,
                                    onClick = { onSelectDate(date) },
                                )
                            }
                            if (dayItems.isEmpty()) {
                                item(key = "empty-$date") {
                                    Text(
                                        "Keine Termine",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                                    )
                                }
                            } else {
                                items(dayItems, key = { "occ-${it.occurrenceId}" }) { occ ->
                                    CalendarCard(occ, onClick = { onOpenEntry(occ.entryId) })
                                }
                            }
                        }
                    }

                    CalendarViewMode.DAY -> {
                        val date = state.selectedDate
                        val dayItems = byDate[date].orEmpty()
                        item(key = "day-header") {
                            DayHeader(
                                date = date,
                                count = dayItems.size,
                                isToday = date == today,
                                isSelected = true,
                            )
                        }
                        if (dayItems.isEmpty()) {
                            item(key = "day-empty") { EmptyDayHint() }
                        } else {
                            items(dayItems, key = { "occ-${it.occurrenceId}" }) { occ ->
                                CalendarCard(occ, onClick = { onOpenEntry(occ.entryId) })
                            }
                        }
                    }
                }
            }
            VerticalScrollbar(
                listState = listState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
            }
        }
    }

    if (showJumpDialog) {
        var text by remember { mutableStateOf(state.selectedDate.format(inputDateFormatter)) }
        var error by remember { mutableStateOf<String?>(null) }
        fun submit() {
            val parsed = parseDateInput(text)
            if (parsed == null) {
                error = "Bitte TT.MM.JJJJ oder JJJJ-MM-TT eingeben"
            } else {
                onJumpToDate(parsed)
                showJumpDialog = false
            }
        }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Zu Datum springen") },
            text = {
                Column {
                    Text(
                        "Datum eingeben (TT.MM.JJJJ oder JJJJ-MM-TT) oder aus dem Kalender wählen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; error = null },
                        label = { Text("Datum") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = { error?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                    TextButton(onClick = {
                        val base = parseDateInput(text) ?: state.selectedDate
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                val picked = LocalDate.of(year, month + 1, day)
                                onJumpToDate(picked)
                                showJumpDialog = false
                            },
                            base.year, base.monthValue - 1, base.dayOfMonth,
                        ).show()
                    }) { Text("Aus Kalender wählen") }
                }
            },
            confirmButton = {
                TextButton(onClick = { submit() }) { Text("Springen") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Abbrechen") }
            },
        )
    }
}

@Composable
private fun MonthGrid(
    anchor: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    counts: Map<LocalDate, Int>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val ym = YearMonth.from(anchor)
    val (gridStart, gridEnd) = calendarVisibleRange(CalendarViewMode.MONTH, anchor)
    val days = generateSequence(gridStart) { d -> d.plusDays(1) }
        .takeWhile { !it.isAfter(gridEnd) }
        .toList()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { label ->
                    Text(
                        label,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    )
                }
            }
            days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        MonthDayCell(
                            date = date,
                            inMonth = YearMonth.from(date) == ym,
                            isToday = date == today,
                            isSelected = date == selected,
                            eventCount = counts[date] ?: 0,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    eventCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val dotColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .padding(2.dp)
            .height(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(
                if (isToday && !isSelected) Modifier.border(
                    1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.height(6.dp),
            ) {
                repeat(minOf(eventCount, 3)) {
                    Box(Modifier.size(4.dp).background(dotColor, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun WeekStrip(
    weekStart: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    counts: Map<LocalDate, Int>,
    onSelectDate: (LocalDate) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.fillMaxWidth().padding(8.dp)) {
            for (offset in 0L..6L) {
                val date = weekStart.plusDays(offset)
                val isSelected = date == selected
                val isToday = date == today
                val bg = when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else -> Color.Transparent
                }
                val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable { onSelectDate(date) }
                        .padding(vertical = 6.dp),
                ) {
                    Text(
                        weekdayLabels[date.dayOfWeek.value - 1],
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                        color = textColor,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.height(6.dp),
                    ) {
                        repeat(minOf(counts[date] ?: 0, 3)) {
                            Box(
                                Modifier.size(4.dp).background(
                                    if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.primary,
                                    CircleShape,
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    date: LocalDate,
    count: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val title = buildString {
        if (isToday) append("Heute · ")
        append(capitalize(date.format(dayMonthFormatter)))
        if (date.year != LocalDate.now().year) append(" ${date.year}")
    }
    val modifier = Modifier.fillMaxWidth().then(
        if (onClick != null) Modifier.clickable { onClick() } else Modifier
    )
    Column(modifier.padding(top = 8.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (count == 0) "Keine Termine" else if (count == 1) "1 Termin" else "$count Termine",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun EmptyDayHint() {
    Text(
        "Keine Termine an diesem Tag.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = 12.dp),
    )
}

@Composable
private fun CalendarCard(occ: CalendarOccurrenceItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    timeLabel(occ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (!occ.calendarName.isNullOrBlank()) {
                    Text(
                        " · ${occ.calendarName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!occ.rrule.isNullOrBlank()) {
                    Text(
                        " · ⟳",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                occ.title ?: "(ohne Titel)",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            occ.location?.let { loc ->
                val label = listOfNotNull(loc.label, loc.address).joinToString(" · ")
                if (label.isNotBlank()) {
                    Text(
                        "📍 $label",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!occ.description.isNullOrBlank()) {
                Text(
                    occ.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
