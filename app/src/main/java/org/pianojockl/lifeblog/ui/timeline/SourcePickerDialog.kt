@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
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
import org.pianojockl.lifeblog.data.SourceInfo
import org.pianojockl.lifeblog.ui.channelLabel

@Composable
fun SourcePickerDialog(
    sources: List<SourceInfo>,
    loading: Boolean,
    error: String?,
    selectedKey: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(sources, query) {
        val q = query.trim().lowercase()
        val usable = sources.filter { it.recordCount > 0 || it.sourceKey == selectedKey }
        val searched = if (q.isEmpty()) usable else usable.filter {
            listOfNotNull(
                it.title, it.sourceKey, it.channel, channelLabel(it.channel),
                it.sourceKind, it.originalPath,
            ).any { value -> value.lowercase().contains(q) }
        }
        searched.sortedWith(compareBy({ it.channel }, { it.title ?: it.sourceKey }))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Quelle filtern") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Zeigt nur Einträge, die aus der gewählten Quelle stammen. " +
                        "Die Quellenkennung steht in der Liste für die Rückmeldung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    singleLine = true,
                    placeholder = { Text("Quelle, Kanal oder Dateiname suchen…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Leeren")
                            }
                        }
                    },
                )
                if (loading && sources.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                if (error != null && sources.isEmpty()) {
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
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    item(key = "all-sources") {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onSelect(null) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Alle Quellen",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selectedKey == null) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (selectedKey == null) {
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
                    items(filtered, key = { it.id }) { source ->
                        val selected = source.sourceKey == selectedKey
                        val title = source.title?.takeIf { it.isNotBlank() } ?: source.sourceKey
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onSelect(source.sourceKey) }
                                .padding(vertical = 8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        buildString {
                                            append(channelLabel(source.channel))
                                            if (!source.sourceKind.isNullOrBlank()) {
                                                append(" · ${source.sourceKind}")
                                            }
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
                                        modifier = Modifier.size(18.dp).padding(start = 4.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                    if (filtered.isEmpty() && !loading && error == null) {
                        item(key = "empty") {
                            Text(
                                "Keine passende Quelle gefunden.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Schließen") }
        },
    )
}
