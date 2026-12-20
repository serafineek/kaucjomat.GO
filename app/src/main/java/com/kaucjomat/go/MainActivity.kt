package com.kaucjomat.go

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kaucjomat.go.data.local.AppCompliancePrefs
import com.kaucjomat.go.data.local.AuthSessionStore
import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.remote.GooglePlacePhotoResolver
import com.kaucjomat.go.data.remote.SupabaseClientProvider
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.UserRole
import com.kaucjomat.go.notifications.KaucjomatFirebaseMessagingService
import com.kaucjomat.go.ui.components.KaucjomatBottomBar
import com.kaucjomat.go.ui.navigation.AppRoutes
import com.kaucjomat.go.ui.navigation.DoubleBackExitGuard
import com.kaucjomat.go.ui.navigation.KaucjomatNavHost
import com.kaucjomat.go.ui.navigation.TabHistoryStack
import com.kaucjomat.go.ui.navigation.TopLevelDestination
import com.kaucjomat.go.ui.screens.tutorial.InteractiveTutorialScreen
import com.kaucjomat.go.ui.screens.welcome.StartupWelcomeScreen
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.util.InAppUpdateController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre

class MainActivity : ComponentActivity() {
    private val pendingNotificationMachineId = mutableStateOf<Long?>(null)
    private lateinit var inAppUpdateController: InAppUpdateController

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            // Natychmiastowe oddanie pierwszej klatki do animacji Compose bez podwójnego logo
            splashViewProvider.remove()
        }
        super.onCreate(savedInstanceState)
        inAppUpdateController = InAppUpdateController(this)
        inAppUpdateController.start()
        AuthSessionStore.init(applicationContext)
        LearnedPhotoCache.init(applicationContext)
        GooglePlacePhotoResolver.init(applicationContext)
        pendingNotificationMachineId.value = extractNotificationMachineId(intent)
        enableEdgeToEdge()
        val themePrefs = getSharedPreferences("kaucjomat_settings", MODE_PRIVATE)
        setContent {
            var isDarkTheme by rememberSaveable {
                mutableStateOf(themePrefs.getBoolean("dark_theme", false))
            }
            val isUpdateReadyToInstall by inAppUpdateController.isUpdateReadyToInstall.collectAsState()

            val view = LocalView.current
            DisposableEffect(isDarkTheme, view) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                view.post {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
                onDispose {}
            }

            KaucjomatGoTheme(darkTheme = isDarkTheme) {
                KaucjomatGoApp(
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = { dark ->
                        isDarkTheme = dark
                        themePrefs.edit().putBoolean("dark_theme", dark).apply()
                    },
                    pendingNotificationMachineId = pendingNotificationMachineId.value,
                    onNotificationMachineConsumed = { pendingNotificationMachineId.value = null },
                    isUpdateReadyToInstall = isUpdateReadyToInstall,
                    onInstallDownloadedUpdate = { inAppUpdateController.completeUpdate() },
                    onDismissUpdateBanner = { inAppUpdateController.dismissReadyBanner() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) {
            inAppUpdateController.onResume()
        }
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) {
            inAppUpdateController.release()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationMachineId(intent)?.let { machineId ->
            pendingNotificationMachineId.value = machineId
        }
    }

    private fun extractNotificationMachineId(intent: Intent?): Long? {
        if (intent == null) return null
        val fromExtra = intent.getLongExtra(KaucjomatFirebaseMessagingService.EXTRA_MACHINE_ID, -1L)
        if (fromExtra > 0L) return fromExtra
        return intent.getStringExtra("machine_id")?.toLongOrNull()?.takeIf { it > 0L }
    }
}

@Composable
fun KaucjomatGoApp(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pendingNotificationMachineId: Long? = null,
    onNotificationMachineConsumed: () -> Unit = {},
    isUpdateReadyToInstall: Boolean = false,
    onInstallDownloadedUpdate: () -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val session by AppRepositories.authRepository.session.collectAsState()
    val isReturningUser = !isPreview && (
        session.isAuthenticated ||
            AppCompliancePrefs.isTutorialCompleted(context) ||
            pendingNotificationMachineId != null
        )
    var showStartupScreen by rememberSaveable { mutableStateOf(!isPreview && !isReturningUser) }
    var showFirstLaunchTutorial by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pendingNotificationMachineId) {
        if (pendingNotificationMachineId != null) {
            showStartupScreen = false
            showFirstLaunchTutorial = false
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Zgoda lub odmowa zostaje obsłużona w systemie */ }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            // Rozgrzewanie w tle podczas animacji startowej: 0 ms laga po kliknięciu „Pomiń” lub zalogowaniu
            launch { AppRepositories.authRepository.syncSessionFromBackend() }
            launch {
                if (!SupabaseClientProvider.isConfigured) {
                    SampleMachines.prewarm()
                }
            }
            launch {
                delay(350)
                runCatching { MapLibre.getInstance(context.applicationContext) }
            }
        }
    }

    LaunchedEffect(showStartupScreen, session.isAuthenticated, session.userId, session.role) {
        if (!session.isAuthenticated) return@LaunchedEffect
        // pushEnabled = null zachowuje aktualną preferencję użytkownika w bazie
        AppRepositories.deviceTokenRepository.syncCurrentFirebaseToken(context, pushEnabled = null)
        if (!showStartupScreen &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (session.role == UserRole.STORE || session.role == UserRole.ADMIN) &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val transitionEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val launchStage = when {
        showStartupScreen -> 0
        showFirstLaunchTutorial -> 1
        else -> 2
    }
    AnimatedContent(
        targetState = launchStage,
        transitionSpec = {
            // Lekkie crossfade bez skalowania natywnego MapView (eliminuje przycinki GPU na wejściu na mapę)
            fadeIn(
                animationSpec = tween(durationMillis = 280, easing = transitionEasing),
            ) togetherWith fadeOut(
                animationSpec = tween(durationMillis = 220, easing = transitionEasing),
            )
        },
        modifier = modifier.fillMaxSize(),
        label = "startup_app_transition",
    ) { stage ->
        when (stage) {
            0 -> {
                StartupWelcomeScreen(
                    isAlreadyAuthenticated = session.isAuthenticated,
                    isDarkTheme = isDarkTheme,
                    onContinueToApp = {
                        showStartupScreen = false
                        if (!isPreview && !AppCompliancePrefs.isTutorialCompleted(context)) {
                            showFirstLaunchTutorial = true
                        }
                    },
                )
            }

            1 -> {
                InteractiveTutorialScreen(
                    isFirstLaunch = true,
                    onFinish = {
                        AppCompliancePrefs.markTutorialCompleted(context)
                        showFirstLaunchTutorial = false
                    },
                )
            }

            else -> {
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = currentRoute == null || currentRoute == AppRoutes.MAIN_TABS
                val pagerState = rememberPagerState(
                    initialPage = TopLevelDestination.MAP.ordinal,
                    pageCount = { TopLevelDestination.entries.size },
                )
                val tabHistory = remember { TabHistoryStack(initialTab = TopLevelDestination.MAP.ordinal) }
                val exitGuard = remember { DoubleBackExitGuard(windowMs = 2_000L) }
                val tabScope = rememberCoroutineScope()

                LaunchedEffect(pagerState.settledPage) {
                    if (pagerState.settledPage != tabHistory.current) {
                        tabHistory.visit(pagerState.settledPage)
                        exitGuard.reset()
                    }
                }

                fun selectTab(targetIndex: Int) {
                    val clamped = targetIndex.coerceIn(0, TopLevelDestination.entries.lastIndex)
                    if (clamped == pagerState.currentPage) return
                    tabHistory.visit(clamped)
                    exitGuard.reset()
                    tabScope.launch {
                        pagerState.animateScrollToPage(
                            page = clamped,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        )
                    }
                }

                val currentTabRoute = TopLevelDestination.entries
                    .getOrNull(pagerState.currentPage)
                    ?.route
                val updateSnackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(isUpdateReadyToInstall) {
                    if (isUpdateReadyToInstall) {
                        val result = updateSnackbarHostState.showSnackbar(
                            message = "Pobrano nową wersję Kaucjomat.GO",
                            actionLabel = "Zainstaluj",
                            withDismissAction = true,
                            duration = SnackbarDuration.Indefinite,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            onInstallDownloadedUpdate()
                        } else {
                            onDismissUpdateBanner()
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = updateSnackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            KaucjomatBottomBar(
                                currentRoute = currentTabRoute,
                                onNavigate = { destination ->
                                    selectTab(destination.ordinal)
                                },
                                onSwipeStep = { delta ->
                                    selectTab(pagerState.currentPage + delta)
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    KaucjomatNavHost(
                        navController = navController,
                        pagerState = pagerState,
                        tabHistory = tabHistory,
                        exitGuard = exitGuard,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = onToggleDarkTheme,
                        pendingNotificationMachineId = pendingNotificationMachineId,
                        onNotificationMachineConsumed = onNotificationMachineConsumed,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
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
