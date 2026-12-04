package com.kaucjomat.go.ui.components

import android.annotation.SuppressLint
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kaucjomat.go.location.UserLocation
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private const val DEFAULT_MAPLIBRE_ZOOM = 14.5

/**
 * Widok wektorowej mapy MapLibre z trybem jasnym/ciemnym, warstwą GPS i obsługą cyklu życia.
 */
@Composable
fun MapLibreMapView(
    centerLocation: UserLocation,
    hasLocationPermission: Boolean,
    recenterTrigger: Int,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    val styleUrl = MapLibreStyle.styleUrl(isDarkTheme)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(centerLocation.latitude, centerLocation.longitude))
                .zoom(DEFAULT_MAPLIBRE_ZOOM)
                .build()
        }
    }

    LaunchedEffect(mapLibreMap, styleUrl, hasLocationPermission) {
        val map = mapLibreMap ?: return@LaunchedEffect
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            updateLocationComponent(
                map = map,
                style = style,
                hasPermission = hasLocationPermission,
                context = context,
            )
        }
    }

    LaunchedEffect(mapLibreMap, recenterTrigger) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (recenterTrigger > 0) {
            val targetPosition = CameraPosition.Builder()
                .target(LatLng(centerLocation.latitude, centerLocation.longitude))
                .zoom(DEFAULT_MAPLIBRE_ZOOM)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(targetPosition), 600)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )
}

@SuppressLint("MissingPermission")
private fun updateLocationComponent(
    map: MapLibreMap,
    style: Style,
    hasPermission: Boolean,
    context: android.content.Context,
) {
    val locationComponent = map.locationComponent
    if (!hasPermission) {
        if (locationComponent.isLocationComponentActivated) {
            locationComponent.isLocationComponentEnabled = false
        }
        return
    }

    if (!locationComponent.isLocationComponentActivated) {
        val options = LocationComponentActivationOptions.builder(context, style).build()
        locationComponent.activateLocationComponent(options)
    }
    locationComponent.isLocationComponentEnabled = true
    locationComponent.cameraMode = CameraMode.NONE
    locationComponent.renderMode = RenderMode.COMPASS
}
