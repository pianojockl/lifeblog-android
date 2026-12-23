package org.pianojockl.lifeblog.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.ui.calendar.CalendarScreen
import org.pianojockl.lifeblog.ui.calendar.CalendarViewModel
import org.pianojockl.lifeblog.ui.components.TopTab
import org.pianojockl.lifeblog.ui.contacts.ContactDetailScreen
import org.pianojockl.lifeblog.ui.contacts.ContactDetailViewModel
import org.pianojockl.lifeblog.ui.contacts.ContactsScreen
import org.pianojockl.lifeblog.ui.contacts.ContactsViewModel
import org.pianojockl.lifeblog.ui.detail.EntryDetailScreen
import org.pianojockl.lifeblog.ui.detail.EntryDetailViewModel
import org.pianojockl.lifeblog.ui.settings.SettingsScreen
import org.pianojockl.lifeblog.ui.settings.SettingsViewModel
import org.pianojockl.lifeblog.ui.threads.ThreadDetailScreen
import org.pianojockl.lifeblog.ui.threads.ThreadDetailViewModel
import org.pianojockl.lifeblog.ui.threads.ThreadsScreen
import org.pianojockl.lifeblog.ui.threads.ThreadsViewModel
import org.pianojockl.lifeblog.ui.timeline.TimelineScreen
import org.pianojockl.lifeblog.ui.timeline.TimelineViewModel

private fun tabRoute(tab: TopTab): String = when (tab) {
    TopTab.TIMELINE -> "timeline"
    TopTab.CONTACTS -> "contacts"
    TopTab.CALENDAR -> "calendar"
    TopTab.THREADS -> "threads"
}

private fun NavHostController.navigateTab(tab: TopTab) {
    val route = tabRoute(tab)
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun LifeblogNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val selectTab: (TopTab) -> Unit = { nav.navigateTab(it) }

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
                onDateRangeChange = vm::setDateRange,
                onEntryTypeChange = vm::setEntryType,
                onDirectionChange = vm::setDirection,
                onHideUndatedChange = vm::setHideUndated,
                onSourceChange = vm::setSource,
                onCollectionChange = vm::setCollection,
                onReloadSources = vm::loadSources,
                onReloadCollections = vm::loadCollections,
                onYearsChange = vm::setYears,
                onReloadYears = vm::loadYears,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenEntry = { id ->
                    container.entryPager.setContext(state.items.map { it.id }, id)
                    nav.navigate("entry/$id")
                },
                onOpenContact = { id -> nav.navigate("contact/$id") },
                onOpenSettings = { nav.navigate("settings") },
                onSelectTab = selectTab,
                selectedTab = TopTab.TIMELINE,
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
                onSelectTab = selectTab,
            )
        }

        composable("calendar") {
            val factory = remember(container) {
                viewModelFactory { initializer { CalendarViewModel(container) } }
            }
            val vm: CalendarViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            CalendarScreen(
                state = state,
                onPrevious = vm::previous,
                onNext = vm::next,
                onToday = vm::goToday,
                onModeChange = vm::setMode,
                onSelectDate = vm::selectDate,
                onJumpToDate = vm::jumpToDate,
                onRefresh = vm::refresh,
                onOpenEntry = { id ->
                    container.entryPager.setContext(state.items.map { it.entryId }.distinct(), id)
                    nav.navigate("entry/$id")
                },
                onOpenSettings = { nav.navigate("settings") },
                onSelectTab = selectTab,
            )
        }

        composable("threads") {
            val factory = remember(container) {
                viewModelFactory { initializer { ThreadsViewModel(container) } }
            }
            val vm: ThreadsViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            ThreadsScreen(
                state = state,
                onQueryChange = vm::onQueryChange,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenThread = { id -> nav.navigate("thread/$id") },
                onOpenSettings = { nav.navigate("settings") },
                onSelectTab = selectTab,
            )
        }

        composable(
            "thread/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: 0
            val factory = remember(container, id) {
                viewModelFactory { initializer { ThreadDetailViewModel(container, id) } }
            }
            val vm: ThreadDetailViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            ThreadDetailScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = { vm.load(reset = true) },
                onLoadMore = vm::loadMore,
                onOpenEntry = { eid ->
                    container.entryPager.setContext(state.items.map { it.id }, eid)
                    nav.navigate("entry/$eid")
                },
                onOpenContact = { cid -> nav.navigate("contact/$cid") },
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
            val pager = container.entryPager
            val prevId = pager.previousId(id)
            val nextId = pager.nextId(id)
            val position = pager.position(id)
            fun openSibling(newId: Int) {
                nav.navigate("entry/$newId") {
                    popUpTo(entry.destination.id) { inclusive = true }
                }
            }
            EntryDetailScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onOpenContact = { cid -> nav.navigate("contact/$cid") },
                onSaveFeedback = vm::saveFeedback,
                onDeleteFeedback = vm::deleteFeedback,
                onClearFeedbackMessage = vm::clearFeedbackMessage,
                position = position,
                onPreviousEntry = prevId?.let { pid -> { openSibling(pid) } },
                onNextEntry = nextId?.let { nid -> { openSibling(nid) } },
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
                onOpenContact = { cid -> nav.navigate("contact/$cid") },
                onSetOverride = vm::setOverride,
                onSetNotes = vm::setNotes,
                onSearchMerge = vm::searchMergeContacts,
                onMerge = vm::mergeWith,
                onSplit = vm::split,
                onClearMessage = vm::clearMessage,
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
                onDateRangeChange = vm::setDateRange,
                onEntryTypeChange = vm::setEntryType,
                onDirectionChange = vm::setDirection,
                onHideUndatedChange = vm::setHideUndated,
                onSourceChange = vm::setSource,
                onCollectionChange = vm::setCollection,
                onReloadSources = vm::loadSources,
                onReloadCollections = vm::loadCollections,
                onYearsChange = vm::setYears,
                onReloadYears = vm::loadYears,
                onRefresh = vm::refresh,
                onLoadMore = vm::loadMore,
                onOpenEntry = { eid ->
                    container.entryPager.setContext(state.items.map { it.id }, eid)
                    nav.navigate("entry/$eid")
                },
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
