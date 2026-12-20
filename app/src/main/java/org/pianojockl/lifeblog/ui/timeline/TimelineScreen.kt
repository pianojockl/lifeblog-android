@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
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
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.directionLabel
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatSize
import org.pianojockl.lifeblog.ui.subtypeLabel

private val CHANNELS = listOf(
    null to "Alle",
    "sms" to "SMS",
    "mms" to "MMS",
    "whatsapp" to "WhatsApp",
    "skype" to "Skype",
    "calendar" to "Kalender",
    "media" to "Medien",
    "pcsuite" to "PC Suite",
)

private fun cleanPreview(text: String?): String =
    (text ?: "").replace("<mark>", "").replace("</mark>", "").trim()

@Composable
fun TimelineScreen(
    state: TimelineUiState,
    onQueryChange: (String) -> Unit,
    onChannelChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenContact: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    title: String = "Verlauf",
    onBack: (() -> Unit)? = null,
    onOpenTimelineTab: (() -> Unit)? = null,
    onOpenContactsTab: (() -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                        }
                    }
                },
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
        bottomBar = {
            if (onOpenTimelineTab != null && onOpenContactsTab != null) {
                NavigationBar {
                    NavigationBarItem(
                        selected = true,
                        onClick = onOpenTimelineTab,
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("Verlauf") },
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = onOpenContactsTab,
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text("Kontakte") },
                    )
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                singleLine = true,
                placeholder = { Text("Archiv durchsuchen…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Leeren")
                        }
                    }
                },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CHANNELS) { (value, label) ->
                    FilterChip(
                        selected = state.channel == value,
                        onClick = { onChannelChange(value) },
                        label = { Text(label) },
                    )
                }
            }
            if (state.error != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Fehler: ${state.error}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRefresh) { Text("Erneut") }
                }
            }
            when {
                state.loading && state.items.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.items.isEmpty() && state.error == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Keine Einträge gefunden.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.items, key = { it.id }) { entry ->
                            TimelineItemCard(
                                entry = entry,
                                onClick = { onOpenEntry(entry.id) },
                                onContactClick = entry.contactId?.let { id -> { onOpenContact(id) } },
                            )
                        }
                        if (state.hasMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                                    if (state.loadingMore) {
                                        CircularProgressIndicator()
                                    } else {
                                        Button(onClick = onLoadMore) { Text("Mehr laden") }
                                    }
                                }
                            }
                        } else if (state.items.isNotEmpty()) {
                            item {
                                Text(
                                    "Ende des Verlaufs",
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineItemCard(
    entry: EntrySummary,
    onClick: () -> Unit,
    onContactClick: (() -> Unit)?,
) {
    val preview = cleanPreview(entry.body).ifEmpty {
        cleanPreview(entry.snippet).ifEmpty {
            cleanPreview(entry.title).ifEmpty { cleanPreview(entry.subject).ifEmpty { "(kein Text)" } }
        }
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    channelLabel(entry.channel),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                val st = subtypeLabel(entry.subtype)
                if (st.isNotEmpty() && st != channelLabel(entry.channel)) {
                    Text(" · $st", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    formatDateTime(entry.timestampLocal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val who = entry.contactName ?: entry.threadTitle
                if (!who.isNullOrBlank()) {
                    if (onContactClick != null) {
                        TextButton(
                            onClick = onContactClick,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text(who, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Text(
                            who,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val dir = directionLabel(entry.direction)
                if (dir.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(dir, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                preview,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            val meta = buildList {
                val contentAtts = entry.attachments.filter { it.role == null || it.role == "content" || it.role == "original" || it.role == "vcard_photo" }
                if (contentAtts.isNotEmpty()) {
                    val first = contentAtts.first()
                    add("📎 ${contentAtts.size} · ${subtypeLabel(first.kind)} ${formatSize(first.size)}")
                }
                entry.location?.let { loc ->
                    val label = loc.label ?: loc.address
                    if (!label.isNullOrBlank()) add("📍 $label")
                }
            }
            if (meta.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null,
                        modifier = Modifier.height(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        meta.joinToString("   "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
