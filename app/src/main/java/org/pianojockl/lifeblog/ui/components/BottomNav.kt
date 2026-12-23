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
import androidx.compose.ui.res.stringResource
import org.pianojockl.lifeblog.R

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
            label = { Text(stringResource(R.string.nav_start)) },
        )
        NavigationBarItem(
            selected = selected == AppDestination.ARCHIVE,
            onClick = { onSelect(AppDestination.ARCHIVE) },
            icon = { Icon(Icons.Default.List, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_archive)) },
        )
        NavigationBarItem(
            selected = selected == AppDestination.PEOPLE,
            onClick = { onSelect(AppDestination.PEOPLE) },
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_people)) },
        )
        NavigationBarItem(
            selected = selected == AppDestination.CALENDAR,
            onClick = { onSelect(AppDestination.CALENDAR) },
            icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_calendar)) },
        )
        NavigationBarItem(
            selected = selected == AppDestination.MORE,
            onClick = { onSelect(AppDestination.MORE) },
            icon = { Icon(Icons.Default.MoreHoriz, contentDescription = null) },
            label = { Text(stringResource(R.string.nav_more)) },
        )
    }
}
