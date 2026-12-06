package com.kaucjomat.go.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kaucjomat.go.data.local.FavoritesStore
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.ui.screens.admin.AdminMachinesScreen
import com.kaucjomat.go.ui.screens.admin.AdminRequestsScreen
import com.kaucjomat.go.ui.screens.details.MachineDetailsScreen
import com.kaucjomat.go.ui.screens.favorites.FavoritesScreen
import com.kaucjomat.go.ui.screens.map.MapScreen
import com.kaucjomat.go.ui.screens.profile.ProfileScreen
import com.kaucjomat.go.ui.screens.store.StoreApplicationScreen
import com.kaucjomat.go.ui.screens.store.StoreDashboardScreen

/**
 * Główny graf nawigacji między ekranami aplikacji kaucjomat.go.
 */
@Composable
fun KaucjomatNavHost(
    navController: NavHostController,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val favoritesStore = remember(context, isPreview) {
        if (isPreview) null else FavoritesStore(context)
    }
    val favoriteIds by favoritesStore?.favoriteIds?.collectAsState()
        ?: remember { mutableStateOf(setOf(4L)) }

    var allMachines by remember {
        mutableStateOf(SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION))
    }
    var requestedNavMachineId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            AppRepositories.machineRepository
                .observeMachines(DEFAULT_USER_LOCATION)
                .collect { loaded ->
                    allMachines = loaded
                }
        }
    }

    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.MAP.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.MAP.route) {
            MapScreen(
                isDarkTheme = isDarkTheme,
                favoriteIds = favoriteIds,
                onToggleFavorite = { machineId ->
                    favoritesStore?.toggleFavorite(machineId)
                },
                requestedNavigationMachineId = requestedNavMachineId,
                onNavigationRequestConsumed = { requestedNavMachineId = null },
                onOpenMachineDetails = { machineId ->
                    navController.navigate(AppRoutes.machineDetails(machineId))
                },
            )
        }
        composable(TopLevelDestination.FAVORITES.route) {
            val favoriteMachines = remember(allMachines, favoriteIds) {
                allMachines.filter { favoriteIds.contains(it.id) }
            }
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
        composable(TopLevelDestination.PROFILE.route) {
            ProfileScreen(
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onOpenStoreApplication = {
                    navController.navigate(AppRoutes.STORE_APPLICATION)
                },
                onOpenStoreDashboard = {
                    navController.navigate(AppRoutes.STORE_DASHBOARD)
                },
                onOpenAdminRequests = {
                    navController.navigate(AppRoutes.ADMIN_REQUESTS)
                },
                onOpenAdminMachines = {
                    navController.navigate(AppRoutes.ADMIN_MACHINES)
                },
            )
        }
        composable(AppRoutes.STORE_APPLICATION) {
            StoreApplicationScreen(
                machines = allMachines,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(AppRoutes.STORE_DASHBOARD) {
            StoreDashboardScreen(
                machines = allMachines,
                onNavigateBack = { navController.popBackStack() },
                onOpenStoreApplication = {
                    navController.navigate(AppRoutes.STORE_APPLICATION)
                },
            )
        }
        composable(AppRoutes.ADMIN_REQUESTS) {
            AdminRequestsScreen(
                machines = allMachines,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(AppRoutes.ADMIN_MACHINES) {
            AdminMachinesScreen(
                machines = allMachines,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(
            route = AppRoutes.MACHINE_DETAILS,
            arguments = listOf(
                navArgument(AppRoutes.MACHINE_ID_ARG) { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getLong(AppRoutes.MACHINE_ID_ARG)
            val machine = allMachines.firstOrNull { it.id == machineId }
                ?: allMachines.first()

            MachineDetailsScreen(
                machine = machine,
                isFavorite = favoriteIds.contains(machine.id),
                onToggleFavorite = {
                    favoritesStore?.toggleFavorite(machine.id)
                },
                onNavigateToMachine = { target ->
                    requestedNavMachineId = target.id
                    navController.navigate(TopLevelDestination.MAP.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
