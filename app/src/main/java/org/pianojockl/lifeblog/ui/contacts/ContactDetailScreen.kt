@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.contacts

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.ContactDetail
import org.pianojockl.lifeblog.data.ContactIdentifier
import org.pianojockl.lifeblog.data.ContactName
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.CollapsibleSection
import org.pianojockl.lifeblog.ui.components.LifeblogErrorState
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.LifeblogSectionHeader
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatTimeRange
import org.pianojockl.lifeblog.ui.nameKindLabel
import org.pianojockl.lifeblog.ui.schemeLabel

@Composable
fun ContactDetailScreen(
    state: ContactDetailState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenEntries: (Int) -> Unit,
    onOpenContact: (Int) -> Unit = {},
    onSetOverride: (String?) -> Unit,
    onSetNotes: (String?) -> Unit = {},
    onSearchMerge: (String) -> Unit,
    onPreviewMerge: (Int) -> Unit = {},
    onClearMergePreview: () -> Unit = {},
    onMerge: (Int) -> Unit,
    onSplit: (List<Pair<String, String>>, String?) -> Unit,
    onOpenMedia: () -> Unit = {},
    onClearMessage: () -> Unit = {},
) {
    var showOverrideDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.detail?.summary?.displayName ?: stringResource(R.string.contact_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.action_refresh))
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && state.detail == null -> {
                LifeblogLoadingState(Modifier.padding(padding))
            }
            state.error != null && state.detail == null -> {
                LifeblogErrorState(state.error, onRefresh, Modifier.padding(padding))
            }
            else -> {
                val detail = state.detail
                if (detail != null) {
                    ContactDetailContent(
                        detail = detail,
                        state = state,
                        modifier = Modifier.padding(padding),
                        onOpenEntries = onOpenEntries,
                        onEditName = { showOverrideDialog = true },
                        onEditNotes = { showNotesDialog = true },
                        onMergeClick = { showMergeDialog = true },
                        onSplitClick = { showSplitDialog = true },
                        onOpenMedia = onOpenMedia,
                    )
                }
            }
        }
    }

    val detail = state.detail
    if (showOverrideDialog && detail != null) {
        var name by remember { mutableStateOf(detail.summary.displayNameOverride ?: "") }
        AlertDialog(
            onDismissRequest = { showOverrideDialog = false },
            title = { Text("Anzeigename festlegen") },
            text = {
                Column {
                    Text(
                        "Leer lassen, um wieder den jüngsten beobachteten Namen zu verwenden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetOverride(name.trim().ifBlank { null })
                    showOverrideDialog = false
                }) { Text("Speichern") }
            },
            dismissButton = {
                Row {
                    if (detail.summary.displayNameOverride != null) {
                        TextButton(onClick = {
                            onSetOverride(null)
                            showOverrideDialog = false
                        }) { Text("Override entfernen") }
                    }
                    TextButton(onClick = { showOverrideDialog = false }) { Text("Abbrechen") }
                }
            },
        )
    }

    if (showNotesDialog && detail != null) {
        var notes by remember { mutableStateOf(detail.summary.notes ?: "") }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("Notizen zur Person") },
            text = {
                Column {
                    Text(
                        "Freie Notizen (nur lokal auf dem Server gespeichert), z. B. Hinweise zur Zuordnung oder Klärung von Namen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notizen") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetNotes(notes.trim().ifBlank { null })
                    showNotesDialog = false
                }) { Text("Speichern") }
            },
            dismissButton = {
                Row {
                    if (!detail.summary.notes.isNullOrBlank()) {
                        TextButton(onClick = {
                            onSetNotes(null)
                            showNotesDialog = false
                        }) { Text("Leeren") }
                    }
                    TextButton(onClick = { showNotesDialog = false }) { Text("Abbrechen") }
                }
            },
        )
    }

    if (showMergeDialog && detail != null) {
        var query by remember { mutableStateOf("") }
        LaunchedEffect(Unit) { onSearchMerge("") }
        LaunchedEffect(query) {
            delay(300)
            onSearchMerge(query)
        }
        val preview = state.mergePreview
        AlertDialog(
            onDismissRequest = {
                showMergeDialog = false
                onClearMergePreview()
            },
            title = { Text(if (preview == null) "Mit Person zusammenführen" else "Zusammenführen bestätigen") },
            text = {
                Column {
                    if (preview != null) {
                        MergePreviewContent(current = detail, candidate = preview)
                    } else {
                        Text(
                            "Alle Namen, Kontaktdaten und Einträge der ausgewählten Person werden in diese Person übernommen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Person suchen") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        )
                        if (state.mergeLoading || state.mergePreviewLoading) {
                            CircularProgressIndicator(Modifier.padding(8.dp))
                        } else {
                            LazyColumn(Modifier.heightIn(max = 280.dp)) {
                                items(state.mergeCandidates, key = { it.id }) { candidate ->
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .clickable { onPreviewMerge(candidate.id) }
                                            .padding(vertical = 8.dp),
                                    ) {
                                        Text(candidate.displayName ?: "Unbenannt",
                                            fontWeight = FontWeight.SemiBold)
                                        val sub = candidate.identifiers.take(2)
                                            .joinToString(" · ") { it.rawValue ?: it.value }
                                        if (sub.isNotBlank()) {
                                            Text(sub, style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            "Antippen für Vorschau",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (preview != null) {
                    TextButton(
                        enabled = !state.busy,
                        onClick = {
                            onMerge(preview.summary.id)
                            showMergeDialog = false
                        },
                    ) { Text("Zusammenführen") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (preview != null) onClearMergePreview()
                    else showMergeDialog = false
                }) { Text("Abbrechen") }
            },
        )
    }

    if (showSplitDialog && detail != null) {
        val selectable = remember(detail) {
            detail.summary.identifiers.filter { it.scheme != "name" }
        }
        var selected by remember { mutableStateOf(setOf<String>()) }
        var newName by remember { mutableStateOf("") }
        fun key(i: ContactIdentifier) = i.scheme + "|" + i.value
        AlertDialog(
            onDismissRequest = { showSplitDialog = false },
            title = { Text("Kontaktdaten abtrennen") },
            text = {
                Column {
                    Text(
                        "Ausgewählte Kontaktdaten und die dazugehörigen Einträge in eine neue Person verschieben.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Name der neuen Person (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    )
                    LazyColumn(Modifier.heightIn(max = 240.dp)) {
                        items(selectable) { ident ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val k = key(ident)
                                    selected = if (selected.contains(k)) selected - k else selected + k
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = selected.contains(key(ident)), onCheckedChange = {
                                    val k = key(ident)
                                    selected = if (selected.contains(k)) selected - k else selected + k
                                })
                                Column {
                                    Text(ident.rawValue ?: ident.value)
                                    Text(schemeLabel(ident.scheme),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Text(
                        buildString {
                            append("Ausgewählt: ${selected.size} von ${selectable.size}")
                            append(" · bei der ursprünglichen Person verbleiben ${selectable.size - selected.size}")
                            if (selected.size >= selectable.size) {
                                append(" – mindestens eine Kontaktdaten-Zeile muss übrig bleiben.")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected.size >= selectable.size) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selected.isNotEmpty() && selected.size < selectable.size,
                    onClick = {
                        val pairs = selectable.filter { selected.contains(key(it)) }
                            .map { it.scheme to it.value }
                        onSplit(pairs, newName.trim().ifBlank { null })
                        showSplitDialog = false
                    },
                ) { Text("Abtrennen") }
            },
            dismissButton = { TextButton(onClick = { showSplitDialog = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun MergePreviewContent(current: ContactDetail, candidate: ContactDetail) {
    val cur = current.summary
    val other = candidate.summary
    fun identKey(scheme: String, value: String) = scheme + "|" + value
    val curIds = cur.identifiers.filter { it.scheme != "name" }
        .map { identKey(it.scheme, it.value) }.toSet()
    val otherIds = other.identifiers.filter { it.scheme != "name" }
    val common = otherIds.filter { identKey(it.scheme, it.value) in curIds }
    val newIds = otherIds.filter { identKey(it.scheme, it.value) !in curIds }
    val curNames = (listOfNotNull(cur.displayName) + cur.names.map { it.name }).map { it.lowercase() }.toSet()
    val newNames = (listOfNotNull(other.displayName) + other.names.map { it.name })
        .distinctBy { it.lowercase() }.filter { it.lowercase() !in curNames }
    val curEntries = current.entryCounts.values.sum()
    val otherEntries = candidate.entryCounts.values.sum()
    Column {
        Text("Zielperson: ${cur.displayName ?: "Unbenannt"}", fontWeight = FontWeight.SemiBold)
        Text(
            "Wird übernommen: ${other.displayName ?: "Unbenannt"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Text(
            "Einträge: $curEntries + $otherEntries = ${curEntries + otherEntries}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Kontaktdaten: ${common.size} bereits vorhanden, ${newIds.size} neu",
            style = MaterialTheme.typography.bodySmall,
        )
        if (common.isNotEmpty()) {
            Text(
                "Gemeinsam: " + common.take(3).joinToString(" · ") { it.rawValue ?: it.value },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (newIds.isNotEmpty()) {
            Text(
                "Neu: " + newIds.take(3).joinToString(" · ") { it.rawValue ?: it.value },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "Namen: ${newNames.size} zusätzlich" +
                if (newNames.isNotEmpty()) " (${newNames.take(3).joinToString(", ")})" else "",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            "Die Zusammenführung wird im Merge-Protokoll gespeichert. Bitte prüfe, ob beide Personen wirklich dieselbe Person sind.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    LifeblogSectionHeader(text, Modifier.padding(top = 10.dp))
}

@Composable
private fun ContactDetailContent(
    detail: ContactDetail,
    state: ContactDetailState,
    modifier: Modifier,
    onOpenEntries: (Int) -> Unit,
    onEditName: () -> Unit,
    onEditNotes: () -> Unit,
    onMergeClick: () -> Unit,
    onSplitClick: () -> Unit,
    onOpenMedia: () -> Unit = {},
) {
    val s = detail.summary
    val listState = rememberLazyListState()
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        s.displayName ?: "Unbenannt",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (s.displayNameOverride != null) {
                        Text(
                            "Manueller Anzeigename (Override)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (s.aliases.isNotEmpty()) {
                        Text(
                            "Bekannt als: " + s.aliases.take(5).joinToString(" · ") { it.name },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    if (!s.notes.isNullOrBlank()) {
                        Text(s.notes, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onEditName, enabled = !state.busy) { Text("Name") }
                            OutlinedButton(onClick = onEditNotes, enabled = !state.busy) { Text("Notizen") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onMergeClick, enabled = !state.busy) { Text("Zusammenführen") }
                            if (s.identifiers.count { it.scheme != "name" } > 1) {
                                OutlinedButton(onClick = onSplitClick, enabled = !state.busy) { Text("Aufteilen") }
                            }
                        }
                    }
                    if (state.message != null) {
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.message.startsWith("Fehler")) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    val total = detail.entryCounts.values.sum()
                    if (total > 0) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            detail.entryCounts.forEach { (channel, count) ->
                                AssistChip(
                                    onClick = { onOpenEntries(s.id) },
                                    label = { Text("${channelLabel(channel)} $count") },
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            OutlinedButton(onClick = onOpenMedia) {
                                Text(stringResource(R.string.contact_media_button))
                            }
                            OutlinedButton(onClick = { onOpenEntries(s.id) }) {
                                Text("Alle Einträge anzeigen")
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.contact_names_history)) }
        if (s.names.isEmpty()) {
            item { Text("Keine Namensbeobachtungen gespeichert.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(s.names.size) { idx ->
                val n = s.names[idx]
                NameRow(n, isCurrent = n.name.equals(s.displayName, ignoreCase = true))
            }
        }

        item { SectionTitle(stringResource(R.string.contact_contact_data)) }
        val selectableIdents = s.identifiers.filter { it.scheme != "name" }
        if (selectableIdents.isEmpty()) {
            item { Text("Keine Kontaktdaten gespeichert.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            val grouped = selectableIdents.groupBy { it.scheme }
            val orderedSchemes = listOf("phone", "email", "skype", "jid") + grouped.keys.filter {
                it !in listOf("phone", "email", "skype", "jid")
            }
            orderedSchemes.filter { grouped.containsKey(it) }.forEach { scheme ->
                item {
                    Text(
                        schemeLabel(scheme),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                val schemeItems = grouped[scheme].orEmpty()
                items(schemeItems.size) { idx ->
                    IdentifierRow(schemeItems[idx])
                }
            }
        }

        if (detail.threads.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.contact_threads)) }
            items(detail.threads.size) { idx ->
                val t = detail.threads[idx]
                Text(
                    buildString {
                        append("${channelLabel(t.channel)}: ")
                        append(t.title ?: t.id.toString())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }

        if (detail.nameObservations.isNotEmpty() || detail.identifierObservations.isNotEmpty()) {
            item {
                CollapsibleSection(
                    title = stringResource(R.string.contact_observations),
                    badge = "${detail.nameObservations.size + detail.identifierObservations.size}",
                    initiallyExpanded = false,
                ) {
                    Column {
                        detail.nameObservations.take(20).forEach { o ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(
                                    formatDateTime(o.observedAtUtc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(130.dp),
                                )
                                Text(
                                    "${o.name} (${nameKindLabel(o.kind)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        detail.identifierObservations.take(20).forEach { o ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(
                                    formatDateTime(o.observedAtUtc),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(130.dp),
                                )
                                Text(
                                    "${o.rawValue ?: o.value} (${schemeLabel(o.scheme)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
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

@Composable
private fun NameRow(n: ContactName, isCurrent: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                n.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            if (isCurrent) {
                Text("aktuell", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            "${nameKindLabel(n.kind)} · ${formatTimeRange(n.firstSeenUtc, n.lastSeenUtc)} · ${n.observationCount}×",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun IdentifierRow(i: ContactIdentifier) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(
            i.rawValue ?: i.value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (i.isPrimary) FontWeight.SemiBold else FontWeight.Normal,
        )
        Text(
            buildString {
                if (!i.label.isNullOrBlank()) append("${i.label} · ")
                append(formatTimeRange(i.firstSeenUtc, i.lastSeenUtc))
                if (i.observationCount > 0) append(" · ${i.observationCount}×")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
    }
}
