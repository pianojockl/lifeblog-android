package org.pianojockl.lifeblog.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

enum class TopTab { TIMELINE, CONTACTS, CALENDAR, THREADS }

@Composable
fun LifeblogBottomBar(selected: TopTab, onSelect: (TopTab) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == TopTab.TIMELINE,
            onClick = { onSelect(TopTab.TIMELINE) },
            icon = { Icon(Icons.Default.List, contentDescription = null) },
            label = { Text("Verlauf") },
        )
        NavigationBarItem(
            selected = selected == TopTab.CONTACTS,
            onClick = { onSelect(TopTab.CONTACTS) },
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            label = { Text("Kontakte") },
        )
        NavigationBarItem(
            selected = selected == TopTab.CALENDAR,
            onClick = { onSelect(TopTab.CALENDAR) },
            icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            label = { Text("Kalender") },
        )
        NavigationBarItem(
            selected = selected == TopTab.THREADS,
            onClick = { onSelect(TopTab.THREADS) },
            icon = { Icon(Icons.Default.Chat, contentDescription = null) },
            label = { Text("Chats") },
        )
    }
}
