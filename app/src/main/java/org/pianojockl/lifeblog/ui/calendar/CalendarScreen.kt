@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.CalendarOccurrenceItem
import org.pianojockl.lifeblog.ui.components.LifeblogBottomBar
import org.pianojockl.lifeblog.ui.components.TopTab
import org.pianojockl.lifeblog.ui.formatDate
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (TopTab) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalender") },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Einstellungen")
                    }
                },
            )
        },
        bottomBar = { LifeblogBottomBar(selected = TopTab.CALENDAR, onSelect = onSelectTab) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vorheriger Monat")
                }
                Text(
                    state.month.format(monthFormatter).replaceFirstChar { it.uppercase(Locale.GERMAN) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Nächster Monat")
                }
            }
            if (state.error != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Fehler: ${state.error}", color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onRefresh) { Text("Erneut") }
                }
            }
            when {
                state.loading && state.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.items.isEmpty() && state.error == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Keine Termine in diesem Monat.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    val dayGroups = state.items
                        .groupBy { (it.startLocalIso ?: it.startUtc ?: "?").take(10) }
                        .toList().sortedBy { it.first }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        dayGroups.forEach { (day, occurrences) ->
                            item(key = "day-$day") {
                                Text(
                                    formatDate(occurrences.first().startLocalIso ?: occurrences.first().startUtc),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                )
                            }
                            items(occurrences.size, key = { idx -> occurrences[idx].occurrenceId.toLong() }) { idx ->
                                val occ = occurrences[idx]
                                CalendarCard(occ, onClick = { onOpenEntry(occ.entryId) })
                            }
                        }
                        if (state.hasMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                    if (state.loadingMore) CircularProgressIndicator()
                                    else Button(onClick = onLoadMore) { Text("Mehr laden") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarCard(occ: CalendarOccurrenceItem, onClick: () -> Unit) {
    val timeText = if (occ.allDay) {
        "Ganztägig"
    } else {
        val start = occ.startLocalIso ?: occ.startUtc
        val end = occ.endLocalIso ?: occ.endUtc
        if (end != null && start != null && formatDate(end) == formatDate(start)) {
            "${formatTime(start)}–${formatTime(end)}"
        } else {
            formatDateTime(start)
        }
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(timeText, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                if (!occ.calendarName.isNullOrBlank()) {
                    Text(" · ${occ.calendarName}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!occ.rrule.isNullOrBlank()) {
                    Text(" · ⟳", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(occ.title ?: "(ohne Titel)", style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold)
            occ.location?.let { loc ->
                val label = listOfNotNull(loc.label, loc.address).joinToString(" · ")
                if (label.isNotBlank()) {
                    Text("📍 $label", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!occ.description.isNullOrBlank()) {
                Text(occ.description, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
