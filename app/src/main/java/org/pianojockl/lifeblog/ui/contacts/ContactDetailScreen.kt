@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.ContactDetail
import org.pianojockl.lifeblog.data.ContactIdentifier
import org.pianojockl.lifeblog.data.ContactName
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.formatDate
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
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.detail?.summary?.displayName ?: "Person") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.History, contentDescription = "Aktualisieren")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && state.detail == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null && state.detail == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Fehler: ${state.error}", color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRefresh) { Text("Erneut") }
                    }
                }
            }
            else -> {
                val detail = state.detail
                if (detail != null) {
                    ContactDetailContent(detail, Modifier.padding(padding), onOpenEntries)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun ContactDetailContent(detail: ContactDetail, modifier: Modifier, onOpenEntries: (Int) -> Unit) {
    val s = detail.summary
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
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
                    detail.entryCounts.entries.firstOrNull()?.let { entries ->
                        val total = detail.entryCounts.values.sum()
                        if (total > 0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 10.dp),
                            ) {
                                detail.entryCounts.forEach { (channel, count) ->
                                    AssistChip(
                                        onClick = { onOpenEntries(s.id) },
                                        label = { Text("${channelLabel(channel)} $count") },
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onOpenEntries(s.id) },
                                modifier = Modifier.padding(top = 6.dp),
                            ) { Text("Alle Einträge anzeigen") }
                        }
                    }
                }
            }
        }

        item { SectionTitle("Namen im Lauf der Zeit") }
        if (s.names.isEmpty()) {
            item { Text("Keine Namensbeobachtungen gespeichert.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(s.names.size) { idx ->
                val n = s.names[idx]
                NameRow(n, isCurrent = n.name.equals(s.displayName, ignoreCase = true))
            }
        }

        item { SectionTitle("Kontaktdaten") }
        if (s.identifiers.isEmpty()) {
            item { Text("Keine Kontaktdaten gespeichert.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            val grouped = s.identifiers.groupBy { it.scheme }
            val orderedSchemes = listOf("phone", "email", "skype", "jid") + grouped.keys.filter {
                it !in listOf("phone", "email", "skype", "jid", "name")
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
            item { SectionTitle("Chats & Gruppen") }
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
            item { SectionTitle("Beobachtete Änderungen") }
            val nameObs = detail.nameObservations.take(15)
            items(nameObs.size) { idx ->
                val o = nameObs[idx]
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
            val identObs = detail.identifierObservations.take(15)
            items(identObs.size) { idx ->
                val o = identObs[idx]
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
