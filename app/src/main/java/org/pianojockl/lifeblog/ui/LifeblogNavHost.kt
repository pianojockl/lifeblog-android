package org.pianojockl.lifeblog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.ui.contacts.ContactDetailScreen
import org.pianojockl.lifeblog.ui.contacts.ContactDetailViewModel
import org.pianojockl.lifeblog.ui.contacts.ContactsScreen
import org.pianojockl.lifeblog.ui.contacts.ContactsViewModel
import org.pianojockl.lifeblog.ui.detail.EntryDetailScreen
import org.pianojockl.lifeblog.ui.detail.EntryDetailViewModel
import org.pianojockl.lifeblog.ui.settings.SettingsScreen
import org.pianojockl.lifeblog.ui.settings.SettingsViewModel
import org.pianojockl.lifeblog.ui.timeline.TimelineScreen
import org.pianojockl.lifeblog.ui.timeline.TimelineViewModel

@Composable
fun LifeblogNavHost(container: AppContainer) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = "timeline") {
        composable("timeline") {
            val factory = remember(container) {
                viewModelFactory { initializer { TimelineViewModel(container) } }
            }
            val vm: TimelineViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            TimelineScreen(
                state = state,
                onQueryChange = vm::onQueryChange,
                onChannelChange = vm::setChannel,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenEntry = { id -> nav.navigate("entry/$id") },
                onOpenContact = { id -> nav.navigate("contact/$id") },
                onOpenSettings = { nav.navigate("settings") },
                onOpenTimelineTab = {},
                onOpenContactsTab = {
                    nav.navigate("contacts") {
                        popUpTo("timeline") { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable("contacts") {
            val factory = remember(container) {
                viewModelFactory { initializer { ContactsViewModel(container) } }
            }
            val vm: ContactsViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            ContactsScreen(
                state = state,
                onQueryChange = vm::onQueryChange,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenContact = { id -> nav.navigate("contact/$id") },
                onOpenSettings = { nav.navigate("settings") },
                onOpenTimelineTab = {
                    nav.navigate("timeline") {
                        popUpTo("contacts") { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onOpenContactsTab = {},
            )
        }

        composable(
            "entry/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: 0
            val factory = remember(container, id) {
                viewModelFactory { initializer { EntryDetailViewModel(container, id) } }
            }
            val vm: EntryDetailViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            EntryDetailScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onOpenContact = { cid -> nav.navigate("contact/$cid") },
            )
        }

        composable(
            "contact/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: 0
            val factory = remember(container, id) {
                viewModelFactory { initializer { ContactDetailViewModel(container, id) } }
            }
            val vm: ContactDetailViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            ContactDetailScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onOpenEntries = { cid -> nav.navigate("contactTimeline/$cid") },
            )
        }

        composable(
            "contactTimeline/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: 0
            val factory = remember(container, id) {
                viewModelFactory { initializer { TimelineViewModel(container, id) } }
            }
            val vm: TimelineViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            TimelineScreen(
                state = state,
                onQueryChange = vm::onQueryChange,
                onChannelChange = vm::setChannel,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenEntry = { eid -> nav.navigate("entry/$eid") },
                onOpenContact = { cid -> nav.navigate("contact/$cid") },
                onOpenSettings = { nav.navigate("settings") },
                title = "Einträge",
                onBack = { nav.popBackStack() },
            )
        }

        composable("settings") {
            val factory = remember(container) {
                viewModelFactory { initializer { SettingsViewModel(container) } }
            }
            val vm: SettingsViewModel = viewModel(factory = factory)
            val serverUrl by vm.serverUrl.collectAsStateWithLifecycle()
            val token by vm.token.collectAsStateWithLifecycle()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val testing by vm.testing.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            SettingsScreen(
                serverUrl = serverUrl,
                token = token,
                themeMode = themeMode,
                testing = testing,
                message = message,
                onSave = vm::save,
                onTest = vm::testConnection,
                onThemeMode = vm::setThemeMode,
                onClearMessage = vm::clearMessage,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
