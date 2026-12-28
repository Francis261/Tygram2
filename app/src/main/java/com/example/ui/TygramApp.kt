package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.local.FeedPostEntity
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.ChannelDetailScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.EngineDiagnosticsScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.TygramTheme

object TygramRoutes {
    const val AUTH = "auth"
    const val FEED = "feed"
    const val SEARCH = "search"
    const val CHATS = "chats"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val BOOKMARKS = "bookmarks"
    const val DIAGNOSTICS = "diagnostics"
    const val CHANNEL = "channel/{channelId}"
    const val CONVERSATION = "conversation/{peerId}"
    const val MEDIA = "media"
}

private enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    FEED(TygramRoutes.FEED, R.string.nav_feed, Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed, "nav_feed"),
    SEARCH(TygramRoutes.SEARCH, R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search, "nav_search"),
    CHATS(TygramRoutes.CHATS, R.string.nav_chats, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    NOTIFICATIONS(
        TygramRoutes.NOTIFICATIONS,
        R.string.nav_notifications,
        Icons.Filled.Notifications,
        Icons.Outlined.Notifications,
        "nav_notifications",
    ),
    PROFILE(TygramRoutes.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile"),
}

@Composable
fun TygramApp(viewModel: TygramViewModel) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val feedPosts by viewModel.filteredFeedPosts.collectAsStateWithLifecycle()
    val feedFilter by viewModel.feedFilter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshingFeed.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val searchChannels by viewModel.searchChannelsResults.collectAsStateWithLifecycle()
    val searchPosts by viewModel.searchPostsResults.collectAsStateWithLifecycle()
    val searchDialogs by viewModel.searchDialogsResults.collectAsStateWithLifecycle()
    val dialogs by viewModel.visibleDialogs.collectAsStateWithLifecycle()
    val folders by viewModel.chatFolders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val showArchived by viewModel.showArchivedChats.collectAsStateWithLifecycle()
    val notifications by viewModel.filteredNotifications.collectAsStateWithLifecycle()
    val notificationCategory by viewModel.notificationCategory.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val selfUser by viewModel.selfUser.collectAsStateWithLifecycle()
    val cacheStats by viewModel.cacheStats.collectAsStateWithLifecycle()
    val bookmarkedPosts by viewModel.bookmarkedPosts.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var selectedMediaPost by remember { mutableStateOf<FeedPostEntity?>(null) }

    val diagnostics = remember(authState.step, selfUser) { viewModel.getDiagnostics() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val topLevelRoutes = remember { TopDestination.entries.map { it.route }.toSet() }
    val showNavigationChrome = currentRoute in topLevelRoutes

    val startDestination = if (prefs.offlineWorkspaceEntered || selfUser != null) {
        TygramRoutes.FEED
    } else {
        TygramRoutes.AUTH
    }

    TygramTheme(
        themeMode = prefs.themeMode,
        accentPreset = prefs.accentPreset,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            val useRail = maxWidth >= 600.dp && showNavigationChrome

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showNavigationChrome && !useRail) {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.background,
                                tonalElevation = 0.dp,
                            ) {
                                TopDestination.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(TygramRoutes.FEED) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            NavIconWithBadge(
                                                dest = dest,
                                                selected = selected,
                                                unreadCount = unreadNotifications,
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.surfaceContainer,
                                        ),
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.background) {
                            TopDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(TygramRoutes.FEED) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        NavIconWithBadge(
                                            dest = dest,
                                            selected = selected,
                                            unreadCount = unreadNotifications,
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                        ) {
                            composable(TygramRoutes.AUTH) {
                                AuthScreen(
                                    state = authState,
                                    diagnostics = diagnostics,
                                    onSelectCountry = viewModel::selectCountry,
                                    onPhoneChange = viewModel::updatePhoneNumber,
                                    onCodeChange = viewModel::updateVerificationCode,
                                    onPasswordChange = viewModel::updateTwoStepPassword,
                                    onQrTabChange = viewModel::setAuthQrTab,
                                    onRequestCode = viewModel::requestLoginCode,
                                    onVerifyCode = viewModel::verifyLoginCode,
                                    onVerifyPassword = viewModel::verifyTwoStepPassword,
                                    onChangeNumber = viewModel::resetAuthToPhone,
                                    onExploreOffline = {
                                        viewModel.enterOfflineWorkspace()
                                        navController.navigate(TygramRoutes.FEED) {
                                            popUpTo(TygramRoutes.AUTH) { inclusive = true }
                                        }
                                    },
                                    onOpenDiagnostics = { navController.navigate(TygramRoutes.DIAGNOSTICS) },
                                )
                            }

                            composable(TygramRoutes.FEED) {
                                FeedScreen(
                                    posts = feedPosts,
                                    selectedFilter = feedFilter,
                                    sortOrder = prefs.feedSortOrder,
                                    isRefreshing = isRefreshing,
                                    diagnostics = diagnostics,
                                    onSelectFilter = viewModel::selectFeedFilter,
                                    onSelectSort = viewModel::setFeedSortOrder,
                                    onRefresh = viewModel::refreshFeed,
                                    onOpenChannel = { chId -> navController.navigate("channel/$chId") },
                                    onOpenMedia = { post ->
                                        selectedMediaPost = post
                                        navController.navigate(TygramRoutes.MEDIA)
                                    },
                                    onOpenComments = { post -> navController.navigate("channel/${post.channelId}") },
                                    onBookmarkToggle = viewModel::toggleBookmark,
                                    onMuteChannel = viewModel::muteChannel,
                                    onHidePost = viewModel::hidePost,
                                    onReact = viewModel::setReaction,
                                    onNavigateToAuth = { navController.navigate(TygramRoutes.AUTH) },
                                    onOpenDiagnostics = { navController.navigate(TygramRoutes.DIAGNOSTICS) },
                                    onShowMessage = viewModel::notifyMessage,
                                )
                            }

                            composable(TygramRoutes.SEARCH) {
                                SearchScreen(
                                    query = searchQuery,
                                    selectedFilter = searchFilter,
                                    recentSearches = prefs.recentSearches,
                                    channels = searchChannels,
                                    posts = searchPosts,
                                    dialogs = searchDialogs,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitSearch = viewModel::submitSearch,
                                    onSelectFilter = viewModel::selectSearchFilter,
                                    onRemoveRecent = viewModel::removeRecentSearch,
                                    onClearHistory = viewModel::clearRecentSearches,
                                    onOpenChannel = { chId -> navController.navigate("channel/$chId") },
                                    onOpenChat = { peerId -> navController.navigate("conversation/$peerId") },
                                    onNavigateToAuth = { navController.navigate(TygramRoutes.AUTH) },
                                )
                            }

                            composable(TygramRoutes.CHATS) {
                                ChatsScreen(
                                    dialogs = dialogs,
                                    folders = folders,
                                    selectedFolderId = selectedFolderId,
                                    showArchived = showArchived,
                                    onSelectFolder = viewModel::selectChatFolder,
                                    onToggleArchived = { viewModel.setShowArchivedChats(!showArchived) },
                                    onOpenDialog = { peerId -> navController.navigate("conversation/$peerId") },
                                    onNavigateToAuth = { navController.navigate(TygramRoutes.AUTH) },
                                )
                            }

                            composable(TygramRoutes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    notifications = notifications,
                                    selectedCategory = notificationCategory,
                                    onSelectCategory = viewModel::selectNotificationCategory,
                                    onMarkAllRead = viewModel::markAllNotificationsRead,
                                )
                            }

                            composable(TygramRoutes.PROFILE) {
                                ProfileScreen(
                                    selfUser = selfUser,
                                    prefs = prefs,
                                    cacheStats = cacheStats,
                                    diagnostics = diagnostics,
                                    onSelectTheme = viewModel::setThemeMode,
                                    onSelectAccent = viewModel::setAccentPreset,
                                    onToggleNotify = viewModel::setNotificationToggle,
                                    onClearCache = viewModel::clearLocalCache,
                                    onOpenBookmarks = { navController.navigate(TygramRoutes.BOOKMARKS) },
                                    onOpenDiagnostics = { navController.navigate(TygramRoutes.DIAGNOSTICS) },
                                    onNavigateToAuth = { navController.navigate(TygramRoutes.AUTH) },
                                    onLogout = {
                                        viewModel.logout()
                                        navController.navigate(TygramRoutes.AUTH) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    },
                                )
                            }

                            composable(TygramRoutes.BOOKMARKS) {
                                BookmarksScreen(
                                    posts = bookmarkedPosts,
                                    onBack = { navController.popBackStack() },
                                    onOpenChannel = { chId -> navController.navigate("channel/$chId") },
                                    onOpenMedia = { post ->
                                        selectedMediaPost = post
                                        navController.navigate(TygramRoutes.MEDIA)
                                    },
                                    onBookmarkToggle = viewModel::toggleBookmark,
                                    onMuteChannel = viewModel::muteChannel,
                                    onHidePost = viewModel::hidePost,
                                    onReact = viewModel::setReaction,
                                )
                            }

                            composable(TygramRoutes.DIAGNOSTICS) {
                                EngineDiagnosticsScreen(
                                    diagnostics = diagnostics,
                                    onBack = { navController.popBackStack() },
                                )
                            }

                            composable(
                                route = TygramRoutes.CHANNEL,
                                arguments = listOf(navArgument("channelId") { type = NavType.LongType }),
                            ) { entry ->
                                val channelId = entry.arguments?.getLong("channelId") ?: 0L
                                val channel by viewModel.observeChannel(channelId).collectAsStateWithLifecycle(initialValue = null)
                                val posts by viewModel.observeChannelPosts(channelId).collectAsStateWithLifecycle(initialValue = emptyList())
                                ChannelDetailScreen(
                                    channel = channel,
                                    posts = posts,
                                    onBack = { navController.popBackStack() },
                                    onOpenMedia = { post ->
                                        selectedMediaPost = post
                                        navController.navigate(TygramRoutes.MEDIA)
                                    },
                                    onBookmarkToggle = viewModel::toggleBookmark,
                                    onMuteChannel = viewModel::muteChannel,
                                    onHidePost = viewModel::hidePost,
                                    onReact = viewModel::setReaction,
                                )
                            }

                            composable(
                                route = TygramRoutes.CONVERSATION,
                                arguments = listOf(navArgument("peerId") { type = NavType.LongType }),
                            ) { entry ->
                                val peerId = entry.arguments?.getLong("peerId") ?: 0L
                                val messages by viewModel.observeMessages(peerId).collectAsStateWithLifecycle(initialValue = emptyList())
                                ConversationScreen(
                                    messages = messages,
                                    onBack = { navController.popBackStack() },
                                )
                            }

                            composable(TygramRoutes.MEDIA) {
                                val post = selectedMediaPost
                                MediaViewerScreen(
                                    localPath = post?.mediaLocalPath ?: post?.mediaPreviewPath,
                                    caption = post?.text.orEmpty(),
                                    channelTitle = post?.channelTitle.orEmpty(),
                                    postLink = post?.postLink,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    dest: TopDestination,
    selected: Boolean,
    unreadCount: Int,
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == TopDestination.NOTIFICATIONS && unreadCount > 0) {
        BadgedBox(badge = { Badge { Text(unreadCount.coerceAtMost(99).toString()) } }) {
            Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(dest.labelRes))
    }
}
