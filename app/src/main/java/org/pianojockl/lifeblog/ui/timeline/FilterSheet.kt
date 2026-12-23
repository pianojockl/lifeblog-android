@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.timeline

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.collections.SourcePickerDialog
import org.pianojockl.lifeblog.ui.directionLabel
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal val CHANNELS = listOf(
    null to "Alle",
    "sms" to "SMS",
    "mms" to "MMS",
    "email" to "E-Mail",
    "whatsapp" to "WhatsApp",
    "skype" to "Skype",
    "calendar" to "Kalender",
    "media" to "Medien",
    "pcsuite" to "PC Suite",
)

internal val ENTRY_TYPES = listOf(
    null to "Alle Typen",
    "message" to "Nachrichten",
    "image" to "Bilder",
    "video" to "Videos",
    "call" to "Anrufe",
    "calendar_event" to "Termine",
    "file" to "Dateien",
    "note" to "Notizen",
    "bookmark" to "Lesezeichen",
)

internal val DIRECTIONS = listOf(null to "Alle", "in" to "Eingehend", "out" to "Ausgehend")

internal fun entryTypeLabel(value: String?): String =
    ENTRY_TYPES.firstOrNull { it.first == value }?.second ?: (value ?: "")

@Composable
fun TimelineFilterSheet(
    state: TimelineUiState,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onChannelChange: (String?) -> Unit,
    onDateRangeChange: (String?, String?) -> Unit,
    onEntryTypeChange: (String?) -> Unit,
    onDirectionChange: (String?) -> Unit,
    onHideUndatedChange: (Boolean) -> Unit,
    onSourceChange: (String?) -> Unit,
    onCollectionChange: (String?) -> Unit,
    onReloadSources: () -> Unit,
    onReloadCollections: () -> Unit,
    onYearsChange: (Set<Int>) -> Unit,
    onReloadYears: () -> Unit,
) {
    val context = LocalContext.current
    var showSourceDialog by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }

    val selectedSourceName = remember(state.sources, state.sourceKey) {
        state.sources.firstOrNull { it.sourceKey == state.sourceKey }?.let { src ->
            src.displayName?.takeIf { it.isNotBlank() }
                ?: src.title?.takeIf { it.isNotBlank() } ?: src.sourceKey
        } ?: state.sourceKey
    }
    val selectedCollectionName = remember(state.collections, state.collectionSlug) {
        state.collections.firstOrNull { it.slug == state.collectionSlug }?.displayName
            ?: state.collectionSlug
    }
    val activeFilters = buildList {
        state.channel?.let { add("Kanal: ${channelLabel(it)}" to { onChannelChange(null) }) }
        state.collectionSlug?.let { add("Batch: ${selectedCollectionName ?: it}" to { onCollectionChange(null) }) }
        state.sourceKey?.let { add("Quelle: ${selectedSourceName ?: it}" to { onSourceChange(null) }) }
        if (state.years.isNotEmpty()) {
            add("Jahr: ${state.years.sorted().joinToString(", ")}" to { onYearsChange(emptySet()) })
        }
        state.entryType?.let { add("Typ: ${entryTypeLabel(it)}" to { onEntryTypeChange(null) }) }
        state.direction?.let { add("Richtung: ${directionLabel(it)}" to { onDirectionChange(null) }) }
        state.from?.let { add("Von: $it" to { onDateRangeChange(null, state.to) }) }
        state.to?.let { add("Bis: $it" to { onDateRangeChange(state.from, null) }) }
        if (state.hideUndated) add("Ohne Datum ausgeblendet" to { onHideUndatedChange(false) })
    }
    val activeCount = activeFilters.size + if (state.query.isNotBlank()) 1 else 0

    fun resetAll() {
        onQueryChange("")
        onChannelChange(null)
        onSourceChange(null)
        onCollectionChange(null)
        onYearsChange(emptySet())
        onDateRangeChange(null, null)
        onEntryTypeChange(null)
        onDirectionChange(null)
        onHideUndatedChange(false)
    }

    fun pickDate(initial: String?, onPicked: (String) -> Unit) {
        val zone = ZoneId.systemDefault()
        val base = initial?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.now(zone)
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onPicked(LocalDate.of(year, month + 1, day).toString())
            },
            base.year, base.monthValue - 1, base.dayOfMonth,
        ).show()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Filter",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (activeCount > 0) {
                    TextButton(onClick = { resetAll() }) { Text("Alle zurücksetzen") }
                }
            }
            if (activeFilters.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeFilters.size) { idx ->
                        val (label, remove) = activeFilters[idx]
                        FilterChip(
                            selected = true,
                            onClick = remove,
                            label = { Text("$label ✕") },
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            SectionLabel("Kanal")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CHANNELS) { (value, label) ->
                    FilterChip(
                        selected = state.channel == value,
                        onClick = { onChannelChange(value) },
                        label = { Text(label) },
                    )
                }
            }

            SectionLabel("Zeitraum")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = {
                    pickDate(state.from) { d -> onDateRangeChange(d, state.to) }
                }) { Text("Von: ${state.from ?: "…"}") }
                OutlinedButton(onClick = {
                    pickDate(state.to) { d -> onDateRangeChange(state.from, d) }
                }) { Text("Bis: ${state.to ?: "…"}") }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                OutlinedButton(onClick = { showYearDialog = true }) {
                    Icon(Icons.Default.DateRange, contentDescription = null,
                        modifier = Modifier.height(18.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (state.years.isEmpty()) " Jahre wählen…"
                        else " Jahre: ${state.years.sorted().joinToString(", ")}",
                    )
                }
                if (state.years.isNotEmpty()) {
                    TextButton(onClick = { onYearsChange(emptySet()) }) { Text("Alle Jahre") }
                }
            }

            SectionLabel("Batch / Quelle")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showSourceDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Folder, contentDescription = null,
                        modifier = Modifier.height(18.dp))
                    Text(
                        if (state.collectionSlug == null && state.sourceKey == null) " Batch/Quelle…"
                        else " Batch/Quelle ändern…",
                    )
                }
            }
            if (state.collectionSlug != null || state.sourceKey != null) {
                Text(
                    if (state.collectionSlug != null) "Aktiv: Batch ${selectedCollectionName ?: state.collectionSlug}"
                    else "Aktiv: Quelle ${selectedSourceName ?: state.sourceKey}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            SectionLabel("Eintragstyp")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ENTRY_TYPES) { (value, label) ->
                    FilterChip(
                        selected = state.entryType == value,
                        onClick = { onEntryTypeChange(value) },
                        label = { Text(label) },
                    )
                }
            }

            SectionLabel("Richtung")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DIRECTIONS) { (value, label) ->
                    FilterChip(
                        selected = state.direction == value,
                        onClick = { onDirectionChange(value) },
                        label = { Text(label) },
                    )
                }
            }

            SectionLabel("Datum")
            FilterChip(
                selected = state.hideUndated,
                onClick = { onHideUndatedChange(!state.hideUndated) },
                label = { Text("Elemente ohne Datum ausblenden") },
            )

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            ) { Text("Fertig") }
        }
    }

    if (showSourceDialog) {
        SourcePickerDialog(
            collections = state.collections,
            sources = state.sources,
            loading = state.sourcesLoading || state.collectionsLoading,
            error = state.collectionsError ?: state.sourcesError,
            selectedCollectionSlug = state.collectionSlug,
            selectedSourceKey = state.sourceKey,
            onSelectCollection = { slug ->
                onCollectionChange(slug)
                showSourceDialog = false
            },
            onSelectSource = { key ->
                onSourceChange(key)
                showSourceDialog = false
            },
            onDismiss = { showSourceDialog = false },
            onReload = {
                onReloadSources()
                onReloadCollections()
            },
        )
    }
    if (showYearDialog) {
        YearPickerDialog(
            years = state.availableYears,
            selected = state.years,
            loading = state.yearsLoading,
            error = state.yearsError,
            onApply = { years ->
                onYearsChange(years)
                showYearDialog = false
            },
            onDismiss = { showYearDialog = false },
            onReload = onReloadYears,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}
