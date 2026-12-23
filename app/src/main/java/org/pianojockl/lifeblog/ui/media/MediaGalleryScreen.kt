@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.Attachment
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.ContactSummary
import org.pianojockl.lifeblog.data.GalleryItem
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.components.FullscreenAudioDialog
import org.pianojockl.lifeblog.ui.components.LifeblogEmptyState
import org.pianojockl.lifeblog.ui.components.LifeblogErrorState
import org.pianojockl.lifeblog.ui.components.LifeblogInlineError
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.FullscreenImageDialog
import org.pianojockl.lifeblog.ui.components.FullscreenVideoDialog
import org.pianojockl.lifeblog.ui.components.InfiniteScrollHandler
import org.pianojockl.lifeblog.ui.components.LoadingMoreFooter
import org.pianojockl.lifeblog.ui.components.RemoteImage
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.timeline.YearPickerDialog

@Composable
fun MediaGalleryScreen(
    state: MediaGalleryUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onKindChange: (String?) -> Unit,
    onCollectionChange: (String?) -> Unit,
    onYearsChange: (Set<Int>) -> Unit,
    onChannelChange: (String?) -> Unit = {},
    onContactChange: (Int?, String?) -> Unit = { _, _ -> },
    onSearchContacts: (String) -> Unit = {},
    onReloadFilters: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val listState = rememberLazyListState()
    var showBatchDialog by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf<Pair<Attachment, String>?>(null) }

    val selectedCollectionName = state.collections.firstOrNull { it.slug == state.collectionSlug }?.displayName
        ?: state.collectionSlug

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gallery_title)) },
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
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "kind-all") {
                    FilterChip(
                        selected = state.kind == null,
                        onClick = { onKindChange(null) },
                        label = { Text("Alle") },
                    )
                }
                item(key = "kind-image") {
                    FilterChip(
                        selected = state.kind == "image",
                        onClick = { onKindChange("image") },
                        label = { Text("Bilder") },
                    )
                }
                item(key = "kind-video") {
                    FilterChip(
                        selected = state.kind == "video",
                        onClick = { onKindChange("video") },
                        label = { Text("Videos") },
                    )
                }
                item(key = "kind-audio") {
                    FilterChip(
                        selected = state.kind == "audio",
                        onClick = { onKindChange("audio") },
                        label = { Text("Audio") },
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "filter-batch") {
                    OutlinedButton(onClick = { showBatchDialog = true }) {
                        Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (selectedCollectionName == null) " Batch…"
                            else " ${selectedCollectionName.take(20)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                item(key = "filter-year") {
                    OutlinedButton(onClick = { showYearDialog = true }) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (state.years.isEmpty()) " Jahre…"
                            else " ${state.years.sorted().joinToString(", ")}",
                            maxLines = 1,
                        )
                    }
                }
                item(key = "filter-channel") {
                    OutlinedButton(onClick = { showChannelDialog = true }) {
                        Text(
                            if (state.channel == null) "Kanal…"
                            else " ${channelLabel(state.channel)}",
                        )
                    }
                }
                item(key = "filter-contact") {
                    OutlinedButton(onClick = {
                        showContactDialog = true
                        onSearchContacts("")
                    }) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (state.contactName == null) " Person…"
                            else " ${state.contactName.take(18)}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (state.error != null) {
                LifeblogInlineError(state.error, onRefresh, Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            }
            when {
                state.loading && state.items.isEmpty() -> {
                    LifeblogLoadingState()
                }
                state.items.isEmpty() && state.error == null -> {
                    LifeblogEmptyState("Keine Medien gefunden.")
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
                            contentPadding = PaddingValues(start = 8.dp, end = 22.dp, top = 6.dp, bottom = 12.dp),
                        ) {
                            val rows = state.items.chunked(3)
                            itemsIndexed(rows) { _, rowItems ->
                                Row(Modifier.fillMaxWidth()) {
                                    rowItems.forEach { item ->
                                        GalleryCell(
                                            item = item,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                val att = item.toAttachment()
                                                fullscreen = att to item.kind
                                            },
                                        )
                                    }
                                    repeat(3 - rowItems.size) {
                                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                                    }
                                }
                            }
                            if (state.hasMore) {
                                item(key = "loading-more") { LoadingMoreFooter(loading = true) }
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

    if (showBatchDialog) {
        BatchPickerDialog(
            collections = state.collections,
            selectedSlug = state.collectionSlug,
            onSelect = {
                onCollectionChange(it)
                showBatchDialog = false
            },
            onDismiss = { showBatchDialog = false },
        )
    }
    if (showYearDialog) {
        YearPickerDialog(
            years = state.availableYears,
            selected = state.years,
            loading = false,
            error = null,
            onApply = {
                onYearsChange(it)
                showYearDialog = false
            },
            onDismiss = { showYearDialog = false },
            onReload = onReloadFilters,
        )
    }
    if (showChannelDialog) {
        ChannelPickerDialog(
            selected = state.channel,
            onSelect = {
                onChannelChange(it)
                showChannelDialog = false
            },
            onDismiss = { showChannelDialog = false },
        )
    }
    if (showContactDialog) {
        ContactPickerDialog(
            candidates = state.contactCandidates,
            loading = state.contactSearchLoading,
            selectedId = state.contactId,
            onSearch = onSearchContacts,
            onSelect = { contact ->
                onContactChange(contact.id, contact.displayName ?: contact.id.toString())
                showContactDialog = false
            },
            onClear = {
                onContactChange(null, null)
                showContactDialog = false
            },
            onDismiss = { showContactDialog = false },
        )
    }
    fullscreen?.let { (att, kind) ->
        when (kind) {
            "video" -> FullscreenVideoDialog(
                attachment = att,
                path = att.url ?: "",
                onDismiss = { fullscreen = null },
            )
            "audio" -> FullscreenAudioDialog(
                attachment = att,
                path = att.url ?: "",
                onDismiss = { fullscreen = null },
            )
            else -> FullscreenImageDialog(
                attachment = att,
                path = att.url ?: "",
                onDismiss = { fullscreen = null },
            )
        }
    }
}

private fun GalleryItem.toAttachment(): Attachment = Attachment(
    id = attachmentId,
    sha256 = sha256,
    kind = kind,
    mimeType = mimeType,
    size = size,
    width = width,
    height = height,
    durationMs = durationMs,
    role = "content",
    filename = filename,
    caption = caption,
    url = url,
)

@Composable
private fun GalleryCell(
    item: GalleryItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        if (item.kind == "audio") {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = "Audio",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
            }
        } else {
            RemoteImage(
                path = item.thumbnailUrl ?: item.url,
                modifier = Modifier.fillMaxSize(),
                contentDescription = item.filename ?: item.kind,
                contentScale = ContentScale.Crop,
            )
        }
        if (item.kind == "video") {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "Video",
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(34.dp),
            )
        }
    }
}

@Composable
private fun BatchPickerDialog(
    collections: List<CollectionInfo>,
    selectedSlug: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Batch filtern") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                item(key = "all") {
                    Text(
                        "Alle Batches",
                        fontWeight = if (selectedSlug == null) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedSlug == null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(null) }
                            .padding(vertical = 10.dp),
                    )
                    HorizontalDivider()
                }
                items(collections, key = { it.slug }) { col ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onSelect(col.slug) }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            col.displayName,
                            fontWeight = if (selectedSlug == col.slug) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selectedSlug == col.slug) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "${col.sourceCount} Quellen · ${col.entryCount} Einträge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Schließen") } },
    )
}


@Composable
private fun ChannelPickerDialog(
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val channels = listOf(
        null to "Alle Kanäle",
        "whatsapp" to "WhatsApp",
        "sms" to "SMS",
        "mms" to "MMS",
        "email" to "E-Mail",
        "skype" to "Skype",
        "media" to "Medien",
        "pcsuite" to "PC Suite",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Kanal filtern") },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(channels.size, key = { "ch-$it" }) { idx ->
                    val (value, label) = channels[idx]
                    Text(
                        label,
                        fontWeight = if (selected == value) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected == value) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 10.dp),
                    )
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Schließen") } },
    )
}

@Composable
private fun ContactPickerDialog(
    candidates: List<ContactSummary>,
    loading: Boolean,
    selectedId: Int?,
    onSearch: (String) -> Unit,
    onSelect: (ContactSummary) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nach Person filtern") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    singleLine = true,
                    placeholder = { Text("Name, Nummer oder E-Mail…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = ""; onSearch("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Leeren")
                            }
                        }
                    },
                )
                if (selectedId != null) {
                    TextButton(onClick = onClear) { Text("Personenfilter entfernen") }
                }
                if (loading && candidates.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    items(candidates, key = { it.id }) { contact ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable { onSelect(contact) }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                contact.displayName ?: "Unbenannt",
                                fontWeight = if (selectedId == contact.id) FontWeight.Bold else FontWeight.SemiBold,
                            )
                            val sub = contact.identifiers.filter { it.scheme != "name" }.take(2)
                                .joinToString(" · ") { it.rawValue ?: it.value }
                            if (sub.isNotBlank()) {
                                Text(sub, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Schließen") } },
    )
}
