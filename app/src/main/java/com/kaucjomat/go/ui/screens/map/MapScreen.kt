package com.kaucjomat.go.ui.screens.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.AppCompliancePrefs
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.local.distanceMetersBetween
import com.kaucjomat.go.data.remote.OsrmRouteRepository
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.ActiveNavigationRoute
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MapFilter
import com.kaucjomat.go.domain.model.RoutePoint
import com.kaucjomat.go.domain.model.TravelMode
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.domain.usecase.buildNearbyMachinesList
import com.kaucjomat.go.domain.usecase.buildSearchSuggestions
import com.kaucjomat.go.domain.usecase.filterMachines
import com.kaucjomat.go.domain.usecase.findNearestAvailableMachine
import com.kaucjomat.go.domain.usecase.sortMachinesAroundLocation
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.location.LOCATION_PERMISSIONS
import com.kaucjomat.go.location.LastLocationStore
import com.kaucjomat.go.location.LocationTracker
import com.kaucjomat.go.location.POLAND_CENTER_LOCATION
import com.kaucjomat.go.location.UserLocation
import com.kaucjomat.go.location.hasLocationPermission
import com.kaucjomat.go.location.hasPreciseLocationPermission
import com.kaucjomat.go.ui.components.ConnectedAuthDialog
import com.kaucjomat.go.ui.components.MachinePhotoDialog
import com.kaucjomat.go.ui.components.MachinePreviewSheet
import com.kaucjomat.go.ui.components.MapLibreMapView
import com.kaucjomat.go.ui.components.MapSearchAndFilters
import com.kaucjomat.go.ui.components.ProposeMachineDialog
import com.kaucjomat.go.ui.components.showLoginPromptSnackbar
import com.kaucjomat.go.data.repository.SupabaseMachinePhotoRepository
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.util.formatDistanceMeters
import com.kaucjomat.go.ui.util.formatDurationMinutes
import com.kaucjomat.go.ui.util.openExternalNavigation
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Główny ekran mapy z lokalizacją użytkownika, wbudowanym prowadzeniem po trasie
 * oraz przyciskiem centrowania GPS.
 */
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    sessionState: MapSessionState? = null,
    isActiveTab: Boolean = true,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    favoriteIds: Set<Long> = emptySet(),
    onToggleFavorite: (Long) -> Unit = {},
    requestedNavigationMachineId: Long? = null,
    onNavigationRequestConsumed: () -> Unit = {},
    onLocationResolved: (UserLocation) -> Unit = {},
    onMachinesLoaded: (List<Machine>) -> Unit = {},
    onOpenMachineDetails: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var hasPermission by remember {
        mutableStateOf(if (isPreview) false else hasLocationPermission(context))
    }
    val savedInitialLocation = remember(context, isPreview) {
        if (isPreview) DEFAULT_USER_LOCATION else LastLocationStore.loadSavedLocation(context)
    }
    val state = sessionState ?: rememberMapSessionState(
        initialLocation = savedInitialLocation ?: POLAND_CENTER_LOCATION,
        initialAreaMachines = if (isPreview) SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION) else emptyList(),
        initialHasLoadedMachinesOnce = isPreview,
    )

    var recenterTrigger by remember { mutableIntStateOf(0) }
    var routeFocusTrigger by remember { mutableIntStateOf(0) }
    var searchFocusPoints by remember { mutableStateOf<List<RoutePoint>>(emptyList()) }
    var searchFocusTrigger by remember { mutableIntStateOf(0) }

    val machines = remember(state.areaMachines, state.remoteSearchMachines) {
        if (state.remoteSearchMachines.isEmpty()) {
            state.areaMachines
        } else {
            val areaById = state.areaMachines.associateBy { it.id }
            (state.remoteSearchMachines + state.areaMachines).distinctBy { it.id }.map { item ->
                val fromArea = areaById[item.id]
                if (fromArea != null && item.distanceMeters == null) {
                    item.copy(distanceMeters = fromArea.distanceMeters)
                } else {
                    item
                }
            }
        }
    }
    var isMapSurfaceReady by remember { mutableStateOf(isPreview) }
    var routeJob by remember { mutableStateOf<Job?>(null) }
    var routeRequestSeq by remember { mutableIntStateOf(0) }
    var photoPreviewMachine by remember { mutableStateOf<Machine?>(null) }
    var showProposeDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var isSubmittingProposal by remember { mutableStateOf(false) }
    var proposalError by remember { mutableStateOf<String?>(null) }
    var communityNoticeDismissed by remember(context, isPreview) {
        mutableStateOf(if (isPreview) true else AppCompliancePrefs.isCommunityNoticeDismissed(context))
    }
    var isOffline by remember(context, isPreview) {
        mutableStateOf(if (isPreview) false else !hasActiveInternetConnection(context))
    }
    var machinesRefreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(context, isPreview) {
        if (isPreview) {
            onDispose {}
        } else {
            val mainHandler = Handler(Looper.getMainLooper())
            var disposed = false
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    mainHandler.post {
                        if (disposed) return@post
                        val wasOffline = isOffline
                        isOffline = false
                        if (wasOffline) {
                            AppRepositories.machineRepository.invalidateCache()
                            machinesRefreshTick++
                        }
                    }
                }

                override fun onLost(network: Network) {
                    val nowOffline = !hasActiveInternetConnection(context)
                    mainHandler.post {
                        if (disposed) return@post
                        isOffline = nowOffline
                    }
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    mainHandler.post {
                        if (disposed) return@post
                        val wasOffline = isOffline
                        isOffline = !connected
                        if (wasOffline && connected) {
                            AppRepositories.machineRepository.invalidateCache()
                            machinesRefreshTick++
                        }
                    }
                }
            }
            val registered = runCatching {
                cm?.registerDefaultNetworkCallback(callback)
                cm != null
            }.getOrDefault(false)
            onDispose {
                disposed = true
                if (registered) {
                    runCatching { cm?.unregisterNetworkCallback(callback) }
                }
            }
        }
    }

    val session by if (isPreview) {
        remember { mutableStateOf(UserSession()) }
    } else {
        AppRepositories.authRepository.session.collectAsState()
    }

    val filteredMachines = remember(machines, state.searchQuery, state.selectedFilter) {
        filterMachines(
            machines = machines,
            query = state.searchQuery,
            filter = state.selectedFilter,
        )
    }
    val searchSuggestions = remember(filteredMachines, state.searchQuery) {
        buildSearchSuggestions(
            machines = filteredMachines,
            query = state.searchQuery,
        )
    }
    val nearbyMachines = remember(filteredMachines) {
        buildNearbyMachinesList(machines = filteredMachines)
    }
    val selectedMachine = remember(filteredMachines, state.selectedMachineId) {
        filteredMachines.firstOrNull { it.id == state.selectedMachineId }
    }
    val density = LocalDensity.current
    var previewSheetHeightDp by remember { mutableStateOf(224.dp) }
    val gpsFabBottomPadding by animateDpAsState(
        targetValue = if (selectedMachine != null && state.activeRoute == null) {
            (previewSheetHeightDp + 12.dp).coerceAtLeast(216.dp)
        } else {
            16.dp
        },
        label = "gpsFabBottomPadding",
    )

    val locationTracker = remember(context) {
        if (isPreview) null else LocationTracker(context)
    }
    val photoRepository = remember(context) {
        if (isPreview) null else SupabaseMachinePhotoRepository(context)
    }

    BackHandler(enabled = isActiveTab && (state.activeRoute != null || state.isRouteLoading)) {
        routeRequestSeq++
        routeJob?.cancel()
        state.isRouteLoading = false
        state.pendingRouteTargetName = null
        state.activeRoute = null
    }

    BackHandler(enabled = isActiveTab && state.selectedMachineId != null && state.activeRoute == null) {
        state.selectedMachineId = null
    }

    DisposableEffect(locationTracker) {
        onDispose {
            routeRequestSeq++
            locationTracker?.cancel()
            routeJob?.cancel()
            state.isRouteLoading = false
            state.pendingRouteTargetName = null
        }
    }

    fun startRouteGuidance(target: Machine, mode: TravelMode = state.travelMode) {
        val requestId = ++routeRequestSeq
        state.travelMode = mode
        state.selectedMachineId = target.id
        state.userSelectedManually = true
        state.isRouteLoading = true
        state.pendingRouteTargetName = target.storeName
        routeJob?.cancel()
        routeJob = scope.launch {
            try {
                val route = OsrmRouteRepository.fetchRoute(
                    origin = state.userLocation,
                    destination = target,
                    mode = mode,
                )
                if (requestId == routeRequestSeq) {
                    state.activeRoute = route
                    routeFocusTrigger++
                }
            } finally {
                if (requestId == routeRequestSeq) {
                    state.isRouteLoading = false
                    state.pendingRouteTargetName = null
                }
            }
        }
    }

    fun refreshAndCenterGps(showConfirmation: Boolean, moveCamera: Boolean = true) {
        locationTracker?.fetchCurrentLocation(
            onLocationResult = { freshLocation ->
                LastLocationStore.saveLocation(context, freshLocation)
                state.userLocation = freshLocation
                state.hasGpsFix = true
                onLocationResolved(freshLocation)
                if (moveCamera) {
                    state.areaReferenceLocation = freshLocation
                    state.pannedCameraLocation = null
                    state.hasAutoCenteredOnGps = true
                    recenterTrigger++
                }
                val currentRoute = state.activeRoute
                if (currentRoute != null && moveCamera) {
                    startRouteGuidance(currentRoute.targetMachine, currentRoute.travelMode)
                }
                if (showConfirmation) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Wycentrowano mapę na Twojej lokalizacji GPS")
                    }
                }
            },
            onError = {
                if (moveCamera && (state.hasGpsFix || savedInitialLocation != null)) {
                    recenterTrigger++
                }
                if (showConfirmation) {
                    val hint = if (!hasPreciseLocationPermission(context)) {
                        "Włącz dokładną lokalizację (GPS) w ustawieniach aplikacji, aby precyzyjnie ustalić pozycję."
                    } else {
                        "Nie udało się jeszcze złapać sygnału GPS. Podejdź bliżej okna lub spróbuj ponownie za chwilę."
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar(hint)
                    }
                }
            },
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants.values.any { it }
        hasPermission = granted
        if (granted) {
            refreshAndCenterGps(showConfirmation = true, moveCamera = true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Brak uprawnień lokalizacji - użyto widoku domyślnego")
            }
        }
    }

    fun focusCameraOnSearchResults(targetList: List<Machine> = filteredMachines) {
        val first = targetList.firstOrNull() ?: return
        state.selectedMachineId = first.id
        searchFocusPoints = targetList
            .filter { distanceMetersBetween(first.latitude, first.longitude, it.latitude, it.longitude) <= 12_000 }
            .take(20)
            .ifEmpty { listOf(first) }
            .map { RoutePoint(it.latitude, it.longitude) }
        searchFocusTrigger++
    }

    LaunchedEffect(state.searchQuery, state.selectedFilter, isPreview) {
        if (isPreview) return@LaunchedEffect
        val trimmed = state.searchQuery.trim()
        if (trimmed.length >= 2) {
            state.hadSearchQuery = true
            val isSameRestoredQuery = trimmed == state.lastRemoteSearchQuery && state.remoteSearchMachines.isNotEmpty()
            if (!isSameRestoredQuery) {
                delay(420)
                val remoteHits = AppRepositories.machineRepository.searchRemoteMachines(
                    query = trimmed,
                    userLocation = state.areaReferenceLocation,
                )
                state.remoteSearchMachines = remoteHits
                state.lastRemoteSearchQuery = trimmed
                val mergedMachines = (remoteHits + state.areaMachines).distinctBy { it.id }
                if (!state.suppressAutoSearchFocus) {
                    val matches = filterMachines(mergedMachines, state.searchQuery, state.selectedFilter)
                    focusCameraOnSearchResults(matches)
                }
            }
        } else if (trimmed.isEmpty() && state.hadSearchQuery) {
            state.hadSearchQuery = false
            state.lastRemoteSearchQuery = ""
            state.remoteSearchMachines = emptyList()
            state.userSelectedManually = false
            recenterTrigger++
        }
    }

    LaunchedEffect(state.areaReferenceLocation, machinesRefreshTick, isPreview) {
        if (!isPreview) {
            AppRepositories.machineRepository
                .observeMachines(state.areaReferenceLocation)
                .collect { loaded ->
                    state.areaMachines = loaded
                    state.hasLoadedMachinesOnce = true
                    onMachinesLoaded(loaded)
                }
        }
    }

    LaunchedEffect(requestedNavigationMachineId) {
        val reqId = requestedNavigationMachineId ?: return@LaunchedEffect
        val target = machines.firstOrNull { it.id == reqId }
            ?: AppRepositories.machineRepository.getMachineById(reqId, state.userLocation)
        onNavigationRequestConsumed()
        if (target != null) {
            if (machines.none { it.id == target.id }) {
                state.remoteSearchMachines = (listOf(target) + state.remoteSearchMachines).distinctBy { it.id }
            }
            startRouteGuidance(target, state.travelMode)
        } else {
            snackbarHostState.showSnackbar("Nie znaleziono wybranego kaucjomatu do nawigacji.")
        }
    }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            // Pozwól na płynne narysowanie pierwszej klatki interfejsu przed montażem natywnego MapView
            withFrameNanos { }
            isMapSurfaceReady = true
            val hasRestoredView = state.lastCameraLocation != null ||
                state.selectedMachineId != null ||
                state.searchQuery.isNotBlank() ||
                state.activeRoute != null
            if (hasPermission) {
                if (!state.hasAutoCenteredOnGps && !hasRestoredView) {
                    refreshAndCenterGps(showConfirmation = false, moveCamera = true)
                } else if (!state.hasGpsFix) {
                    refreshAndCenterGps(showConfirmation = false, moveCamera = false)
                }
            } else if (!state.hasPromptedLocationPermission) {
                state.hasPromptedLocationPermission = true
                permissionLauncher.launch(LOCATION_PERMISSIONS)
            }
        }
    }

    val initialCameraLocation = remember(state) {
        state.lastCameraLocation ?: state.userLocation
    }
    val initialCameraZoom = remember(state, savedInitialLocation) {
        state.lastCameraZoom ?: if (savedInitialLocation != null) 13.8 else 5.8
    }
    val allowInitialAutoCenter = remember(state) {
        !state.hasAutoCenteredOnGps &&
            state.lastCameraLocation == null &&
            state.selectedMachineId == null &&
            state.searchQuery.isBlank() &&
            state.activeRoute == null
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isPreview || !isMapSurfaceReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                if (isPreview) {
                    Text(
                        text = "Podgląd mapy MapLibre + GPS",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            MapLibreMapView(
                centerLocation = state.userLocation,
                initialCameraLocation = initialCameraLocation,
                hasLocationPermission = hasPermission,
                hasGpsFix = state.hasGpsFix,
                recenterTrigger = recenterTrigger,
                initialZoom = initialCameraZoom,
                allowInitialAutoCenterOnGps = allowInitialAutoCenter,
                onInitialAutoCenterConsumed = { state.hasAutoCenteredOnGps = true },
                isDarkTheme = isDarkTheme,
                machines = filteredMachines,
                selectedMachineId = state.selectedMachineId,
                routePoints = state.activeRoute?.points.orEmpty(),
                routeFocusTrigger = routeFocusTrigger,
                searchFocusPoints = searchFocusPoints,
                searchFocusTrigger = searchFocusTrigger,
                onMachineSelected = { id ->
                    state.selectedMachineId = id
                    state.userSelectedManually = true
                },
                onMapMovedByUser = { center ->
                    state.pannedCameraLocation = center
                },
                onCameraIdle = { center, zoom ->
                    state.lastCameraLocation = center
                    state.lastCameraZoom = zoom
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val currentRoute = state.activeRoute
            if (currentRoute != null) {
                ActiveRouteBanner(
                    route = currentRoute,
                    selectedMode = state.travelMode,
                    isRecalculating = state.isRouteLoading,
                    onModeChange = { nextMode ->
                        if (nextMode != state.travelMode || state.isRouteLoading) {
                            startRouteGuidance(currentRoute.targetMachine, nextMode)
                        }
                    },
                    onOpenGoogleMaps = {
                        if (!openExternalNavigation(context, currentRoute.targetMachine, state.travelMode)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Brak aplikacji do obsługi map")
                            }
                        }
                    },
                    onStopNavigation = {
                        routeJob?.cancel()
                        state.isRouteLoading = false
                        state.pendingRouteTargetName = null
                        state.activeRoute = null
                    },
                )
            } else if (state.isRouteLoading) {
                RouteLoadingBanner(
                    targetName = state.pendingRouteTargetName,
                    mode = state.travelMode,
                    onCancel = {
                        routeJob?.cancel()
                        state.isRouteLoading = false
                        state.pendingRouteTargetName = null
                    },
                )
            } else {
                MapSearchAndFilters(
                    query = state.searchQuery,
                    onQueryChange = {
                        state.suppressAutoSearchFocus = false
                        state.searchQuery = it
                    },
                    selectedFilter = state.selectedFilter,
                    onFilterSelected = { state.selectedFilter = it },
                    isActiveTab = isActiveTab,
                    avatarInitials = session.initials,
                    suggestions = searchSuggestions,
                    nearbyMachines = nearbyMachines,
                    onSuggestionSelected = { machine ->
                        state.suppressAutoSearchFocus = true
                        state.selectedMachineId = machine.id
                        state.userSelectedManually = true
                        searchFocusPoints = listOf(RoutePoint(machine.latitude, machine.longitude))
                        searchFocusTrigger++
                    },
                    onFindNearestAvailable = {
                        val nearest = findNearestAvailableMachine(machines)
                        if (nearest == null) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Brak sprawnego kaucjomatu w pobliżu")
                            }
                        } else {
                            state.suppressAutoSearchFocus = true
                            state.searchQuery = ""
                            state.hadSearchQuery = false
                            state.lastRemoteSearchQuery = ""
                            state.selectedFilter = MapFilter.ALL
                            state.selectedMachineId = nearest.id
                            state.userSelectedManually = true
                            searchFocusPoints = listOf(RoutePoint(nearest.latitude, nearest.longitude))
                            searchFocusTrigger++
                            scope.launch {
                                val cleanCode = nearest.code.trimStart('#')
                                snackbarHostState.showSnackbar(
                                    "Wybrano najbliższy wolny: #$cleanCode (${nearest.fillPct}%)",
                                )
                            }
                        }
                    },
                    onSearchSubmit = {
                        if (state.searchQuery.trim().isNotEmpty()) {
                            state.hadSearchQuery = true
                            focusCameraOnSearchResults()
                        }
                    },
                )
                if (isOffline) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        shadowElevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Brak połączenia z internetem - sprawdź sieć",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    isOffline = !hasActiveInternetConnection(context)
                                    AppRepositories.machineRepository.invalidateCache()
                                    machinesRefreshTick++
                                },
                            ) {
                                Text(
                                    text = "Ponów",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                } else if (state.hasLoadedMachinesOnce && filteredMachines.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 2.dp,
                    ) {
                        Text(
                            text = "Brak kaucjomatów pasujących do filtra",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                val panned = state.pannedCameraLocation
                val showSearchAreaButton = panned != null &&
                    distanceMetersBetween(
                        state.areaReferenceLocation.latitude,
                        state.areaReferenceLocation.longitude,
                        panned.latitude,
                        panned.longitude,
                    ) >= 2_500
                AnimatedVisibility(
                    visible = showSearchAreaButton,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Surface(
                        onClick = {
                            val targetCenter = panned ?: return@Surface
                            state.areaReferenceLocation = targetCenter
                            state.pannedCameraLocation = null
                            val reordered = sortMachinesAroundLocation(
                                machines = state.areaMachines,
                                latitude = targetCenter.latitude,
                                longitude = targetCenter.longitude,
                            )
                            state.areaMachines = reordered
                            if (state.searchQuery.trim().isNotEmpty()) {
                                val firstInArea = filterMachines(reordered, state.searchQuery, state.selectedFilter).firstOrNull()
                                if (firstInArea != null) {
                                    state.selectedMachineId = firstInArea.id
                                    state.userSelectedManually = true
                                }
                            } else {
                                state.selectedMachineId = null
                                state.userSelectedManually = false
                            }
                            scope.launch {
                                snackbarHostState.showSnackbar("Zaktualizowano punkty w tym obszarze")
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TravelExplore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Szukaj w tym obszarze",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = gpsFabBottomPadding),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmallFloatingActionButton(
                onClick = {
                    if (!session.isAuthenticated) {
                        scope.launch {
                            showLoginPromptSnackbar(
                                snackbarHostState = snackbarHostState,
                                message = "Zaloguj się, aby zgłosić nowy kaucjomat.",
                                onOpenLogin = { showAuthDialog = true },
                            )
                        }
                    } else {
                        proposalError = null
                        showProposeDialog = true
                    }
                },
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddLocationAlt,
                    contentDescription = "Zgłoś brakujący kaucjomat",
                )
            }

            FloatingActionButton(
                onClick = {
                    if (hasPermission) {
                        refreshAndCenterGps(showConfirmation = true, moveCamera = true)
                    } else {
                        permissionLauncher.launch(LOCATION_PERMISSIONS)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = "Centruj na GPS",
                )
            }
        }

        AnimatedVisibility(
            visible = !communityNoticeDismissed && selectedMachine == null && state.activeRoute == null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 84.dp, bottom = 16.dp),
        ) {
            CommunityIntegrityBubble(
                onDismiss = {
                    communityNoticeDismissed = true
                    AppCompliancePrefs.dismissCommunityNotice(context)
                },
            )
        }

        AnimatedVisibility(
            visible = selectedMachine != null && state.activeRoute == null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            selectedMachine?.let { machine ->
                MachinePreviewSheet(
                    machine = machine,
                    modifier = Modifier.onSizeChanged { size ->
                        if (size.height > 0) {
                            previewSheetHeightDp = with(density) { size.height.toDp() }
                        }
                    },
                    isFavorite = favoriteIds.contains(machine.id),
                    onToggleFavorite = { target -> onToggleFavorite(target.id) },
                    onOpenDetails = { onOpenMachineDetails(it.id) },
                    onPhotoClick = { photoPreviewMachine = it },
                    onNavigateClick = { target ->
                        startRouteGuidance(target, state.travelMode)
                    },
                    onDismiss = { state.selectedMachineId = null },
                )
            }
        }

        photoPreviewMachine?.let { machine ->
            MachinePhotoDialog(
                machine = machine,
                onDismiss = { photoPreviewMachine = null },
            )
        }

        if (showProposeDialog) {
            ProposeMachineDialog(
                initialLocation = state.userLocation,
                isSubmitting = isSubmittingProposal,
                errorMessage = proposalError,
                onDismiss = { showProposeDialog = false },
                onSubmit = { storeName, address, lat, lng, openingHours, note, remotePhotoUrl, localPhotoUri ->
                    if (isSubmittingProposal) return@ProposeMachineDialog
                    isSubmittingProposal = true
                    proposalError = null
                    scope.launch {
                        val uploadedPhotoUrl = if (localPhotoUri != null && photoRepository != null) {
                            val uploadResult = photoRepository.uploadProposalPhoto(localPhotoUri)
                            if (uploadResult.isFailure) {
                                isSubmittingProposal = false
                                proposalError = uploadResult.exceptionOrNull()?.message
                                    ?: "Nie udało się wysłać zdjęcia zgłoszenia."
                                return@launch
                            }
                            uploadResult.getOrNull()
                        } else {
                            remotePhotoUrl?.takeIf { it.startsWith("https://") && !it.contains("key=") }
                        }

                        val result = AppRepositories.machineProposalRepository.submitProposal(
                            storeName = storeName,
                            address = address,
                            latitude = lat,
                            longitude = lng,
                            openingHours = openingHours,
                            note = note,
                            photoUrl = uploadedPhotoUrl,
                        )
                        isSubmittingProposal = false
                        result.onSuccess {
                            showProposeDialog = false
                            snackbarHostState.showSnackbar(
                                "Zgłoszenie wysłane! Kaucjomat pojawi się na mapie po akceptacji admina.",
                            )
                        }.onFailure { err ->
                            proposalError = err.message ?: "Nie udało się wysłać zgłoszenia."
                        }
                    }
                },
            )
        }

        if (showAuthDialog) {
            ConnectedAuthDialog(
                onDismiss = { showAuthDialog = false },
                onAuthenticated = {
                    showAuthDialog = false
                    proposalError = null
                    showProposeDialog = true
                },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = if (selectedMachine != null && state.activeRoute == null) {
                        gpsFabBottomPadding + 8.dp
                    } else {
                        84.dp
                    },
                    start = 16.dp,
                    end = 16.dp,
                ),
        )
    }
}

@Composable
private fun RouteLoadingBanner(
    targetName: String?,
    mode: TravelMode,
    onCancel: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wyznaczam trasę (${mode.label.lowercase()})...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (!targetName.isNullOrBlank()) {
                    Text(
                        text = targetName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Anuluj wyznaczanie trasy",
                )
            }
        }
    }
}

@Composable
private fun CommunityIntegrityBubble(
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp),
                    )
                }
                Text(
                    text = "Aplikacja działa dzięki społeczności",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Stan zapełnienia i dostępność kaucjomatów opierają się na aktywności społeczności. Poprawność mapy zależy w dużym stopniu od Twojej rzetelności i uczciwego korzystania z aplikacji.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 6.dp,
                    ),
                ) {
                    Text(
                        text = "Rozumiem",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveRouteBanner(
    route: ActiveNavigationRoute,
    selectedMode: TravelMode,
    isRecalculating: Boolean,
    onModeChange: (TravelMode) -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onStopNavigation: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (isRecalculating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Navigation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isRecalculating) {
                                "Przeliczam trasę (${selectedMode.label.lowercase()})..."
                            } else {
                                "Do celu: ${formatDistanceMeters(route.distanceMeters)} • ok. ${formatDurationMinutes(route.durationMinutes)}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = route.targetMachine.storeName +
                                if (route.isFallbackLine && !isRecalculating) " (linia prosta offline)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onStopNavigation) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Zakończ prowadzenie",
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedMode == TravelMode.WALK,
                    onClick = { onModeChange(TravelMode.WALK) },
                    label = { Text("Pieszo", maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.DirectionsWalk,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                FilterChip(
                    selected = selectedMode == TravelMode.DRIVE,
                    onClick = { onModeChange(TravelMode.DRIVE) },
                    label = { Text("Auto", maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
                OutlinedButton(
                    onClick = onOpenGoogleMaps,
                    modifier = Modifier.heightIn(min = 36.dp),
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Google Maps",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun hasActiveInternetConnection(context: Context): Boolean {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    KaucjomatGoTheme {
        MapScreen()
    }
}
