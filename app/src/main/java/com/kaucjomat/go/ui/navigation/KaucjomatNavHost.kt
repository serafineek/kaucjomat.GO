package com.kaucjomat.go.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kaucjomat.go.data.local.FavoritesStore
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.location.LastLocationStore
import com.kaucjomat.go.location.POLAND_CENTER_LOCATION
import com.kaucjomat.go.ui.screens.admin.AdminPanelScreen
import com.kaucjomat.go.ui.screens.admin.AdminTab
import com.kaucjomat.go.ui.screens.details.MachineDetailsScreen
import com.kaucjomat.go.ui.screens.favorites.FavoritesScreen
import com.kaucjomat.go.ui.screens.map.MapScreen
import com.kaucjomat.go.ui.screens.map.rememberMapSessionState
import com.kaucjomat.go.ui.screens.profile.ProfileScreen
import com.kaucjomat.go.ui.screens.store.StoreApplicationScreen
import com.kaucjomat.go.ui.screens.store.StoreDashboardScreen
import com.kaucjomat.go.ui.screens.tutorial.InteractiveTutorialScreen
import kotlinx.coroutines.launch

private const val NAV_SLIDE_DURATION_MS = 220

/**
 * Główny graf nawigacji między ekranami aplikacji kaucjomat.go.
 * Zapewnia płynne przełączanie zakładek z gestem przesuwania (HorizontalPager),
 * zachowanie stanu mapy po powrocie ze Szczegółów, historię zakładek dla przycisku Cofnij
 * oraz strażników ról RBAC dla paneli sklepu i administratora.
 */
@Composable
fun KaucjomatNavHost(
    navController: NavHostController,
    pagerState: PagerState,
    tabHistory: TabHistoryStack,
    exitGuard: DoubleBackExitGuard,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pendingNotificationMachineId: Long? = null,
    onNotificationMachineConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val session by AppRepositories.authRepository.session.collectAsState()
    val favoritesStore = remember(context, isPreview) {
        if (isPreview) null else FavoritesStore(context)
    }
    val favoriteIds by favoritesStore?.favoriteIds?.collectAsState()
        ?: remember { mutableStateOf(emptySet<Long>()) }

    val initialSavedLocation = remember(context, isPreview) {
        if (isPreview) {
            DEFAULT_USER_LOCATION
        } else {
            LastLocationStore.loadSavedLocation(context) ?: POLAND_CENTER_LOCATION
        }
    }
    var activeReferenceLocation by remember { mutableStateOf(initialSavedLocation) }

    val mapSessionState = rememberMapSessionState(
        initialLocation = initialSavedLocation,
        initialAreaMachines = if (isPreview) SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION) else emptyList(),
        initialHasLoadedMachinesOnce = isPreview,
    )

    var areaMachines by remember {
        mutableStateOf(
            if (isPreview) SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION) else emptyList(),
        )
    }
    var favoriteMachines by remember { mutableStateOf<List<Machine>>(emptyList()) }
    var storeOwnedMachines by remember { mutableStateOf<List<Machine>>(emptyList()) }
    var requestedNavMachineId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(pendingNotificationMachineId) {
        val targetMachineId = pendingNotificationMachineId ?: return@LaunchedEffect
        onNotificationMachineConsumed()
        navController.navigate(AppRoutes.machineDetails(targetMachineId)) {
            launchSingleTop = true
        }
    }

    val applyMachineUpdate: (Machine) -> Unit = { updated ->
        mapSessionState.applyMachineUpdate(updated)
        areaMachines = if (areaMachines.any { it.id == updated.id }) {
            areaMachines.map { existing ->
                if (existing.id == updated.id) {
                    updated.copy(distanceMeters = updated.distanceMeters ?: existing.distanceMeters)
                } else {
                    existing
                }
            }
        } else {
            listOf(updated) + areaMachines
        }
        favoriteMachines = favoriteMachines.map { existing ->
            if (existing.id == updated.id) {
                updated.copy(distanceMeters = updated.distanceMeters ?: existing.distanceMeters)
            } else {
                existing
            }
        }
    }

    val applyMachineDelete: (Long) -> Unit = { removedId ->
        mapSessionState.applyMachineDelete(removedId)
        areaMachines = areaMachines.filterNot { it.id == removedId }
        favoriteMachines = favoriteMachines.filterNot { it.id == removedId }
    }

    LaunchedEffect(isPreview, favoriteIds, activeReferenceLocation) {
        favoriteMachines = if (isPreview) {
            areaMachines.filter { favoriteIds.contains(it.id) }
        } else if (favoriteIds.isEmpty()) {
            emptyList()
        } else {
            AppRepositories.machineRepository.getMachinesByIds(favoriteIds, activeReferenceLocation)
        }
    }

    LaunchedEffect(isPreview, session.isAuthenticated, session.userId, session.role) {
        if (!isPreview && session.isAuthenticated &&
            (session.role == UserRole.STORE || session.role == UserRole.ADMIN)
        ) {
            storeOwnedMachines = AppRepositories.machineRepository.fetchStoreOwnedMachines(
                ownerUserId = session.userId,
                isAdmin = session.role == UserRole.ADMIN,
            )
        } else {
            storeOwnedMachines = emptyList()
        }
    }

    val slideEasing = FastOutSlowInEasing

    NavHost(
        navController = navController,
        startDestination = AppRoutes.MAIN_TABS,
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(NAV_SLIDE_DURATION_MS, easing = slideEasing),
                initialOffsetX = { fullWidth -> fullWidth },
            ) + fadeIn(animationSpec = tween(160))
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(NAV_SLIDE_DURATION_MS, easing = slideEasing),
                targetOffsetX = { fullWidth -> -fullWidth / 4 },
            ) + fadeOut(animationSpec = tween(160))
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(NAV_SLIDE_DURATION_MS, easing = slideEasing),
                initialOffsetX = { fullWidth -> -fullWidth / 4 },
            ) + fadeIn(animationSpec = tween(160))
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(NAV_SLIDE_DURATION_MS, easing = slideEasing),
                targetOffsetX = { fullWidth -> fullWidth },
            ) + fadeOut(animationSpec = tween(160))
        },
        modifier = modifier,
    ) {
        composable(AppRoutes.MAIN_TABS) {
            // Obsługa cofania: najpierw historia odwiedzonych zakładek, a na głównym ekranie podwójne Cofnij aby wyjść
            BackHandler {
                val previousTab = tabHistory.popBack()
                if (previousTab != null) {
                    exitGuard.reset()
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = previousTab,
                            animationSpec = tween(durationMillis = NAV_SLIDE_DURATION_MS, easing = slideEasing),
                        )
                    }
                } else {
                    val shouldExit = exitGuard.onBackPressed(SystemClock.elapsedRealtime())
                    if (shouldExit) {
                        context.findActivity()?.finish()
                    } else {
                        Toast.makeText(
                            context,
                            "Naciśnij jeszcze raz, aby wyjść",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 2,
                // Na zakładce Mapy gesty palca należą wyłącznie do przesuwania mapy MapLibre;
                // na Ulubionych i Profilu można swobodnie przesuwać zakładki palcem prawo-lewo
                userScrollEnabled = pagerState.settledPage != TopLevelDestination.MAP.ordinal,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (TopLevelDestination.entries[page]) {
                    TopLevelDestination.MAP -> {
                        MapScreen(
                            sessionState = mapSessionState,
                            isActiveTab = pagerState.currentPage == TopLevelDestination.MAP.ordinal,
                            isDarkTheme = isDarkTheme,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { machineId ->
                                favoritesStore?.toggleFavorite(machineId)
                            },
                            requestedNavigationMachineId = requestedNavMachineId,
                            onNavigationRequestConsumed = { requestedNavMachineId = null },
                            onLocationResolved = { loc -> activeReferenceLocation = loc },
                            onMachinesLoaded = { loaded -> areaMachines = loaded },
                            onOpenMachineDetails = { machineId ->
                                navController.navigate(AppRoutes.machineDetails(machineId))
                            },
                        )
                    }

                    TopLevelDestination.FAVORITES -> {
                        FavoritesScreen(
                            favoriteMachines = favoriteMachines,
                            onOpenMachineDetails = { machineId ->
                                navController.navigate(AppRoutes.machineDetails(machineId))
                            },
                            onToggleFavorite = { machineId ->
                                favoritesStore?.toggleFavorite(machineId)
                            },
                        )
                    }

                    TopLevelDestination.PROFILE -> {
                        ProfileScreen(
                            isDarkTheme = isDarkTheme,
                            onToggleDarkTheme = onToggleDarkTheme,
                            onOpenStoreApplication = {
                                if (session.isAuthenticated) {
                                    navController.navigate(AppRoutes.STORE_APPLICATION)
                                }
                            },
                            onOpenStoreDashboard = {
                                if (session.isAuthenticated &&
                                    (session.role == UserRole.STORE || session.role == UserRole.ADMIN)
                                ) {
                                    navController.navigate(AppRoutes.STORE_DASHBOARD)
                                }
                            },
                            onOpenAdminRequests = {
                                if (session.isAuthenticated && session.role == UserRole.ADMIN) {
                                    navController.navigate(AppRoutes.ADMIN_REQUESTS)
                                }
                            },
                            onOpenAdminMachines = {
                                if (session.isAuthenticated && session.role == UserRole.ADMIN) {
                                    navController.navigate(AppRoutes.ADMIN_MACHINES)
                                }
                            },
                            onOpenTutorial = {
                                navController.navigate(AppRoutes.TUTORIAL)
                            },
                        )
                    }
                }
            }
        }
        composable(AppRoutes.TUTORIAL) {
            InteractiveTutorialScreen(
                isFirstLaunch = false,
                onFinish = { navController.popBackStack() },
            )
        }
        composable(AppRoutes.STORE_APPLICATION) {
            if (!session.isAuthenticated) {
                UnauthorizedAccessView(
                    message = "Zaloguj się, aby złożyć wniosek sklepu.",
                    onNavigateBack = { navController.popBackStack() },
                )
            } else {
                StoreApplicationScreen(
                    machines = areaMachines,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
        composable(AppRoutes.STORE_DASHBOARD) {
            if (!session.isAuthenticated ||
                (session.role != UserRole.STORE && session.role != UserRole.ADMIN)
            ) {
                UnauthorizedAccessView(
                    message = "Panel Sklepu jest dostępny wyłącznie dla zweryfikowanych kont sklepów.",
                    onNavigateBack = { navController.popBackStack() },
                )
            } else {
                StoreDashboardScreen(
                    machines = storeOwnedMachines,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenStoreApplication = {
                        navController.navigate(AppRoutes.STORE_APPLICATION)
                    },
                )
            }
        }
        composable(AppRoutes.ADMIN_REQUESTS) {
            if (!session.isAuthenticated || session.role != UserRole.ADMIN) {
                UnauthorizedAccessView(
                    message = "Brak uprawnień administratora.",
                    onNavigateBack = { navController.popBackStack() },
                )
            } else {
                AdminPanelScreen(
                    machines = areaMachines,
                    referenceLocation = activeReferenceLocation,
                    initialTab = AdminTab.MODERATION,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenMachineDetails = { machineId ->
                        navController.navigate(AppRoutes.machineDetails(machineId))
                    },
                    onMachineUpdated = applyMachineUpdate,
                    onMachineDeleted = applyMachineDelete,
                )
            }
        }
        composable(AppRoutes.ADMIN_MACHINES) {
            if (!session.isAuthenticated || session.role != UserRole.ADMIN) {
                UnauthorizedAccessView(
                    message = "Brak uprawnień administratora.",
                    onNavigateBack = { navController.popBackStack() },
                )
            } else {
                AdminPanelScreen(
                    machines = areaMachines,
                    referenceLocation = activeReferenceLocation,
                    initialTab = AdminTab.MACHINES,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenMachineDetails = { machineId ->
                        navController.navigate(AppRoutes.machineDetails(machineId))
                    },
                    onMachineUpdated = applyMachineUpdate,
                    onMachineDeleted = applyMachineDelete,
                )
            }
        }
        composable(
            route = AppRoutes.MACHINE_DETAILS,
            arguments = listOf(
                navArgument(AppRoutes.MACHINE_ID_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getLong(AppRoutes.MACHINE_ID_ARG)
            var resolvedMachine by remember(machineId) {
                mutableStateOf(
                    areaMachines.firstOrNull { it.id == machineId }
                        ?: mapSessionState.remoteSearchMachines.firstOrNull { it.id == machineId }
                        ?: favoriteMachines.firstOrNull { it.id == machineId },
                )
            }
            var isLoadingMachine by remember(machineId) {
                mutableStateOf(resolvedMachine == null && machineId != null)
            }

            LaunchedEffect(machineId, areaMachines, activeReferenceLocation) {
                if (machineId == null) {
                    isLoadingMachine = false
                    return@LaunchedEffect
                }
                val fromLocal = areaMachines.firstOrNull { it.id == machineId }
                    ?: mapSessionState.remoteSearchMachines.firstOrNull { it.id == machineId }
                    ?: favoriteMachines.firstOrNull { it.id == machineId }
                if (fromLocal != null) {
                    resolvedMachine = fromLocal
                    isLoadingMachine = false
                } else {
                    isLoadingMachine = true
                    resolvedMachine = AppRepositories.machineRepository.getMachineById(
                        machineId = machineId,
                        userLocation = activeReferenceLocation,
                    )
                    isLoadingMachine = false
                }
            }

            val machine = resolvedMachine
            when {
                machine != null -> {
                    MachineDetailsScreen(
                        machine = machine,
                        isFavorite = favoriteIds.contains(machine.id),
                        onToggleFavorite = {
                            favoritesStore?.toggleFavorite(machine.id)
                        },
                        onNavigateToMachine = { target ->
                            requestedNavMachineId = target.id
                            tabHistory.visit(TopLevelDestination.MAP.ordinal)
                            exitGuard.reset()
                            val popped = navController.popBackStack(AppRoutes.MAIN_TABS, inclusive = false)
                            if (!popped) {
                                navController.navigate(AppRoutes.MAIN_TABS) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                            scope.launch {
                                pagerState.scrollToPage(TopLevelDestination.MAP.ordinal)
                            }
                        },
                        onMachineUpdated = applyMachineUpdate,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }

                isLoadingMachine -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                else -> {
                    UnauthorizedAccessView(
                        message = "Nie znaleziono wybranego kaucjomatu.",
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun UnauthorizedAccessView(
    message: String,
    onNavigateBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onNavigateBack) {
                Text("Wróć")
            }
        }
    }
}
