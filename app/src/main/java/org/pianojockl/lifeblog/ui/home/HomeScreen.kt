@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.components.EndOfListFooter
import org.pianojockl.lifeblog.ui.components.LifeblogBottomBar
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.timeline.EntryCard

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenContact: (Int) -> Unit,
    onOpenArchive: () -> Unit,
    onOpenPeople: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenThreads: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (AppDestination) -> Unit,
) {
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lifeblog") },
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
        bottomBar = { LifeblogBottomBar(selected = AppDestination.START, onSelect = onSelectTab) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.loading && state.stats == null) {
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                state.error?.let { err ->
                    item(key = "error") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Fehler: $err",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onRefresh) { Text("Erneut") }
                            }
                        }
                    }
                }
                state.stats?.let { st ->
                    item(key = "stats-header") {
                        Text(
                            "Dein Archiv auf einen Blick",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    item(key = "stats-grid-1") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCard("Einträge", st.entriesTotal, Modifier.weight(1f))
                            StatCard("Personen", st.contactsTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-grid-2") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCard("Medien", st.attachmentsTotal, Modifier.weight(1f))
                            StatCard("Quellen", st.sourcesTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-grid-3") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatCard("Import-Batches", st.collectionsTotal, Modifier.weight(1f))
                            StatCard("Chats", st.threadsTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-extra") {
                        Text(
                            buildString {
                                append("${st.entriesWithoutTime} Einträge ohne Datum")
                                append(" · ${st.feedbackTotal} offene Feedback-Einträge")
                                append(" · ${st.recordsTotal} Rohdatensätze")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "quick-header") {
                    Text(
                        "Schnellzugriff",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                item(key = "quick-1") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenArchive, modifier = Modifier.weight(1f)) {
                            Text("Archiv durchsuchen")
                        }
                        OutlinedButton(onClick = onOpenPeople, modifier = Modifier.weight(1f)) {
                            Text("Personen")
                        }
                    }
                }
                item(key = "quick-2") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenCalendar, modifier = Modifier.weight(1f)) {
                            Text("Kalender")
                        }
                        OutlinedButton(onClick = onOpenThreads, modifier = Modifier.weight(1f)) {
                            Text("Chats & Gruppen")
                        }
                    }
                }

                item(key = "recent-header") {
                    Text(
                        "Letzte Einträge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (state.recent.isEmpty() && !state.loading) {
                    item(key = "recent-empty") {
                        Text(
                            "Noch keine Einträge geladen.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.recent, key = { "recent-${it.id}" }) { entry ->
                    EntryCard(
                        entry = entry,
                        onClick = { onOpenEntry(entry.id) },
                        onContactClick = entry.contactId?.let { id -> { onOpenContact(id) } },
                    )
                }
                if (state.recent.isNotEmpty()) {
                    item(key = "recent-footer") { EndOfListFooter("Das waren die neuesten Einträge") }
                }
            }
            VerticalScrollbar(
                listState = listState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                value.toString().reversed().chunked(3).joinToString(".").reversed(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
