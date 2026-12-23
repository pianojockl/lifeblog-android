@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.LifeblogApp
import org.pianojockl.lifeblog.data.Attachment
import org.pianojockl.lifeblog.data.EntryDetail
import org.pianojockl.lifeblog.data.MissingMedia
import org.pianojockl.lifeblog.data.shareAttachment
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.CollapsibleSection
import org.pianojockl.lifeblog.ui.components.FullscreenImageDialog
import org.pianojockl.lifeblog.ui.components.FullscreenVideoDialog
import org.pianojockl.lifeblog.ui.components.InlineAudioPlayer
import org.pianojockl.lifeblog.ui.components.InlineVideoPlayer
import org.pianojockl.lifeblog.ui.components.RemoteImage
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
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
    position: Pair<Int, Int>? = null,
    onPreviousEntry: (() -> Unit)? = null,
    onNextEntry: (() -> Unit)? = null,
) {
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var fullscreenImage by remember { mutableStateOf<Pair<Attachment, String>?>(null) }
    var fullscreenVideo by remember { mutableStateOf<Pair<Attachment, String>?>(null) }
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val swipeThreshold = with(LocalDensity.current) { 72.dp.toPx() }
    val currentPrev by rememberUpdatedState(onPreviousEntry)
    val currentNext by rememberUpdatedState(onNextEntry)
    val swipeModifier = Modifier.pointerInput(state.detail?.summary?.id) {
        detectHorizontalDragGestures(
            onDragStart = { dragTotal = 0f },
            onHorizontalDrag = { change, dragAmount ->
                change.consume()
                dragTotal += dragAmount
            },
            onDragEnd = {
                if (dragTotal <= -swipeThreshold) currentNext?.invoke()
                else if (dragTotal >= swipeThreshold) currentPrev?.invoke()
                dragTotal = 0f
            },
            onDragCancel = { dragTotal = 0f },
        )
    }
    Scaffold(
        modifier = swipeModifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Eintrag")
                        if (position != null) {
                            Text(
                                "${position.first} von ${position.second} · wischen zum Blättern",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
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
                        onOpenImage = { att, url -> fullscreenImage = att to url },
                        onOpenVideo = { att, url -> fullscreenVideo = att to url },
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
                    val quickFeedback = listOf(
                        "Falscher Kanal", "Falscher Kontakt", "Medium fehlt",
                        "Text unleserlich", "Datum falsch", "Quelle prüfen",
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        items(quickFeedback) { label ->
                            AssistChip(
                                onClick = {
                                    text = if (text.isBlank()) label else text.trimEnd() + "\n" + label
                                },
                                label = { Text(label) },
                            )
                        }
                    }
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
    fullscreenImage?.let { (att, url) ->
        FullscreenImageDialog(
            attachment = att,
            path = url,
            onDismiss = { fullscreenImage = null },
        )
    }
    fullscreenVideo?.let { (att, url) ->
        FullscreenVideoDialog(
            attachment = att,
            path = url,
            onDismiss = { fullscreenVideo = null },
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
    onOpenImage: (Attachment, String) -> Unit,
    onOpenVideo: (Attachment, String) -> Unit,
) {
    val e = detail.summary
    val listState = rememberLazyListState()
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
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
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            if (e.threadKind == "group" && !e.threadTitle.isNullOrBlank()) {
                                Text(
                                    "Gruppe: ${e.threadTitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (!e.contactName.isNullOrBlank()) {
                                    val sender = if (e.direction == "out") "Du" else e.contactName
                                    if (e.contactId != null) {
                                        TextButton(onClick = { onOpenContact(e.contactId) }) {
                                            Text("Absender: $sender")
                                        }
                                    } else {
                                        Text(
                                            "Absender: $sender",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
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

        val thumbnails = e.attachments.filter { it.role == "thumbnail" }
        val contentAtts = e.attachments.filter {
            it.role == null || it.role == "content" || it.role == "original" || it.role == "vcard_photo"
        }
        val text = e.body ?: e.title ?: e.subject
        if (text.isNullOrBlank() && e.entryType == "message" &&
            contentAtts.isEmpty() && thumbnails.isEmpty() && detail.missingMedia.isEmpty()
        ) {
            item { DetailSection("Inhalt") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Text(
                        "Leere Nachricht: Im Backup ist kein Text und kein Medium gespeichert. " +
                            "Das kann z. B. an einer gelöschten Nachricht oder einem Sonderformat liegen.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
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
            item {
                CollapsibleSection(
                    title = "Beteiligte",
                    badge = "${detail.participants.size}",
                    initiallyExpanded = false,
                ) {
                    Column {
                        detail.participants.forEach { p ->
                            val label = p.name ?: p.rawIdentifier ?: "unbekannt"
                            val clickable = p.contactId != null
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .then(
                                        if (p.contactId != null) Modifier.clickable { onOpenContact(p.contactId) }
                                        else Modifier
                                    )
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    roleLabel(p.role),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(84.dp),
                                )
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (clickable) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (clickable) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (clickable) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = "Kontakt öffnen",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (contentAtts.isNotEmpty()) {
            item { DetailSection("Anhänge (${contentAtts.size})") }
            items(contentAtts.size) { idx ->
                AttachmentRow(
                    attachment = contentAtts[idx],
                    thumbnails = thumbnails,
                    onOpenImage = onOpenImage,
                    onOpenVideo = onOpenVideo,
                )
            }
        } else if (thumbnails.isNotEmpty()) {
            item { DetailSection("Medien (Vorschau)") }
            items(thumbnails.size) { idx ->
                ThumbnailPreviewRow(thumbnail = thumbnails[idx], onOpenImage = onOpenImage)
            }
        }

        if (detail.missingMedia.isNotEmpty()) {
            item { DetailSection("Fehlende Medien (${detail.missingMedia.size})") }
            items(detail.missingMedia.size) { idx ->
                MissingMediaRow(detail.missingMedia[idx])
            }
        }

        if (detail.locations.isNotEmpty()) {
            item {
                CollapsibleSection(
                    title = "Orte",
                    badge = "${detail.locations.size}",
                    initiallyExpanded = false,
                ) {
                    Column {
                        detail.locations.forEach { loc ->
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
                }
            }
        }

        detail.calendar?.let { cal ->
            item {
                CollapsibleSection(
                    title = "Kalender",
                    badge = if (cal.occurrences.isNotEmpty()) "${cal.occurrences.size} Vorkommen" else null,
                    initiallyExpanded = false,
                ) {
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
        }

        if (detail.keywords.isNotEmpty()) {
            item {
                CollapsibleSection(
                    title = "Schlagwörter",
                    badge = "${detail.keywords.size}",
                    initiallyExpanded = false,
                ) {
                    Text(
                        detail.keywords.take(40).joinToString(" · ") { it.keyword },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        if (detail.sources.isNotEmpty()) {
            item {
                CollapsibleSection(
                    title = "Herkunft / Quellen",
                    badge = "${detail.sources.size}",
                    initiallyExpanded = false,
                ) {
                    Column {
                        detail.sources.forEach { s ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                if (!s.collectionName.isNullOrBlank()) {
                                    Text(
                                        "Batch: ${s.collectionName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    s.sourceDisplayName ?: s.sourceKey ?: s.sourceKind ?: "unbekannte Quelle",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (!s.sourceKey.isNullOrBlank() && s.sourceKey != s.sourceDisplayName) {
                                    Text(
                                        s.sourceKey,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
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
        }
    }
    VerticalScrollbar(
        listState = listState,
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
    )
    }
}


private fun roleLabel(role: String?): String = when ((role ?: "").lowercase()) {
    "author" -> "Autor"
    "from" -> "Von"
    "to" -> "An"
    "recipient" -> "Empfänger"
    "contact" -> "Kontakt"
    "attendee" -> "Teilnehmer"
    "organizer" -> "Organisator"
    "member" -> "Mitglied"
    "admin" -> "Admin"
    else -> role ?: ""
}

@Composable
private fun AttachmentRow(
    attachment: Attachment,
    thumbnails: List<Attachment>,
    onOpenImage: (Attachment, String) -> Unit,
    onOpenVideo: (Attachment, String) -> Unit,
) {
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
    val thumbAttachment = thumbnails.firstOrNull { it.sha256 == a.sha256 }
        ?: thumbnails.firstOrNull()
    val thumbUrl = thumbAttachment?.url

    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        when {
            isImage && url != null -> {
                RemoteImage(
                    path = url,
                    modifier = Modifier.fillMaxWidth().height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenImage(a, url) },
                    contentDescription = a.filename ?: "Bild",
                    contentScale = ContentScale.Fit,
                )
                Text(
                    "Tippen für Vollbild",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            isVideo && url != null -> {
                InlineVideoPlayer(
                    path = url,
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Tippen zum Abspielen und für die Steuerung",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(top = 3.dp),
                    )
                    TextButton(onClick = { onOpenVideo(a, url) }) { Text("Vollbild") }
                }
            }
            isAudio && url != null -> {
                InlineAudioPlayer(path = url)
            }
            thumbUrl != null && thumbAttachment != null -> {
                RemoteImage(
                    path = thumbUrl,
                    modifier = Modifier.fillMaxWidth().height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenImage(thumbAttachment, thumbUrl) },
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


@Composable
private fun ThumbnailPreviewRow(thumbnail: Attachment, onOpenImage: (Attachment, String) -> Unit) {
    val url = thumbnail.url
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (!url.isNullOrBlank()) {
            RemoteImage(
                path = url,
                modifier = Modifier.fillMaxWidth().height(230.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenImage(thumbnail, url) },
                contentDescription = thumbnail.filename ?: "Vorschaubild",
                contentScale = ContentScale.Fit,
            )
            Text(
                "Tippen für Vollbild · nur Vorschaubild vorhanden, Originalmedium nicht im Backup enthalten.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    thumbnail.filename ?: "Vorschaubild",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    buildString {
                        append("Vorschau")
                        if (!thumbnail.mimeType.isNullOrBlank()) append(" · ${thumbnail.mimeType}")
                        val size = formatSize(thumbnail.size)
                        if (size.isNotBlank()) append(" · $size")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun MissingMediaRow(m: MissingMedia) {
    val kind = missingMediaKind(m)
    val title = m.mediaName?.takeIf { it.isNotBlank() } ?: kind
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(
            buildString {
                append(kind)
                if (!m.mimeType.isNullOrBlank()) append(" · ${m.mimeType}")
                val size = formatSize(m.size)
                if (size.isNotBlank()) append(" · $size")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            missingMediaExplanation(m),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    HorizontalDivider()
}

private fun missingMediaKind(m: MissingMedia): String {
    val mime = m.mimeType?.lowercase().orEmpty()
    val name = m.mediaName?.lowercase().orEmpty()
    return when {
        mime.startsWith("image/") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
            name.endsWith(".png") || name.endsWith(".gif") -> "Bild"
        mime.startsWith("video/") || name.endsWith(".3gp") || name.endsWith(".mp4") ||
            name.endsWith(".mov") || name.endsWith(".avi") -> "Video"
        mime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".ogg") ||
            name.endsWith(".wav") || name.endsWith(".amr") -> "Audio"
        else -> "Datei"
    }
}

private fun missingMediaExplanation(m: MissingMedia): String {
    val reason = m.reason.orEmpty().lowercase()
    return when {
        reason.contains("skype") ->
            "Diese Datei wurde per Skype übertragen. Im gesicherten Skype-Backup sind nur die " +
                "Übertragungsdaten (Name, Größe) gespeichert, nicht die Datei selbst – sie kann " +
                "daher nicht geöffnet oder abgespielt werden."
        reason.contains("whatsapp") || reason == "media_not_in_backup" ->
            "Dieses Medium ist nicht im gesicherten Backup enthalten. Gespeichert sind nur die " +
                "Nachricht bzw. Metadaten (und ggf. ein Vorschaubild), nicht die Originaldatei."
        else ->
            "Dieses Medium ist nicht im Archiv enthalten und kann daher nicht angezeigt oder " +
                "abgespielt werden."
    }
}
