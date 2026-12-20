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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.YearInfo

@Composable
fun YearPickerDialog(
    years: List<YearInfo>,
    selected: Set<Int>,
    loading: Boolean,
    error: String?,
    onApply: (Set<Int>) -> Unit,
    onDismiss: () -> Unit,
    onReload: () -> Unit,
) {
    var chosen by remember { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Jahr filtern") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Ein oder mehrere Jahre auswählen (Mehrfachauswahl).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (loading && years.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
                if (error != null && years.isEmpty()) {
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
                    items(years.sortedByDescending { it.year }, key = { it.year }) { info ->
                        val checked = info.year in chosen
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    chosen = if (checked) chosen - info.year else chosen + info.year
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { now ->
                                    chosen = if (now) chosen + info.year else chosen - info.year
                                },
                            )
                            Text(
                                info.year.toString(),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${info.count} Einträge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                    if (years.isEmpty() && !loading && error == null) {
                        item(key = "empty") {
                            Text(
                                "Keine Jahre verfügbar.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }
                if (chosen.isNotEmpty()) {
                    TextButton(onClick = { chosen = emptySet() }) {
                        Text("Alle Jahre abwählen")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(chosen) }) { Text("Übernehmen") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        },
    )
}
