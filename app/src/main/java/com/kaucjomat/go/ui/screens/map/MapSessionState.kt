package com.kaucjomat.go.ui.screens.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kaucjomat.go.domain.model.ActiveNavigationRoute
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MapFilter
import com.kaucjomat.go.domain.model.TravelMode
import com.kaucjomat.go.location.UserLocation

/**
 * Trwały stan sesji mapy utrzymywany ponad grafem nawigacji,
 * dzięki czemu powrót z ekranu Szczegółów lub przełączenie zakładek
 * zachowuje pozycję kamery, zoom, wyszukiwanie, filtr, wybraną pinezkę i aktywną trasę.
 */
@Stable
class MapSessionState(
    initialLocation: UserLocation,
    initialAreaMachines: List<Machine> = emptyList(),
    initialHasLoadedMachinesOnce: Boolean = false,
) {
    var userLocation by mutableStateOf(initialLocation)
    var areaReferenceLocation by mutableStateOf(initialLocation)
    var pannedCameraLocation by mutableStateOf<UserLocation?>(null)
    var lastCameraLocation by mutableStateOf<UserLocation?>(null)
    var lastCameraZoom by mutableStateOf<Double?>(null)
    var hasGpsFix by mutableStateOf(false)
    var hasAutoCenteredOnGps by mutableStateOf(false)
    var hasPromptedLocationPermission by mutableStateOf(false)

    var searchQuery by mutableStateOf("")
    var lastRemoteSearchQuery by mutableStateOf("")
    var hadSearchQuery by mutableStateOf(false)
    var suppressAutoSearchFocus by mutableStateOf(false)
    var selectedFilter by mutableStateOf(MapFilter.ALL)

    var selectedMachineId by mutableStateOf<Long?>(null)
    var userSelectedManually by mutableStateOf(false)

    var areaMachines by mutableStateOf(initialAreaMachines)
    var remoteSearchMachines by mutableStateOf<List<Machine>>(emptyList())
    var hasLoadedMachinesOnce by mutableStateOf(initialHasLoadedMachinesOnce)

    var travelMode by mutableStateOf(TravelMode.WALK)
    var activeRoute by mutableStateOf<ActiveNavigationRoute?>(null)
    var isRouteLoading by mutableStateOf(false)
    var pendingRouteTargetName by mutableStateOf<String?>(null)

    fun applyMachineUpdate(updated: Machine) {
        areaMachines = if (areaMachines.any { it.id == updated.id }) {
            areaMachines.map { existing ->
                if (existing.id == updated.id) {
                    updated.copy(distanceMeters = updated.distanceMeters ?: existing.distanceMeters)
                } else {
                    existing
                }
            }
        } else {
            areaMachines
        }
        remoteSearchMachines = remoteSearchMachines.map { existing ->
            if (existing.id == updated.id) {
                updated.copy(distanceMeters = updated.distanceMeters ?: existing.distanceMeters)
            } else {
                existing
            }
        }
        val currentRoute = activeRoute
        if (currentRoute != null && currentRoute.targetMachine.id == updated.id) {
            activeRoute = currentRoute.copy(
                targetMachine = updated.copy(
                    distanceMeters = updated.distanceMeters ?: currentRoute.targetMachine.distanceMeters,
                ),
            )
        }
    }

    fun applyMachineDelete(removedId: Long) {
        areaMachines = areaMachines.filterNot { it.id == removedId }
        remoteSearchMachines = remoteSearchMachines.filterNot { it.id == removedId }
        if (selectedMachineId == removedId) {
            selectedMachineId = null
        }
        if (activeRoute?.targetMachine?.id == removedId) {
            activeRoute = null
        }
    }
}

@Composable
fun rememberMapSessionState(
    initialLocation: UserLocation,
    initialAreaMachines: List<Machine> = emptyList(),
    initialHasLoadedMachinesOnce: Boolean = false,
): MapSessionState = remember {
    MapSessionState(
        initialLocation = initialLocation,
        initialAreaMachines = initialAreaMachines,
        initialHasLoadedMachinesOnce = initialHasLoadedMachinesOnce,
    )
}
