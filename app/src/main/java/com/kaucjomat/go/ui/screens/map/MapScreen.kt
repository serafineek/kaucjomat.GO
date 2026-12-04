package com.kaucjomat.go.ui.screens.map

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kaucjomat.go.data.local.SampleMachines
import com.kaucjomat.go.data.repository.AppRepositories
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MapFilter
import com.kaucjomat.go.domain.model.UserSession
import com.kaucjomat.go.domain.usecase.filterMachines
import com.kaucjomat.go.location.DEFAULT_USER_LOCATION
import com.kaucjomat.go.location.LOCATION_PERMISSIONS
import com.kaucjomat.go.location.LocationTracker
import com.kaucjomat.go.location.hasLocationPermission
import com.kaucjomat.go.ui.components.MapLibreMapView
import com.kaucjomat.go.ui.components.MapSearchAndFilters
import com.kaucjomat.go.ui.components.MachinePhotoDialog
import com.kaucjomat.go.ui.components.MachinePreviewSheet
import com.kaucjomat.go.ui.theme.KaucjomatGoTheme
import com.kaucjomat.go.ui.util.openExternalNavigation
import kotlinx.coroutines.launch

/**
 * Główny ekran mapy z lokalizacją użytkownika oraz przyciskiem centrowania GPS.
 */
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onOpenMachineDetails: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var hasPermission by remember {
        mutableStateOf(if (isPreview) false else hasLocationPermission(context))
    }
    var userLocation by remember { mutableStateOf(DEFAULT_USER_LOCATION) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var machines by remember {
        mutableStateOf(SampleMachines.withDistancesFrom(DEFAULT_USER_LOCATION))
    }
    var selectedMachineId by remember { mutableStateOf<Long?>(machines.firstOrNull()?.id) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(MapFilter.ALL) }
    var photoPreviewMachine by remember { mutableStateOf<Machine?>(null) }
    val session by if (isPreview) {
        remember { mutableStateOf(UserSession()) }
    } else {
        AppRepositories.authRepository.session.collectAsState()
    }

    val filteredMachines = remember(machines, searchQuery, selectedFilter) {
        filterMachines(
            machines = machines,
            query = searchQuery,
            filter = selectedFilter,
        )
    }
    val selectedMachine = remember(filteredMachines, selectedMachineId) {
        filteredMachines.firstOrNull { it.id == selectedMachineId }
    }
    val gpsFabBottomPadding by animateDpAsState(
        targetValue = if (selectedMachine != null) 224.dp else 16.dp,
        label = "gpsFabBottomPadding",
    )

    val locationTracker = remember(context) {
        if (isPreview) null else LocationTracker(context)
    }

    fun refreshAndCenterGps(showConfirmation: Boolean) {
        locationTracker?.fetchCurrentLocation(
            onLocationResult = { freshLocation ->
                userLocation = freshLocation
                recenterTrigger++
                if (showConfirmation) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Wycentrowano mapę na Twojej lokalizacji GPS")
                    }
                }
            },
            onError = {
                recenterTrigger++
                if (showConfirmation) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Wycentrowano mapę na domyślnej lokalizacji")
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
            refreshAndCenterGps(showConfirmation = true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Brak uprawnień lokalizacji — użyto widoku domyślnego")
            }
        }
    }

    LaunchedEffect(userLocation, isPreview) {
        if (!isPreview) {
            AppRepositories.machineRepository
                .observeMachines(userLocation)
                .collect { loaded ->
                    machines = loaded
                    if (selectedMachineId == null || loaded.none { it.id == selectedMachineId }) {
                        selectedMachineId = loaded.firstOrNull()?.id
                    }
                }
        }
    }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            if (hasPermission) {
                refreshAndCenterGps(showConfirmation = false)
            } else {
                permissionLauncher.launch(LOCATION_PERMISSIONS)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isPreview) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Podgląd mapy MapLibre + GPS",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            MapLibreMapView(
                centerLocation = userLocation,
                hasLocationPermission = hasPermission,
                recenterTrigger = recenterTrigger,
                isDarkTheme = isDarkTheme,
                machines = filteredMachines,
                selectedMachineId = selectedMachineId,
                onMachineSelected = { id ->
                    selectedMachineId = id
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            MapSearchAndFilters(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                selectedFilter = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                avatarInitials = session.initials,
            )
            if (filteredMachines.isEmpty()) {
                Surface(
                    modifier = Modifier.padding(top = 6.dp),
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
        }

        FloatingActionButton(
            onClick = {
                if (hasPermission) {
                    refreshAndCenterGps(showConfirmation = true)
                } else {
                    permissionLauncher.launch(LOCATION_PERMISSIONS)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = gpsFabBottomPadding),
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Icon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = "Centruj na GPS",
            )
        }

        AnimatedVisibility(
            visible = selectedMachine != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            selectedMachine?.let { machine ->
                MachinePreviewSheet(
                    machine = machine,
                    onOpenDetails = { onOpenMachineDetails(it.id) },
                    onPhotoClick = { photoPreviewMachine = it },
                    onNavigateClick = { target ->
                        if (!openExternalNavigation(context, target)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Brak aplikacji do obsługi map")
                            }
                        }
                    },
                    onDismiss = { selectedMachineId = null },
                )
            }
        }

        photoPreviewMachine?.let { machine ->
            MachinePhotoDialog(
                machine = machine,
                onDismiss = { photoPreviewMachine = null },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (selectedMachine != null) 232.dp else 84.dp, start = 16.dp, end = 16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    KaucjomatGoTheme {
        MapScreen()
    }
}
