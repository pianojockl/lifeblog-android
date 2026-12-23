@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.threads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.data.ThreadDetail
import org.pianojockl.lifeblog.data.ThreadSummary
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.EndOfListFooter
import org.pianojockl.lifeblog.ui.components.InfiniteScrollHandler
import org.pianojockl.lifeblog.ui.components.LifeblogEmptyState
import org.pianojockl.lifeblog.ui.components.LifeblogErrorState
import org.pianojockl.lifeblog.ui.components.LifeblogInlineError
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.LoadingMoreFooter
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.timeline.EntryCard

@Composable
fun ThreadsScreen(
    state: ThreadsUiState,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenThread: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.threads_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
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
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.threads_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Leeren")
                        }
                    }
                },
            )
            if (state.error != null) {
                LifeblogInlineError(state.error, onRefresh,
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
            when {
                state.loading && state.items.isEmpty() -> {
                    LifeblogLoadingState()
                }
                state.items.isEmpty() && state.error == null -> {
                    LifeblogEmptyState(stringResource(R.string.threads_empty))
                }
                else -> {
                    InfiniteScrollHandler(
                        listState = listState,
                        enabled = state.hasMore && !state.loading && !state.loadingMore,
                        onLoadMore = onLoadMore,
                    )
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.items, key = { it.id }) { thread ->
                                ThreadCard(thread = thread, onClick = { onOpenThread(thread.id) })
                            }
                            if (state.hasMore) {
                                item(key = "loading-more") { LoadingMoreFooter(loading = true) }
                            } else if (state.items.isNotEmpty()) {
                                item(key = "end-of-list") { EndOfListFooter(stringResource(R.string.threads_end)) }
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
private fun ThreadCard(thread: ThreadSummary, onClick: () -> Unit) {
    val title = thread.title?.takeIf { it.isNotBlank() } ?: thread.externalId ?: "Chat"
    val names = thread.participants.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }
        .distinct().take(4)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(channelLabel(thread.channel), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                if (!thread.kind.isNullOrBlank()) {
                    Text(" · ${thread.kind}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(" · ${thread.entryCount} Einträge", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (names.isNotEmpty()) {
                Text(names.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!thread.lastTimestampUtc.isNullOrBlank()) {
                Text(formatDateTime(thread.lastTimestampUtc), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun ThreadDetailScreen(
    state: ThreadDetailState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenContact: (Int) -> Unit,
) {
    val thread = state.thread
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        thread?.title?.takeIf { it.isNotBlank() } ?: thread?.externalId ?: "Chat",
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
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
        when {
            state.loading && thread == null -> {
                LifeblogLoadingState(Modifier.padding(padding))
            }
            state.error != null && thread == null && state.items.isEmpty() -> {
                LifeblogErrorState(state.error, onRefresh, Modifier.padding(padding))
            }
            else -> {
                InfiniteScrollHandler(
                    listState = listState,
                    enabled = state.hasMore && !state.loading && !state.loadingMore,
                    onLoadMore = onLoadMore,
                )
                Box(Modifier.fillMaxSize().padding(padding)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        thread?.let { t ->
                            item(key = "thread-header") {
                                ThreadHeader(t)
                            }
                        }
                        items(state.items, key = { it.id }) { entry ->
                            EntryCard(
                                entry = entry,
                                onClick = { onOpenEntry(entry.id) },
                                onContactClick = entry.contactId?.let { id -> { onOpenContact(id) } },
                            )
                        }
                        if (state.hasMore) {
                            item(key = "loading-more") { LoadingMoreFooter(loading = true) }
                        } else if (state.items.isNotEmpty()) {
                            item(key = "end-of-list") { EndOfListFooter(stringResource(R.string.thread_end)) }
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

@Composable
private fun ThreadHeader(t: ThreadDetail) {
    val names = t.participants.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }.distinct()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "${channelLabel(t.channel)}${if (!t.kind.isNullOrBlank()) " · ${t.kind}" else ""}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (names.isNotEmpty()) {
                Text("Teilnehmer: " + names.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp))
            }
            val total = t.entryCounts.values.sum()
            if (total > 0) {
                Text("$total Einträge", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}
