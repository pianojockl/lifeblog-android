@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.FeedbackItem
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.timeline.EntryCard

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectKind: (String) -> Unit,
    onSetFeedbackStatus: (FeedbackItem, String) -> Unit,
    onOpenEntry: (Int, List<Int>) -> Unit,
    onOpenContact: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val summary = state.summary
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Prüfmodus & Feedback") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(REVIEW_KINDS) { kind ->
                    val count = when (kind.key) {
                        "feedback" -> summary?.feedbackOpen ?: 0
                        "missing_media" -> summary?.missingMedia ?: 0
                        "undated" -> summary?.undated ?: 0
                        "empty" -> summary?.emptyMessages ?: 0
                        else -> 0
                    }
                    FilterChip(
                        selected = state.kind == kind.key,
                        onClick = { onSelectKind(kind.key) },
                        label = { Text("${kind.label} ($count)") },
                    )
                }
            }
            state.message?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.startsWith("Fehler")) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                )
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
                state.loading && state.feedbackItems.isEmpty() && state.entries.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 6.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.kind == "feedback") {
                                if (state.feedbackItems.isEmpty() && !state.loading) {
                                    item(key = "empty") {
                                        Text("Kein Feedback vorhanden – sehr gut!",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp))
                                    }
                                }
                                items(state.feedbackItems, key = { "fb-${it.id}" }) { item ->
                                    FeedbackCard(
                                        item = item,
                                        busy = state.busyEntryId == item.entryId,
                                        onStatus = { status -> onSetFeedbackStatus(item, status) },
                                        onOpen = {
                                            onOpenEntry(item.entryId,
                                                state.feedbackItems.map { it.entryId }.distinct())
                                        },
                                    )
                                }
                            } else {
                                if (state.entries.isEmpty() && !state.loading) {
                                    item(key = "empty") {
                                        Text("Keine Einträge in dieser Kategorie.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp))
                                    }
                                }
                                items(state.entries, key = { "rev-${it.id}" }) { entry ->
                                    EntryCard(
                                        entry = entry,
                                        onClick = {
                                            onOpenEntry(entry.id, state.entries.map { it.id })
                                        },
                                        onContactClick = entry.contactId?.let { id -> { onOpenContact(id) } },
                                    )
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
        }
    }
}

@Composable
private fun FeedbackCard(
    item: FeedbackItem,
    busy: Boolean,
    onStatus: (String) -> Unit,
    onOpen: () -> Unit,
) {
    val statusLabel = when (item.status) {
        "done" -> "Erledigt"
        "in_progress" -> "In Arbeit"
        else -> "Offen"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.status == "done") MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (!item.category.isNullOrBlank()) {
                    Text(
                        " · ${item.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    " · ${formatDateTime(item.timestampUtc)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                item.body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            val context = buildList {
                item.channel?.let { add(channelLabel(it)) }
                item.contactName?.let { add(it) }
                item.threadTitle?.let { add("Gruppe/Chat: $it") }
            }.joinToString(" · ")
            if (context.isNotBlank()) {
                Text(
                    context,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (!item.entryBody.isNullOrBlank()) {
                Text(
                    "„${item.entryBody.replace('\n', ' ').take(160)}“",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (item.sourceLabels.isNotEmpty()) {
                Text(
                    "Quelle: " + item.sourceLabels.take(2).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onOpen, enabled = !busy) { Text("Eintrag öffnen") }
                if (item.status != "done") {
                    TextButton(onClick = { onStatus("done") }, enabled = !busy) {
                        Text("Als erledigt markieren")
                    }
                } else {
                    TextButton(onClick = { onStatus("open") }, enabled = !busy) {
                        Text("Wieder öffnen")
                    }
                }
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}
