package org.pianojockl.lifeblog.ui.navigation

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
import org.pianojockl.lifeblog.ui.collections.CollectionsScreen
import org.pianojockl.lifeblog.ui.collections.CollectionsViewModel
import org.pianojockl.lifeblog.ui.calendar.CalendarViewModel
import org.pianojockl.lifeblog.ui.components.AppDestination
import org.pianojockl.lifeblog.ui.contacts.ContactDetailScreen
import org.pianojockl.lifeblog.ui.contacts.ContactDetailViewModel
import org.pianojockl.lifeblog.ui.contacts.ContactsScreen
import org.pianojockl.lifeblog.ui.contacts.ContactsViewModel
import org.pianojockl.lifeblog.ui.detail.EntryDetailScreen
import org.pianojockl.lifeblog.ui.detail.EntryDetailViewModel
import org.pianojockl.lifeblog.ui.home.HomeScreen
import org.pianojockl.lifeblog.ui.home.HomeViewModel
import org.pianojockl.lifeblog.ui.media.MediaGalleryScreen
import org.pianojockl.lifeblog.ui.media.MediaGalleryViewModel
import org.pianojockl.lifeblog.ui.more.MoreScreen
import org.pianojockl.lifeblog.ui.review.ReviewScreen
import org.pianojockl.lifeblog.ui.review.ReviewViewModel
import org.pianojockl.lifeblog.ui.settings.SettingsScreen
import org.pianojockl.lifeblog.ui.settings.SettingsViewModel
import org.pianojockl.lifeblog.ui.threads.ThreadDetailScreen
import org.pianojockl.lifeblog.ui.threads.ThreadDetailViewModel
import org.pianojockl.lifeblog.ui.threads.ThreadsScreen
import org.pianojockl.lifeblog.ui.threads.ThreadsViewModel
import org.pianojockl.lifeblog.ui.timeline.TimelineScreen
import org.pianojockl.lifeblog.ui.timeline.TimelineViewModel

private fun NavHostController.navigateTab(destination: AppDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun LifeblogNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val selectTab: (AppDestination) -> Unit = { nav.navigateTab(it) }

    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            val factory = remember(container) {
                viewModelFactory { initializer { HomeViewModel(container) } }
            }
            val vm: HomeViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            HomeScreen(
                state = state,
                onRefresh = vm::load,
                onOpenEntry = { id ->
                    container.entryPager.setContext(state.recent.map { it.id }, id)
                    nav.navigate(Routes.entry(id))
                },
                onOpenContact = { id -> nav.navigate(Routes.contact(id)) },
                onOpenArchive = { nav.navigateTab(AppDestination.ARCHIVE) },
                onOpenPeople = { nav.navigateTab(AppDestination.PEOPLE) },
                onOpenCalendar = { nav.navigateTab(AppDestination.CALENDAR) },
                onOpenThreads = { nav.navigate(Routes.THREADS) },
                onOpenReview = { nav.navigate(Routes.REVIEW) },
                onOpenCollections = { nav.navigate(Routes.COLLECTIONS) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.ARCHIVE) {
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
                    nav.navigate(Routes.entry(id))
                },
                onOpenContact = { id -> nav.navigate(Routes.contact(id)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSelectTab = selectTab,
                selectedTab = AppDestination.ARCHIVE,
                title = "Archiv",
            )
        }

        composable(Routes.PEOPLE) {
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
                onOpenContact = { id -> nav.navigate(Routes.contact(id)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.CALENDAR) {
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
                    nav.navigate(Routes.entry(id))
                },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.MORE) {
            MoreScreen(
                onOpenThreads = { nav.navigate(Routes.THREADS) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenCollections = { nav.navigate(Routes.COLLECTIONS) },
                onOpenReview = { nav.navigate(Routes.REVIEW) },
                onOpenMedia = { nav.navigate(Routes.MEDIA) },
                onSelectTab = selectTab,
            )
        }

        composable(Routes.MEDIA) {
            val factory = remember(container) {
                viewModelFactory { initializer { MediaGalleryViewModel(container) } }
            }
            val vm: MediaGalleryViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            MediaGalleryScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::refresh,
                onKindChange = vm::setKind,
                onCollectionChange = vm::setCollection,
                onYearsChange = vm::setYears,
                onChannelChange = vm::setChannel,
                onContactChange = vm::setContact,
                onSearchContacts = vm::searchContacts,
                onReloadFilters = vm::loadFilters,
                onLoadMore = vm::loadMore,
            )
        }

        composable(Routes.COLLECTIONS) {
            val factory = remember(container) {
                viewModelFactory { initializer { CollectionsViewModel(container) } }
            }
            val vm: CollectionsViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            CollectionsScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onOpenBatch = { slug -> nav.navigate(Routes.batchArchive(slug)) },
                onOpenBatchMedia = { slug -> nav.navigate(Routes.batchMedia(slug)) },
            )
        }

        composable(
            "batchArchive/{slug}",
            arguments = listOf(navArgument("slug") { type = NavType.StringType }),
        ) { entry ->
            val slug = entry.arguments?.getString("slug") ?: ""
            val factory = remember(container, slug) {
                viewModelFactory {
                    initializer {
                        TimelineViewModel(container, initialCollectionSlug = slug)
                    }
                }
            }
            val vm: TimelineViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            val batchName = state.collections.firstOrNull { it.slug == slug }?.displayName ?: slug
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
                    nav.navigate(Routes.entry(id))
                },
                onOpenContact = { id -> nav.navigate(Routes.contact(id)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                title = "Batch: $batchName",
                onBack = { nav.popBackStack() },
            )
        }

        composable(Routes.REVIEW) {
            val factory = remember(container) {
                viewModelFactory { initializer { ReviewViewModel(container) } }
            }
            val vm: ReviewViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            ReviewScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onSelectKind = vm::setKind,
                onSetFeedbackStatus = vm::setFeedbackStatus,
                onOpenEntry = { id, ids ->
                    container.entryPager.setContext(ids, id)
                    nav.navigate(Routes.entry(id))
                },
                onOpenContact = { id -> nav.navigate(Routes.contact(id)) },
            )
        }

        composable(Routes.THREADS) {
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
                onOpenThread = { id -> nav.navigate(Routes.thread(id)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onBack = { nav.popBackStack() },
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
                    nav.navigate(Routes.entry(eid))
                },
                onOpenContact = { cid -> nav.navigate(Routes.contact(cid)) },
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
                nav.navigate(Routes.entry(newId)) {
                    popUpTo(entry.destination.id) { inclusive = true }
                }
            }
            EntryDetailScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::load,
                onOpenContact = { cid -> nav.navigate(Routes.contact(cid)) },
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
                onOpenEntries = { cid -> nav.navigate(Routes.contactTimeline(cid)) },
                onOpenContact = { cid -> nav.navigate(Routes.contact(cid)) },
                onSetOverride = vm::setOverride,
                onSetNotes = vm::setNotes,
                onSearchMerge = vm::searchMergeContacts,
                onPreviewMerge = vm::previewMerge,
                onClearMergePreview = vm::clearMergePreview,
                onMerge = vm::mergeWith,
                onSplit = vm::split,
                onOpenMedia = { nav.navigate(Routes.contactMedia(id)) },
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
                    nav.navigate(Routes.entry(eid))
                },
                onOpenContact = { cid -> nav.navigate(Routes.contact(cid)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                title = "Einträge",
                onBack = { nav.popBackStack() },
            )
        }

        composable(
            "mediaContact/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: 0
            val factory = remember(container, id) {
                viewModelFactory {
                    initializer {
                        MediaGalleryViewModel(container, initialContactId = id)
                    }
                }
            }
            val vm: MediaGalleryViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            MediaGalleryScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::refresh,
                onKindChange = vm::setKind,
                onCollectionChange = vm::setCollection,
                onYearsChange = vm::setYears,
                onChannelChange = vm::setChannel,
                onContactChange = vm::setContact,
                onSearchContacts = vm::searchContacts,
                onReloadFilters = vm::loadFilters,
                onLoadMore = vm::loadMore,
            )
        }

        composable(
            "batchMedia/{slug}",
            arguments = listOf(navArgument("slug") { type = NavType.StringType }),
        ) { entry ->
            val slug = entry.arguments?.getString("slug") ?: ""
            val factory = remember(container, slug) {
                viewModelFactory {
                    initializer {
                        MediaGalleryViewModel(container, initialCollectionSlug = slug)
                    }
                }
            }
            val vm: MediaGalleryViewModel = viewModel(factory = factory)
            val state by vm.state.collectAsStateWithLifecycle()
            MediaGalleryScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onRefresh = vm::refresh,
                onKindChange = vm::setKind,
                onCollectionChange = vm::setCollection,
                onYearsChange = vm::setYears,
                onChannelChange = vm::setChannel,
                onContactChange = vm::setContact,
                onSearchContacts = vm::searchContacts,
                onReloadFilters = vm::loadFilters,
                onLoadMore = vm::loadMore,
            )
        }

        composable(Routes.SETTINGS) {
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
