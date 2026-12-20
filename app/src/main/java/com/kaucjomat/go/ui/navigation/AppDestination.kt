package com.kaucjomat.go.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Główne zakładki dolnego paska nawigacji aplikacji kaucjomat.go.
 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    MAP(
        route = "map",
        label = "Mapa",
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
    ),
    FAVORITES(
        route = "favorites",
        label = "Ulubione",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
    ),
    PROFILE(
        route = "profile",
        label = "Profil",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.PersonOutline,
    ),
}

/**
 * Dodatkowe trasy ekranów podrzędnych w aplikacji.
 */
object AppRoutes {
    const val MAIN_TABS = "main_tabs"
    const val MACHINE_ID_ARG = "machineId"
    const val MACHINE_DETAILS = "machine/{$MACHINE_ID_ARG}"
    const val STORE_APPLICATION = "store/application"
    const val STORE_DASHBOARD = "store/dashboard"
    const val ADMIN_REQUESTS = "admin/requests"
    const val ADMIN_MACHINES = "admin/machines"
    const val TUTORIAL = "tutorial"

    fun machineDetails(machineId: Long): String = "machine/$machineId"
}
