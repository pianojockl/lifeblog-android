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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.components.EndOfListFooter
import org.pianojockl.lifeblog.ui.components.LifeblogInlineError
import org.pianojockl.lifeblog.ui.components.LifeblogSectionHeader
import org.pianojockl.lifeblog.ui.components.LifeblogStatCard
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
    onOpenReview: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onSelectTab: (AppDestination) -> Unit,
) {
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.action_settings))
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
                    item(key = "error") { LifeblogInlineError(err, onRefresh) }
                }
                state.stats?.let { st ->
                    item(key = "stats-header") {
                        LifeblogSectionHeader(stringResource(R.string.home_overview))
                    }
                    item(key = "stats-grid-1") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LifeblogStatCard("Einträge", st.entriesTotal, Modifier.weight(1f))
                            LifeblogStatCard("Personen", st.contactsTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-grid-2") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LifeblogStatCard("Medien", st.attachmentsTotal, Modifier.weight(1f))
                            LifeblogStatCard("Quellen", st.sourcesTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-grid-3") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LifeblogStatCard("Import-Batches", st.collectionsTotal, Modifier.weight(1f))
                            LifeblogStatCard("Chats", st.threadsTotal, Modifier.weight(1f))
                        }
                    }
                    item(key = "stats-extra") {
                        Text(
                            "${st.entriesWithoutTime} Einträge ohne Datum · " +
                                "${st.recordsTotal} Rohdatensätze",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                state.review?.let { rv ->
                    val openIssues = rv.feedbackOpen + rv.missingMedia + rv.undated +
                        rv.emptyMessages + rv.fuzzyGroups + rv.contactsNameless
                    if (openIssues > 0) {
                        item(key = "review-card") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                ),
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        "Prüfmodus – offene Punkte",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "${rv.feedbackOpen} Feedback · ${rv.missingMedia} fehlende Medien · " +
                                            "${rv.undated} ohne Datum · ${rv.emptyMessages} leer · " +
                                            "${rv.fuzzyGroups} Dubletten · ${rv.contactsNameless} Personen-Verdacht",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 3.dp),
                                    )
                                    Button(
                                        onClick = onOpenReview,
                                        modifier = Modifier.padding(top = 8.dp),
                                    ) {
                                        Icon(Icons.Default.RateReview, contentDescription = null,
                                            modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Prüfmodus öffnen")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "quick-header") {
                    LifeblogSectionHeader(stringResource(R.string.home_quick_access))
                }
                item(key = "quick-1") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickButton(
                            text = stringResource(R.string.home_archive_button),
                            icon = Icons.Default.List,
                            onClick = onOpenArchive,
                            modifier = Modifier.weight(1f),
                        )
                        QuickButton(
                            text = stringResource(R.string.home_people_button),
                            icon = Icons.Default.Person,
                            onClick = onOpenPeople,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "quick-2") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickButton(
                            text = stringResource(R.string.home_calendar_button),
                            icon = Icons.Default.DateRange,
                            onClick = onOpenCalendar,
                            modifier = Modifier.weight(1f),
                        )
                        QuickButton(
                            text = stringResource(R.string.home_threads_button),
                            icon = Icons.Default.Chat,
                            onClick = onOpenThreads,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "quick-3") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickButton(
                            text = stringResource(R.string.home_review_button),
                            icon = Icons.Default.RateReview,
                            onClick = onOpenReview,
                            modifier = Modifier.weight(1f),
                        )
                        QuickButton(
                            text = stringResource(R.string.home_collections_button),
                            icon = Icons.Default.Folder,
                            onClick = onOpenCollections,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "recent-header") {
                    LifeblogSectionHeader(stringResource(R.string.home_recent))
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
                    item(key = "recent-footer") {
                        EndOfListFooter("Das waren die neuesten Einträge")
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

@Composable
private fun QuickButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(8.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, maxLines = 2, style = MaterialTheme.typography.labelMedium)
    }
}
