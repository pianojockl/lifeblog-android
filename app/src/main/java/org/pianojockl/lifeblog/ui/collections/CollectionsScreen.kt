@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.collections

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.SourceInfo
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.LifeblogErrorState
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatDate

@Composable
fun CollectionsScreen(
    state: CollectionsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenBatch: (String) -> Unit,
    onOpenBatchMedia: (String) -> Unit = {},
) {
    val listState = rememberLazyListState()
    var expanded by remember { mutableStateOf(setOf<String>()) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.collections_title)) },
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
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading && state.collections.isEmpty() -> {
                    LifeblogLoadingState()
                }
                state.error != null && state.collections.isEmpty() -> {
                    LifeblogErrorState(state.error, onRefresh)
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.collections, key = { it.slug }) { col ->
                            val isExpanded = col.slug in expanded
                            val colSources = state.sources.filter { it.collectionSlug == col.slug }
                            CollectionCard(
                                collection = col,
                                sources = colSources,
                                expanded = isExpanded,
                                onToggle = {
                                    expanded = if (isExpanded) expanded - col.slug else expanded + col.slug
                                },
                                onOpenBatch = { onOpenBatch(col.slug) },
                                onOpenMedia = { onOpenBatchMedia(col.slug) },
                            )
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
private fun CollectionCard(
    collection: CollectionInfo,
    sources: List<SourceInfo>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenBatch: () -> Unit,
    onOpenMedia: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        collection.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!collection.description.isNullOrBlank()) {
                        Text(
                            collection.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val span = if (collection.firstUtc != null && collection.lastUtc != null) {
                        " · ${formatDate(collection.firstUtc)} – ${formatDate(collection.lastUtc)}"
                    } else ""
                    val channels = collection.channels.entries.joinToString(", ") {
                        "${channelLabel(it.key)} ${it.value}"
                    }
                    Text(
                        "${collection.sourceCount} Quellen · ${collection.entryCount} Einträge · " +
                            "${collection.recordCount} Datensätze$span" +
                            if (channels.isNotBlank()) "\n$channels" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Einklappen" else "Ausklappen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    HorizontalDivider()
                    if (sources.isEmpty()) {
                        Text(
                            "Keine Quellen in diesem Batch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        sources.forEach { source ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text(
                                    source.displayName ?: source.title ?: source.sourceKey,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    buildString {
                                        append(channelLabel(source.channel))
                                        append(" · ${source.recordCount} Datensätze")
                                        if (!source.status.isNullOrBlank()) append(" · ${source.status}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    source.sourceKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 10.dp),
                    ) {
                        OutlinedButton(onClick = onOpenBatch) {
                            Text("Einträge anzeigen")
                        }
                        OutlinedButton(onClick = onOpenMedia) {
                            Text("Medien anzeigen")
                        }
                    }
                }
            }
        }
    }
}
