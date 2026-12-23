@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.review

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.ContactSummary
import org.pianojockl.lifeblog.data.DuplicateGroup
import org.pianojockl.lifeblog.data.FeedbackItem
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.LifeblogInlineError
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.schemeLabel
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
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_refresh))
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
                        "fuzzy" -> summary?.fuzzyGroups ?: 0
                        "contacts" -> summary?.contactsNameless ?: 0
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
                LifeblogInlineError(state.error, onRefresh, Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            when {
                state.loading && state.feedbackItems.isEmpty() && state.entries.isEmpty() &&
                    state.duplicateGroups.isEmpty() && state.contacts.isEmpty() -> {
                    LifeblogLoadingState()
                }
                else -> {
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 6.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when (state.kind) {
                                "feedback" -> {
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
                                }
                                "fuzzy" -> {
                                    if (state.duplicateGroups.isEmpty() && !state.loading) {
                                        item(key = "empty") {
                                            Text("Keine Fuzzy-Dubletten gefunden.",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(12.dp))
                                        }
                                    }
                                    items(state.duplicateGroups.size, key = { "dup-$it" }) { idx ->
                                        val group = state.duplicateGroups[idx]
                                        DuplicateGroupCard(
                                            group = group,
                                            onOpenEntry = { id ->
                                                onOpenEntry(id, group.members.map { it.id })
                                            },
                                        )
                                    }
                                }
                                "contacts" -> {
                                    if (state.contacts.isEmpty() && !state.loading) {
                                        item(key = "empty") {
                                            Text("Keine verdächtigen Kontakte gefunden.",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(12.dp))
                                        }
                                    }
                                    items(state.contacts, key = { "revc-${it.id}" }) { contact ->
                                        ContactSuspectCard(
                                            contact = contact,
                                            onClick = { onOpenContact(contact.id) },
                                        )
                                    }
                                }
                                else -> {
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


@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    onOpenEntry: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Mögliche Dublette · ${group.members.size} Einträge",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                group.bodyNorm?.take(160) ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            group.members.forEach { m ->
                Column(
                    Modifier.fillMaxWidth().clickable { onOpenEntry(m.id) }.padding(vertical = 4.dp),
                ) {
                    Text(
                        "${channelLabel(m.channel ?: "")} · ${m.subtype ?: ""} · ${formatDateTime(m.timestampUtc)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (!m.body.isNullOrBlank()) {
                        Text(
                            m.body.replace('\n', ' ').take(180),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val src = listOfNotNull(m.collectionName, m.sourceDisplayName, m.sourceKey)
                        .distinct().joinToString(" · ")
                    if (src.isNotBlank()) {
                        Text(
                            src,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun ContactSuspectCard(
    contact: ContactSummary,
    onClick: () -> Unit,
) {
    val reasonLabel = when (contact.suspectReason) {
        "phone_only" -> "Nur Telefonnummer, kein Name"
        "broadcast" -> "Broadcast-/Status-Kontakt"
        "raw_jid" -> "Rohe JID ohne Namen"
        "no_name" -> "Ohne Namen"
        else -> "Prüfenswert"
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                contact.displayName ?: "Unbenannt",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                reasonLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            val ids = contact.identifiers.filter { it.scheme != "name" }.take(4)
                .joinToString(" · ") { "${schemeLabel(it.scheme)}: ${it.rawValue ?: it.value}" }
            if (ids.isNotBlank()) {
                Text(
                    ids,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            if (contact.aliases.isNotEmpty()) {
                Text(
                    "Aliasse: " + contact.aliases.take(3).joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Antippen zum Prüfen, Bearbeiten oder Zusammenführen",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
