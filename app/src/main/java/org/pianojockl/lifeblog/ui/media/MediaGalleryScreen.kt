@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.media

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.data.Attachment
import org.pianojockl.lifeblog.data.CollectionInfo
import org.pianojockl.lifeblog.data.GalleryItem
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
    onReloadFilters: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val listState = rememberLazyListState()
    var showBatchDialog by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf<Pair<Attachment, Boolean>?>(null) }

    val selectedCollectionName = state.collections.firstOrNull { it.slug == state.collectionSlug }?.displayName
        ?: state.collectionSlug

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medien-Galerie") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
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
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = { showBatchDialog = true }) {
                    Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        if (selectedCollectionName == null) " Batch…"
                        else " ${selectedCollectionName.take(22)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = { showYearDialog = true }) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        if (state.years.isEmpty()) " Jahre…"
                        else " ${state.years.sorted().joinToString(", ")}",
                        maxLines = 1,
                    )
                }
            }
            if (state.error != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Fehler: ${state.error}", color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f))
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
                        Text("Keine Medien gefunden.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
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
                                                fullscreen = att to (item.kind == "video")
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
    fullscreen?.let { (att, isVideo) ->
        if (isVideo) {
            FullscreenVideoDialog(
                attachment = att,
                path = att.url ?: "",
                onDismiss = { fullscreen = null },
            )
        } else {
            FullscreenImageDialog(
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
        RemoteImage(
            path = item.thumbnailUrl ?: item.url,
            modifier = Modifier.fillMaxSize(),
            contentDescription = item.filename ?: item.kind,
            contentScale = ContentScale.Crop,
        )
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
