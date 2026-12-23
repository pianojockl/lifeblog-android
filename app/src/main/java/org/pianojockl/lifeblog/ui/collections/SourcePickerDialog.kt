@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.collections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.SourceInfo
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.formatSize

@Composable
fun SourcePickerDialog(
    collections: List<CollectionInfo>,
    sources: List<SourceInfo>,
    loading: Boolean,
    error: String?,
    selectedCollectionSlug: String?,
    selectedSourceKey: String?,
    onSelectCollection: (String?) -> Unit,
    onSelectSource: (String?) -> Unit,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    val grouped: List<Pair<CollectionInfo?, List<SourceInfo>>> = remember(
        collections, sources, query, selectedSourceKey,
    ) {
        val q = query.trim().lowercase()
        val usable = sources.filter { it.recordCount > 0 || it.sourceKey == selectedSourceKey }
        fun sourceMatches(s: SourceInfo): Boolean = q.isEmpty() || listOfNotNull(
            s.displayName, s.title, s.sourceKey, s.channel, channelLabel(s.channel),
            s.sourceKind, s.originalPath, s.collectionName,
        ).any { it.lowercase().contains(q) }

        val result = mutableListOf<Pair<CollectionInfo?, List<SourceInfo>>>()
        val knownSlugs = collections.map { it.slug }.toSet()
        for (col in collections) {
            val colSources = usable.filter { it.collectionSlug == col.slug }
            val colMatches = q.isEmpty() || listOfNotNull(
                col.displayName, col.description, col.slug,
            ).any { it.lowercase().contains(q) }
            val matchingSources = if (colMatches) colSources else colSources.filter { sourceMatches(it) }
            if (q.isEmpty() || colMatches || matchingSources.isNotEmpty()) {
                result += col to matchingSources
            }
        }
        val unassigned = usable.filter { it.collectionSlug == null || it.collectionSlug !in knownSlugs }
            .filter { sourceMatches(it) }
        if (unassigned.isNotEmpty()) result += (null as CollectionInfo?) to unassigned
        result
    }

    val listState = rememberLazyListState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Batch oder Quelle filtern") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Ein Batch fasst zusammengehörige Import-Dateien zusammen. " +
                        "Tippe auf einen Batch oder auf eine einzelne Quelle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    singleLine = true,
                    placeholder = { Text("Batch, Quelle, Kanal oder Dateiname suchen…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Leeren")
                            }
                        }
                    },
                )
                if (loading && sources.isEmpty() && collections.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                if (error != null && sources.isEmpty() && collections.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Fehler: $error",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onReload) {
                            Icon(Icons.Default.Refresh, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Text(" Erneut")
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    ) {
                        item(key = "all-sources") {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { onSelectCollection(null) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Alle Batches und Quellen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selectedCollectionSlug == null && selectedSourceKey == null)
                                        FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selectedCollectionSlug == null && selectedSourceKey == null) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Ausgewählt",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                        grouped.forEach { (collection, colSources) ->
                            item(key = "batch-${collection?.slug ?: "unassigned"}") {
                                BatchHeader(
                                    collection = collection,
                                    sourceCount = colSources.size,
                                    selected = collection?.slug != null &&
                                        collection.slug == selectedCollectionSlug,
                                    onClick = { collection?.let { onSelectCollection(it.slug) } },
                                )
                            }
                            if (collection != null && colSources.isEmpty()) {
                                item(key = "batch-empty-${collection.slug}") {
                                    Text(
                                        if (collection.sourceCount == 0) "Keine Quellen importiert"
                                        else "Keine passende Quelle in diesem Batch",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 28.dp, bottom = 6.dp),
                                    )
                                }
                            }
                            items(colSources, key = { "src-${it.id}" }) { source ->
                                SourceRow(
                                    source = source,
                                    selected = source.sourceKey == selectedSourceKey,
                                    onClick = { onSelectSource(source.sourceKey) },
                                )
                            }
                        }
                        if (grouped.isEmpty() && !loading && error == null) {
                            item(key = "empty") {
                                Text(
                                    "Keine passenden Batches oder Quellen gefunden.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 12.dp),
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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Schließen") }
        },
    )
}

@Composable
private fun BatchHeader(
    collection: CollectionInfo?,
    sourceCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val title = collection?.displayName ?: "Ohne Batch"
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = collection != null, onClick = onClick)
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Default.Folder,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp, top = 1.dp).size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (collection != null) {
                val stats = buildString {
                    if (!collection.description.isNullOrBlank()) {
                        append(collection.description)
                        append(" · ")
                    }
                    append("${collection.sourceCount} Quellen")
                    append(" · ${collection.entryCount} Einträge")
                }
                Text(
                    stats,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    "$sourceCount Quellen ohne Batch",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Ausgewählt",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp).size(18.dp),
            )
        }
    }
    HorizontalDivider()
}

@Composable
private fun SourceRow(
    source: SourceInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = source.displayName?.takeIf { it.isNotBlank() }
        ?: source.title?.takeIf { it.isNotBlank() } ?: source.sourceKey
    Column(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 28.dp, top = 7.dp, bottom = 7.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(channelLabel(source.channel))
                        if (!source.sourceKind.isNullOrBlank()) append(" · ${source.sourceKind}")
                        append(" · ${source.recordCount} Datensätze")
                        if (!source.status.isNullOrBlank() && source.status != "imported") {
                            append(" · ${source.status}")
                        }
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
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Ausgewählt",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp).size(18.dp),
                )
            }
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = 28.dp))
}
