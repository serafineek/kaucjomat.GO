package com.kaucjomat.go

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kaucjomat.go.data.local.AuthSessionStore
import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.ui.components.KaucjomatBottomBar
import com.kaucjomat.go.ui.navigation.KaucjomatNavHost
import com.kaucjomat.go.ui.navigation.TopLevelDestination
import com.kaucjomat.go.ui.screens.welcome.StartupWelcomeScreen
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AuthSessionStore.init(applicationContext)
        LearnedPhotoCache.init(applicationContext)
        GooglePlacePhotoResolver.init(applicationContext)
        enableEdgeToEdge()
        val themePrefs = getSharedPreferences("kaucjomat_settings", MODE_PRIVATE)
        setContent {
            var isDarkTheme by rememberSaveable {
                mutableStateOf(themePrefs.getBoolean("dark_theme", false))
            }

            KaucjomatGoTheme(darkTheme = isDarkTheme) {
                KaucjomatGoApp(
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = { dark ->
                        isDarkTheme = dark
                        themePrefs.edit().putBoolean("dark_theme", dark).apply()
                    },
                )
            }
        }
    }
}

@Composable
fun KaucjomatGoApp(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val session by AppRepositories.authRepository.session.collectAsState()
    var showStartupScreen by rememberSaveable { mutableStateOf(!isPreview) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Zgoda lub odmowa zostaje obsłużona w systemie */ }

    LaunchedEffect(session.isAuthenticated, session.userId, session.role) {
        if (!session.isAuthenticated) return@LaunchedEffect
        AppRepositories.deviceTokenRepository.syncCurrentFirebaseToken(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (session.role == UserRole.STORE || session.role == UserRole.ADMIN) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Crossfade(
        targetState = showStartupScreen,
        animationSpec = tween(durationMillis = 520, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        modifier = modifier.fillMaxSize(),
        label = "startup_crossfade",
    ) { isWelcomeVisible ->
        if (isWelcomeVisible) {
            StartupWelcomeScreen(
                isAlreadyAuthenticated = session.isAuthenticated,
                isDarkTheme = isDarkTheme,
                onContinueToApp = { showStartupScreen = false },
            )
        } else {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
                    if (showBottomBar) {
                        KaucjomatBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { destination ->
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }
                },
            ) { innerPadding ->
                KaucjomatNavHost(
                    navController = navController,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun KaucjomatGoAppLightPreview() {
    KaucjomatGoTheme(darkTheme = false) {
        KaucjomatGoApp(isDarkTheme = false, onToggleDarkTheme = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun KaucjomatGoAppDarkPreview() {
    KaucjomatGoTheme(darkTheme = true) {
        KaucjomatGoApp(isDarkTheme = true, onToggleDarkTheme = {})
    }
}
