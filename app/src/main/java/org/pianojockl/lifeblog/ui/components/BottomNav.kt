package org.pianojockl.lifeblog.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

enum class AppDestination(val route: String) {
    START("home"),
    ARCHIVE("archive"),
    PEOPLE("people"),
    CALENDAR("calendar"),
    MORE("more"),
}

@Composable
fun LifeblogBottomBar(selected: AppDestination, onSelect: (AppDestination) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == AppDestination.START,
            onClick = { onSelect(AppDestination.START) },
            icon = { Icon(Icons.Default.Home, contentDescription = null) },
            label = { Text("Start") },
        )
        NavigationBarItem(
            selected = selected == AppDestination.ARCHIVE,
            onClick = { onSelect(AppDestination.ARCHIVE) },
            icon = { Icon(Icons.Default.List, contentDescription = null) },
            label = { Text("Archiv") },
        )
        NavigationBarItem(
            selected = selected == AppDestination.PEOPLE,
            onClick = { onSelect(AppDestination.PEOPLE) },
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            label = { Text("Personen") },
        )
        NavigationBarItem(
            selected = selected == AppDestination.CALENDAR,
            onClick = { onSelect(AppDestination.CALENDAR) },
            icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            label = { Text("Kalender") },
        )
        NavigationBarItem(
            selected = selected == AppDestination.MORE,
            onClick = { onSelect(AppDestination.MORE) },
            icon = { Icon(Icons.Default.MoreHoriz, contentDescription = null) },
            label = { Text("Mehr") },
        )
    }
}
