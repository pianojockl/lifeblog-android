@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.pianojockl.lifeblog.ui.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pianojockl.lifeblog.R
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.components.LifeblogBottomBar
import org.pianojockl.lifeblog.ui.components.LifeblogSectionHeader
import org.pianojockl.lifeblog.ui.components.VerticalScrollbar

private data class MoreEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun MoreScreen(
    onOpenThreads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCollections: (() -> Unit)? = null,
    onOpenReview: (() -> Unit)? = null,
    onOpenMedia: (() -> Unit)? = null,
    onSelectTab: (AppDestination) -> Unit,
) {
    val listState = rememberLazyListState()
    val curate = buildList {
        if (onOpenReview != null) add(
            MoreEntry(
                stringResource(R.string.more_review_title),
                stringResource(R.string.more_review_subtitle),
                Icons.Default.RateReview,
                onOpenReview,
            )
        )
        if (onOpenCollections != null) add(
            MoreEntry(
                stringResource(R.string.more_collections_title),
                stringResource(R.string.more_collections_subtitle),
                Icons.Default.Folder,
                onOpenCollections,
            )
        )
        if (onOpenMedia != null) add(
            MoreEntry(
                stringResource(R.string.more_media_title),
                stringResource(R.string.more_media_subtitle),
                Icons.Default.Image,
                onOpenMedia,
            )
        )
    }
    val communicate = listOf(
        MoreEntry(
            stringResource(R.string.more_threads_title),
            stringResource(R.string.more_threads_subtitle),
            Icons.Default.Chat,
            onOpenThreads,
        )
    )
    val app = listOf(
        MoreEntry(
            stringResource(R.string.more_settings_title),
            stringResource(R.string.more_settings_subtitle),
            Icons.Default.Settings,
            onOpenSettings,
        )
    )
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.more_title)) }) },
        bottomBar = { LifeblogBottomBar(selected = AppDestination.MORE, onSelect = onSelectTab) },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (curate.isNotEmpty()) {
                    item(key = "header-curate") {
                        LifeblogSectionHeader(stringResource(R.string.more_section_curate))
                    }
                    items(curate.size, key = { "curate-$it" }) { idx -> MoreRow(curate[idx]) }
                }
                item(key = "header-communicate") {
                    LifeblogSectionHeader(stringResource(R.string.more_section_communicate))
                }
                items(communicate.size, key = { "comm-$it" }) { idx -> MoreRow(communicate[idx]) }
                item(key = "header-app") {
                    LifeblogSectionHeader(stringResource(R.string.more_section_app))
                }
                items(app.size, key = { "app-$it" }) { idx -> MoreRow(app[idx]) }
                item(key = "footer") {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Text(
                            stringResource(R.string.more_footer),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            VerticalScrollbar(
                listState = listState,
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun MoreRow(entry: MoreEntry) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = entry.onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                entry.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
