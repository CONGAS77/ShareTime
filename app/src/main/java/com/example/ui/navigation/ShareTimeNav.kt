package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.ExchangesScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.WalletLedgerScreen
import com.example.ui.viewmodel.ShareTimeViewModel
import kotlinx.serialization.Serializable

@Serializable
object AuthRoute

@Serializable
object OnboardingRoute

@Serializable
object MainTabsRoute

@Serializable
data class ListingDetailRoute(val listingId: String)

@Serializable
data class ConversationRoute(val conversationId: String)

@Serializable
object WalletLedgerRoute

@Serializable
object NotificationsRoute

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
    PUBLISH("Publish", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    EXCHANGES("Exchanges", Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun ShareTimeRoot(viewModel: ShareTimeViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (!uiState.session.isLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val isAuthenticated = uiState.session.currentUserId != null && uiState.currentUser != null
    val needsOnboarding = uiState.session.needsOnboarding

    LaunchedEffect(isAuthenticated, needsOnboarding) {
        val target = when {
            !isAuthenticated -> AuthRoute
            needsOnboarding -> OnboardingRoute
            else -> MainTabsRoute
        }
        val currentRoute = navController.currentDestination?.route
        val targetName = target::class.qualifiedName
        if (currentRoute != targetName) {
            navController.navigate(target) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { outerPadding ->
        NavHost(
            navController = navController,
            startDestination = when {
                !isAuthenticated -> AuthRoute
                needsOnboarding -> OnboardingRoute
                else -> MainTabsRoute
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            composable<AuthRoute> {
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { inner ->
                    AuthScreen(
                        onDemoSignIn = { viewModel.signInWithDemo() },
                        onEmailSignIn = { viewModel.signInWithEmail(it) },
                        onSignUp = { email, name, y, m, d ->
                            viewModel.signUp(email, name, y, m, d)
                        },
                        modifier = Modifier.padding(inner)
                    )
                }
            }

            composable<OnboardingRoute> {
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { inner ->
                    OnboardingScreen(
                        profile = uiState.currentUser,
                        onComplete = { name, city, bio, offered, wanted ->
                            viewModel.completeOnboarding(name, city, bio, offered, wanted)
                        },
                        modifier = Modifier.padding(inner)
                    )
                }
            }

            composable<MainTabsRoute> {
                var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    if (useRail) {
                        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { inner ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(inner)
                            ) {
                                NavigationRail {
                                    MainTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("nav_tab_${tab.name}")
                                        )
                                    }
                                }
                                TabContent(
                                    selectedTab = selectedTab,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onSwitchTab = { selectedTab = it },
                                    onOpenListing = { navController.navigate(ListingDetailRoute(it)) },
                                    onOpenWalletLedger = { navController.navigate(WalletLedgerRoute) },
                                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                                    onOpenConversation = { navController.navigate(ConversationRoute(it)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                NavigationBar {
                                    MainTab.entries.forEach { tab ->
                                        val selected = selectedTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("nav_tab_${tab.name}")
                                        )
                                    }
                                }
                            }
                        ) { inner ->
                            TabContent(
                                selectedTab = selectedTab,
                                uiState = uiState,
                                viewModel = viewModel,
                                onSwitchTab = { selectedTab = it },
                                onOpenListing = { navController.navigate(ListingDetailRoute(it)) },
                                onOpenWalletLedger = { navController.navigate(WalletLedgerRoute) },
                                onOpenNotifications = { navController.navigate(NotificationsRoute) },
                                onOpenConversation = { navController.navigate(ConversationRoute(it)) },
                                modifier = Modifier.padding(inner)
                            )
                        }
                    }
                }
            }

            composable<ListingDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<ListingDetailRoute>()
                ListingDetailScreen(
                    listingId = route.listingId,
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
                    onRequestBooking = { listing, dateMillis, notes ->
                        viewModel.createBookingRequest(listing, dateMillis, notes) {
                            navController.popBackStack()
                        }
                    },
                    onMessageOwner = { ownerId, listingId ->
                        viewModel.openOrCreateConversation(ownerId, listingId = listingId) { convId ->
                            navController.navigate(ConversationRoute(convId))
                        }
                    },
                    onReport = { targetUserId, listingId, reason, details ->
                        viewModel.reportListingOrUser(targetUserId, listingId, reason, details)
                    },
                    onBlockUser = { targetUserId ->
                        viewModel.blockUser(targetUserId)
                    }
                )
            }

            composable<ConversationRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<ConversationRoute>()
                ConversationScreen(
                    conversationId = route.conversationId,
                    uiState = uiState,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<WalletLedgerRoute> {
                WalletLedgerScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<NotificationsRoute> {
                NotificationsScreen(
                    uiState = uiState,
                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: MainTab,
    uiState: com.example.ui.viewmodel.ShareTimeUiState,
    viewModel: ShareTimeViewModel,
    onSwitchTab: (MainTab) -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenWalletLedger: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenConversation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (selectedTab) {
        MainTab.HOME -> HomeScreen(
            uiState = uiState,
            onOpenListing = onOpenListing,
            onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
            onOpenWalletLedger = onOpenWalletLedger,
            onOpenNotifications = onOpenNotifications,
            onSelectCategoryExplore = { catId ->
                viewModel.updateCategoryFilter(catId)
                onSwitchTab(MainTab.EXPLORE)
            },
            onOpenExplore = { onSwitchTab(MainTab.EXPLORE) },
            modifier = modifier
        )

        MainTab.EXPLORE -> ExploreScreen(
            uiState = uiState,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onTypeFilterChange = viewModel::updateTypeFilter,
            onCategoryFilterChange = viewModel::updateCategoryFilter,
            onModalityFilterChange = viewModel::updateModalityFilter,
            onToggleFavoritesOnly = viewModel::toggleFavoritesFilter,
            onClearFilters = viewModel::clearFilters,
            onOpenListing = onOpenListing,
            onToggleFavorite = { id, fav -> viewModel.toggleFavorite(id, fav) },
            modifier = modifier
        )

        MainTab.PUBLISH -> PublishScreen(
            uiState = uiState,
            onPublish = { catId, title, desc, type, mins, mod, loc, lat, lng, avail, uri ->
                viewModel.publishListing(
                    categoryId = catId,
                    title = title,
                    description = desc,
                    type = type,
                    durationMinutes = mins,
                    modality = mod,
                    locationLabel = loc,
                    rawLat = lat,
                    rawLng = lng,
                    availabilityNote = avail,
                    imageUri = uri
                ) {
                    onSwitchTab(MainTab.EXPLORE)
                }
            },
            modifier = modifier
        )

        MainTab.EXCHANGES -> ExchangesScreen(
            uiState = uiState,
            onTransitionBooking = { bookingId, action, counterMins, counterNote ->
                viewModel.transitionBooking(bookingId, action, counterMins, counterNote)
            },
            onOpenConversation = { otherId, listingId, bookingId ->
                viewModel.openOrCreateConversation(otherId, listingId, bookingId, onOpenConversation)
            },
            onSubmitReview = viewModel::submitReview,
            modifier = modifier
        )

        MainTab.PROFILE -> ProfileScreen(
            uiState = uiState,
            onUpdateProfile = viewModel::updateProfile,
            onOpenWalletLedger = onOpenWalletLedger,
            onOpenConversationById = onOpenConversation,
            onUnblockUser = viewModel::unblockUser,
            onSignOut = viewModel::signOut,
            onSoftDeleteAccount = viewModel::softDeleteAccount,
            modifier = modifier
        )
    }
}
