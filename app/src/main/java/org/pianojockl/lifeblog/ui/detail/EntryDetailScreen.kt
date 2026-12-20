@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.LifeblogApp
import org.pianojockl.lifeblog.data.Attachment
import org.pianojockl.lifeblog.data.EntryDetail
import org.pianojockl.lifeblog.data.shareAttachment
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.InlineAudioPlayer
import org.pianojockl.lifeblog.ui.components.InlineVideoPlayer
import org.pianojockl.lifeblog.ui.components.RemoteImage
import org.pianojockl.lifeblog.ui.directionLabel
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatSize
import org.pianojockl.lifeblog.ui.schemeLabel
import org.pianojockl.lifeblog.ui.subtypeLabel
import android.widget.Toast
import kotlinx.coroutines.launch

@Composable
fun EntryDetailScreen(
    state: EntryDetailState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenContact: (Int) -> Unit,
    onSaveFeedback: (String) -> Unit = {},
    onDeleteFeedback: () -> Unit = {},
    onClearFeedbackMessage: () -> Unit = {},
) {
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Eintrag") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        onClearFeedbackMessage()
                        showFeedbackDialog = true
                    }) {
                        Icon(Icons.Default.Feedback, contentDescription = "Feedback geben")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && state.detail == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null && state.detail == null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Fehler: ${state.error}", color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRefresh) { Text("Erneut") }
                    }
                }
            }
            else -> {
                state.detail?.let {
                    EntryDetailContent(
                        detail = it,
                        state = state,
                        modifier = Modifier.padding(padding),
                        onOpenContact = onOpenContact,
                        onOpenFeedback = {
                            onClearFeedbackMessage()
                            showFeedbackDialog = true
                        },
                        onDeleteRequest = { showDeleteConfirm = true },
                    )
                }
            }
        }
    }

    val detail = state.detail
    if (showFeedbackDialog && detail != null) {
        val existing = detail.feedback
        var text by remember(existing?.body) { mutableStateOf(existing?.body ?: "") }
        AlertDialog(
            onDismissRequest = { if (!state.feedbackSaving) showFeedbackDialog = false },
            title = { Text(if (existing == null) "Feedback geben" else "Feedback bearbeiten") },
            text = {
                Column {
                    Text(
                        "Dein Feedback wird auf dem Server gespeichert und kann später gemeinsam ausgewertet werden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        enabled = !state.feedbackSaving,
                        minLines = 4,
                        maxLines = 8,
                        placeholder = {
                            Text("Was soll an diesem Eintrag geändert werden? (z. B. Kanal, Zuordnung, Text, Datum, Quelle …)")
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveFeedback(text.trim())
                        showFeedbackDialog = false
                    },
                    enabled = text.isNotBlank() && !state.feedbackSaving,
                ) { Text("Speichern") }
            },
            dismissButton = {
                Row {
                    if (existing != null) {
                        TextButton(
                            onClick = {
                                showFeedbackDialog = false
                                showDeleteConfirm = true
                            },
                            enabled = !state.feedbackSaving,
                        ) { Text("Löschen") }
                    }
                    TextButton(
                        onClick = { showFeedbackDialog = false },
                        enabled = !state.feedbackSaving,
                    ) { Text("Abbrechen") }
                }
            },
        )
    }

    if (showDeleteConfirm && detail != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Feedback löschen?") },
            text = { Text("Das gespeicherte Feedback zu diesem Eintrag wird entfernt.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteFeedback()
                }) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Abbrechen") }
            },
        )
    }
}

@Composable
private fun DetailSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
    )
}

@Composable
private fun EntryDetailContent(
    detail: EntryDetail,
    state: EntryDetailState,
    modifier: Modifier,
    onOpenContact: (Int) -> Unit,
    onOpenFeedback: () -> Unit,
    onDeleteRequest: () -> Unit,
) {
    val e = detail.summary
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "${channelLabel(e.channel)} · ${subtypeLabel(e.subtype).ifBlank { e.entryType }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        formatDateTime(e.timestampLocal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        "UTC: ${e.timestampUtc ?: "unbekannt"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val dir = directionLabel(e.direction)
                    if (dir.isNotBlank()) {
                        Text(dir, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (e.timestampPrecision != null && e.timestampPrecision != "exact") {
                        Text(
                            "Zeitgenauigkeit: ${e.timestampPrecision} (${e.timestampSource ?: ""})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (e.contactName != null || e.threadTitle != null) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (e.contactId != null && e.contactName != null) {
                                TextButton(onClick = { onOpenContact(e.contactId) }) {
                                    Text(e.contactName)
                                }
                            } else if (e.contactName != null) {
                                Text(e.contactName, fontWeight = FontWeight.SemiBold)
                            }
                            if (e.threadTitle != null) {
                                Text(
                                    " · ${e.threadTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { DetailSection("Feedback") }
        item {
            val fb = detail.feedback
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(14.dp)) {
                    if (fb != null) {
                        Text(fb.body, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Gespeichert: ${formatDateTime(fb.updatedAtUtc ?: fb.createdAtUtc)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            OutlinedButton(onClick = onOpenFeedback, enabled = !state.feedbackSaving) {
                                Icon(Icons.Default.Edit, contentDescription = null,
                                    modifier = Modifier.size(18.dp))
                                Text(" Bearbeiten")
                            }
                            TextButton(onClick = onDeleteRequest, enabled = !state.feedbackSaving) {
                                Text("Löschen")
                            }
                        }
                    } else {
                        Text(
                            "Noch kein Feedback zu diesem Eintrag.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onOpenFeedback,
                            enabled = !state.feedbackSaving,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Icon(Icons.Default.Feedback, contentDescription = null,
                                modifier = Modifier.size(18.dp))
                            Text(" Feedback geben")
                        }
                    }
                    if (state.feedbackSaving) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                " Speichert…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    state.feedbackMessage?.let { msg ->
                        Text(
                            msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.startsWith("Fehler")) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }

        val text = e.body ?: e.title ?: e.subject
        if (!text.isNullOrBlank()) {
            item { DetailSection("Inhalt") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        if (!e.title.isNullOrBlank() && e.title != text) {
                            Text(e.title, style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                        }
                        if (!e.subject.isNullOrBlank() && e.subject != e.title) {
                            Text("Betreff: ${e.subject}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(text, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }

        if (detail.participants.isNotEmpty()) {
            item { DetailSection("Beteiligte") }
            item {
                Column {
                    detail.participants.forEach { p ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            Text(
                                p.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            val label = p.name ?: p.rawIdentifier ?: "unbekannt"
                            if (p.contactId != null) {
                                TextButton(onClick = { onOpenContact(p.contactId) }) { Text(label) }
                            } else {
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }

        val thumbnails = e.attachments.filter { it.role == "thumbnail" }
        val contentAtts = e.attachments.filter {
            it.role == null || it.role == "content" || it.role == "original" || it.role == "vcard_photo"
        }
        if (contentAtts.isNotEmpty()) {
            item { DetailSection("Anhänge (${contentAtts.size})") }
            items(contentAtts.size) { idx ->
                AttachmentRow(attachment = contentAtts[idx], thumbnails = thumbnails)
            }
        }

        if (detail.locations.isNotEmpty()) {
            item { DetailSection("Orte") }
            items(detail.locations.size) { idx ->
                val loc = detail.locations[idx]
                Column(Modifier.padding(vertical = 3.dp)) {
                    val name = listOfNotNull(loc.label, loc.address).joinToString(" · ")
                    if (name.isNotBlank()) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                    }
                    val coords = if (loc.latitude != null && loc.longitude != null) {
                        String.format(java.util.Locale.GERMAN, "%.5f, %.5f", loc.latitude, loc.longitude)
                    } else null
                    val kindText = loc.kind?.let { " (${it})" } ?: ""
                    Text(
                        (listOfNotNull(coords).joinToString(" · ").ifBlank { "Ort" }) + kindText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        detail.calendar?.let { cal ->
            item { DetailSection("Kalender") }
            item {
                Column {
                    if (!cal.uid.isNullOrBlank()) Text("UID: ${cal.uid}", style = MaterialTheme.typography.labelSmall)
                    if (!cal.rrule.isNullOrBlank()) Text("Wiederholung: ${cal.rrule}", style = MaterialTheme.typography.bodySmall)
                    if (cal.allDay) Text("Ganztägig", style = MaterialTheme.typography.bodySmall)
                    if (!cal.organizer.isNullOrBlank()) Text("Organisator: ${cal.organizer}", style = MaterialTheme.typography.bodySmall)
                    if (cal.occurrences.isNotEmpty()) {
                        Text(
                            "${cal.occurrences.size} Vorkommen" + if (cal.occurrences.size == 1) ": ${formatDateTime(cal.occurrences.first().startUtc)}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }

        if (detail.keywords.isNotEmpty()) {
            item { DetailSection("Schlagwörter") }
            item {
                Text(
                    detail.keywords.take(30).joinToString(" · ") { it.keyword },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (detail.sources.isNotEmpty()) {
            item { DetailSection("Herkunft / Quellen (${detail.sources.size})") }
            items(detail.sources.size) { idx ->
                val s = detail.sources[idx]
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        s.sourceKey ?: s.sourceKind ?: "unbekannte Quelle",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        buildString {
                            append(s.role ?: "")
                            if (!s.locator.isNullOrBlank()) append(" · ${s.locator}")
                            if (!s.matchMethod.isNullOrBlank()) append(" · Match: ${s.matchMethod}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!s.originalPath.isNullOrBlank()) {
                        Text(
                            "Original: ${s.originalPath}" + (s.archivedPath?.let { " → $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}


@Composable
private fun AttachmentRow(attachment: Attachment, thumbnails: List<Attachment>) {
    val context = LocalContext.current
    val container = (context.applicationContext as LifeblogApp).container
    val scope = rememberCoroutineScope()
    var sharing by remember(attachment.sha256) { mutableStateOf(false) }
    val a = attachment
    val url = a.url
    val mime = a.mimeType?.lowercase().orEmpty()
    val isImage = a.kind == "image" || mime.startsWith("image/")
    val isVideo = a.kind == "video" || mime.startsWith("video/")
    val isAudio = a.kind == "audio" || mime.startsWith("audio/")
    val thumbUrl = thumbnails.firstOrNull { it.sha256 == a.sha256 }?.url
        ?: thumbnails.firstOrNull()?.url

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        when {
            isImage && url != null -> {
                RemoteImage(
                    path = url,
                    modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(12.dp)),
                    contentDescription = a.filename ?: "Bild",
                    contentScale = ContentScale.Fit,
                )
            }
            isVideo && url != null -> {
                InlineVideoPlayer(
                    path = url,
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                )
                Text(
                    "Tippen zum Abspielen und für die Steuerung",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            isAudio && url != null -> {
                InlineAudioPlayer(path = url)
            }
            thumbUrl != null -> {
                RemoteImage(
                    path = thumbUrl,
                    modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
                    contentDescription = a.filename ?: "Vorschau",
                    contentScale = ContentScale.Fit,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    a.filename ?: "${subtypeLabel(a.kind)} ${a.sha256.take(12)}…",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    buildString {
                        append(subtypeLabel(a.kind))
                        if (!a.mimeType.isNullOrBlank()) append(" · ${a.mimeType}")
                        val size = formatSize(a.size)
                        if (size.isNotBlank()) append(" · $size")
                        if (a.width != null && a.height != null) append(" · ${a.width}×${a.height}")
                        if (!a.caption.isNullOrBlank()) append(" · ${a.caption}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (url != null) {
                IconButton(
                    onClick = {
                        if (sharing) return@IconButton
                        sharing = true
                        scope.launch {
                            val ok = shareAttachment(context, container, a)
                            sharing = false
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    "Teilen fehlgeschlagen (Medium nicht verfügbar)",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                    enabled = !sharing,
                ) {
                    if (sharing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Share, contentDescription = "Teilen")
                    }
                }
            }
        }
    }
    HorizontalDivider()
}
