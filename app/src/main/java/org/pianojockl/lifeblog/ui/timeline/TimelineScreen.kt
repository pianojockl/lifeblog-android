@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.timeline

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.data.Attachment
import org.pianojockl.lifeblog.data.EntrySummary
import org.pianojockl.lifeblog.ui.channelLabel
import org.pianojockl.lifeblog.ui.collections.SourcePickerDialog
import org.pianojockl.lifeblog.ui.components.EndOfListFooter
import org.pianojockl.lifeblog.ui.components.FullscreenImageDialog
import org.pianojockl.lifeblog.ui.components.InfiniteScrollHandler
import org.pianojockl.lifeblog.ui.components.LifeblogEmptyState
import org.pianojockl.lifeblog.ui.components.LifeblogInlineError
import org.pianojockl.lifeblog.ui.components.LifeblogLoadingState
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.components.LifeblogBottomBar
import org.pianojockl.lifeblog.ui.components.LoadingMoreFooter
import org.pianojockl.lifeblog.ui.components.RemoteImage
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar
import org.pianojockl.lifeblog.ui.directionLabel
import org.pianojockl.lifeblog.ui.formatDateTime
import org.pianojockl.lifeblog.ui.formatSize
import org.pianojockl.lifeblog.ui.subtypeLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun cleanPreview(text: String?): String =
    (text ?: "").replace("<mark>", "").replace("</mark>", "").trim()

fun previewAttachment(entry: EntrySummary): Attachment? {
    val atts = entry.attachments
    atts.firstOrNull { it.role == "thumbnail" }?.let { return it }
    atts.firstOrNull { it.kind == "image" && (it.role == "content" || it.role == "vcard_photo") }
        ?.let { return it }
    return null
}

@Composable
fun TimelineScreen(
    state: TimelineUiState,
    onQueryChange: (String) -> Unit,
    onChannelChange: (String?) -> Unit,
    onDateRangeChange: (String?, String?) -> Unit,
    onEntryTypeChange: (String?) -> Unit,
    onDirectionChange: (String?) -> Unit,
    onHideUndatedChange: (Boolean) -> Unit = {},
    onSourceChange: (String?) -> Unit = {},
    onCollectionChange: (String?) -> Unit = {},
    onReloadSources: () -> Unit = {},
    onReloadCollections: () -> Unit = {},
    onYearsChange: (Set<Int>) -> Unit = {},
    onReloadYears: () -> Unit = {},
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenEntry: (Int) -> Unit,
    onOpenContact: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: ((AppDestination) -> Unit)? = null,
    selectedTab: AppDestination = AppDestination.ARCHIVE,
    title: String = "Verlauf",
    onBack: (() -> Unit)? = null,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var fullscreenImage by remember { mutableStateOf<Attachment?>(null) }
    val listState = rememberLazyListState()

    val activeFilterCount = listOf(
        state.channel != null, state.sourceKey != null, state.collectionSlug != null,
        state.years.isNotEmpty(), state.entryType != null, state.direction != null,
        state.from != null, state.to != null, state.hideUndated,
    ).count { it }
    val selectedSourceName = remember(state.sources, state.sourceKey) {
        state.sources.firstOrNull { it.sourceKey == state.sourceKey }?.let { src ->
            src.displayName?.takeIf { it.isNotBlank() }
                ?: src.title?.takeIf { it.isNotBlank() } ?: src.sourceKey
        } ?: state.sourceKey
    }
    val selectedCollectionName = remember(state.collections, state.collectionSlug) {
        state.collections.firstOrNull { it.slug == state.collectionSlug }?.displayName
            ?: state.collectionSlug
    }
    val summaryParts = buildList {
        state.channel?.let { add(channelLabel(it)) }
        selectedCollectionName?.let { add("Batch: $it") }
        selectedSourceName?.let { add("Quelle: $it") }
        if (state.years.isNotEmpty()) add("Jahr: " + state.years.sorted().joinToString(", "))
        state.entryType?.let { add(entryTypeLabel(it)) }
        state.direction?.let { add(directionLabel(it)) }
        state.from?.let { add("ab $it") }
        state.to?.let { add("bis $it") }
        if (state.hideUndated) add("ohne Datum ausgeblendet")
    }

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
                    IconButton(onClick = { showFilterSheet = true }) {
                        BadgedBox(badge = {
                            if (activeFilterCount > 0) {
                                Badge { Text(activeFilterCount.toString()) }
                            }
                        }) {
                            Icon(Icons.Default.FilterList, contentDescription = "Filter")
                        }
                    }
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
            if (onSelectTab != null) {
                LifeblogBottomBar(selected = selectedTab, onSelect = onSelectTab)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.timeline_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Leeren")
                        }
                    }
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeFilterCount > 0,
                    onClick = { showFilterSheet = true },
                    label = {
                        Text(
                            if (activeFilterCount == 0) "Filter & Zeitraum"
                            else "$activeFilterCount Filter aktiv",
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.FilterList, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                    },
                )
                if (summaryParts.isNotEmpty()) {
                    Text(
                        summaryParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (state.error != null) {
                LifeblogInlineError(
                    message = state.error,
                    onRetry = onRefresh,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            when {
                state.loading && state.items.isEmpty() -> {
                    LifeblogLoadingState()
                }
                state.items.isEmpty() && state.error == null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            stringResource(R.string.timeline_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (activeFilterCount > 0 || state.query.isNotBlank()) {
                            TextButton(onClick = { showFilterSheet = true }) {
                                Text("Filter prüfen / zurücksetzen")
                            }
                        }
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
                            contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.items, key = { it.id }) { entry ->
                                EntryCard(
                                    entry = entry,
                                    onClick = { onOpenEntry(entry.id) },
                                    onContactClick = entry.contactId?.let { id -> { onOpenContact(id) } },
                                    onImageClick = { fullscreenImage = it },
                                )
                            }
                            if (state.hasMore) {
                                item(key = "loading-more") { LoadingMoreFooter(loading = true) }
                            } else if (state.items.isNotEmpty()) {
                                item(key = "end-of-list") { EndOfListFooter(stringResource(R.string.timeline_end)) }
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

    if (showFilterSheet) {
        TimelineFilterSheet(
            state = state,
            onDismiss = { showFilterSheet = false },
            onQueryChange = onQueryChange,
            onChannelChange = onChannelChange,
            onDateRangeChange = onDateRangeChange,
            onEntryTypeChange = onEntryTypeChange,
            onDirectionChange = onDirectionChange,
            onHideUndatedChange = onHideUndatedChange,
            onSourceChange = onSourceChange,
            onCollectionChange = onCollectionChange,
            onReloadSources = onReloadSources,
            onReloadCollections = onReloadCollections,
            onYearsChange = onYearsChange,
            onReloadYears = onReloadYears,
        )
    }
    fullscreenImage?.let { att ->
        val url = att.url
        if (!url.isNullOrBlank()) {
            FullscreenImageDialog(
                attachment = att,
                path = url,
                onDismiss = { fullscreenImage = null },
            )
        }
    }
}

@Composable
fun EntryCard(
    entry: EntrySummary,
    onClick: () -> Unit,
    onContactClick: (() -> Unit)?,
    onImageClick: ((Attachment) -> Unit)? = null,
) {
    val previewText = cleanPreview(entry.body).ifEmpty {
        cleanPreview(entry.snippet).ifEmpty {
            cleanPreview(entry.title).ifEmpty { cleanPreview(entry.subject) }
        }
    }
    val preview: String? = when {
        previewText.isNotBlank() -> previewText
        entry.entryType == "call" -> null
        entry.entryType == "message" && entry.attachments.isEmpty() && entry.missingMedia.isEmpty() ->
            "Leere Nachricht – im Backup ist kein Inhalt gespeichert."
        else -> null
    }
    val isGroup = entry.threadKind == "group"
    val groupTitle = entry.threadTitle?.takeIf { it.isNotBlank() }
    val who = entry.contactName?.takeIf { it.isNotBlank() }
        ?: entry.threadTitle?.takeIf { it.isNotBlank() }
    val thumb = previewAttachment(entry)
    val hasVideo = entry.attachments.any { it.kind == "video" && (it.role == "content" || it.role == "original") }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            if (thumb != null) {
                Box(
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).then(
                        if (onImageClick != null) Modifier.clickable { onImageClick(thumb) } else Modifier
                    )
                ) {
                    RemoteImage(
                        path = thumb.url,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Vorschau",
                    )
                    if (hasVideo) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Video",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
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
                    if (isGroup) {
                        Text(" · Gruppe", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        formatDateTime(entry.timestampLocal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isGroup && groupTitle != null) {
                        Text(
                            "Gruppe: $groupTitle",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else if (!who.isNullOrBlank()) {
                        if (onContactClick != null && !isGroup) {
                            TextButton(
                                onClick = onContactClick,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(26.dp),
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
                if (isGroup) {
                    val sender = when {
                        entry.direction == "out" -> "von Dir"
                        !entry.contactName.isNullOrBlank() -> "von ${entry.contactName}"
                        else -> null
                    }
                    if (sender != null) {
                        Text(
                            sender,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!preview.isNullOrBlank()) {
                    Text(
                        preview,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                val meta = buildList {
                    val contentAtts = entry.attachments.filter {
                        it.role == null || it.role == "content" || it.role == "original" || it.role == "vcard_photo"
                    }
                    if (contentAtts.isNotEmpty()) {
                        val first = contentAtts.first()
                        add("📎 ${contentAtts.size} · ${subtypeLabel(first.kind)} ${formatSize(first.size)}")
                    }
                    if (entry.missingMedia.isNotEmpty()) {
                        add("⚠ Medium nicht im Backup")
                    }
                    entry.location?.let { loc ->
                        val label = loc.label ?: loc.address
                        if (!label.isNullOrBlank()) add("📍 $label")
                    }
                }
                if (meta.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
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
}
