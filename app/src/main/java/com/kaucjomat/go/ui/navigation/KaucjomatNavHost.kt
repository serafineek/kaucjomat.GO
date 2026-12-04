package com.kaucjomat.go.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.kaucjomat.go.ui.screens.favorites.FavoritesScreen
import com.kaucjomat.go.ui.screens.map.MapScreen
import com.kaucjomat.go.ui.screens.profile.ProfileScreen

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
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.MAP.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.MAP.route) {
            MapScreen(isDarkTheme = isDarkTheme)
        }
        composable(TopLevelDestination.FAVORITES.route) {
            FavoritesScreen()
        }
        composable(TopLevelDestination.PROFILE.route) {
            ProfileScreen(
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
            )
        }
    }
}
