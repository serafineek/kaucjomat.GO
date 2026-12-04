package com.kaucjomat.go.ui.components

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kaucjomat.go.domain.model.Machine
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
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val DEFAULT_MAPLIBRE_ZOOM = 14.5
private const val MACHINES_SOURCE_ID = "kaucjomat-machines-source"
private const val MACHINES_LAYER_ID = "kaucjomat-machines-layer"
private const val PROP_MACHINE_ID = "machine_id"
private const val PROP_PIN_IMAGE_ID = "pin_image_id"

/**
 * Widok wektorowej mapy MapLibre z warstwą GPS oraz pinezkami statusów kaucjomatów.
 */
@Composable
fun MapLibreMapView(
    centerLocation: UserLocation,
    hasLocationPermission: Boolean,
    recenterTrigger: Int,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    machines: List<Machine> = emptyList(),
    selectedMachineId: Long? = null,
    onMachineSelected: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMachineSelected by rememberUpdatedState(onMachineSelected)

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    val styleUrl = MapLibreStyle.styleUrl(isDarkTheme)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(centerLocation.latitude, centerLocation.longitude))
                .zoom(DEFAULT_MAPLIBRE_ZOOM)
                .build()
            map.addOnMapClickListener { latLng ->
                val screenPoint = map.projection.toScreenLocation(latLng)
                val hits = map.queryRenderedFeatures(screenPoint, MACHINES_LAYER_ID)
                val clickedId = hits.firstOrNull()?.getNumberProperty(PROP_MACHINE_ID)?.toLong()
                if (clickedId != null) {
                    currentOnMachineSelected(clickedId)
                    true
                } else {
                    false
                }
            }
        }
    }

    LaunchedEffect(mapLibreMap, styleUrl, hasLocationPermission) {
        val map = mapLibreMap ?: return@LaunchedEffect
        loadedStyle = null
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            updateLocationComponent(
                map = map,
                style = style,
                hasPermission = hasLocationPermission,
                context = context,
            )
            loadedStyle = style
        }
    }

    LaunchedEffect(loadedStyle, machines, selectedMachineId) {
        val style = loadedStyle ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect
        renderMachinePins(
            context = context,
            style = style,
            machines = machines,
            selectedMachineId = selectedMachineId,
        )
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

private fun renderMachinePins(
    context: Context,
    style: Style,
    machines: List<Machine>,
    selectedMachineId: Long?,
) {
    val features = machines.map { machine ->
        val isSelected = machine.id == selectedMachineId
        val imageId = MachinePinRenderer.pinImageId(machine, isSelected)
        if (style.getImage(imageId) == null) {
            style.addImage(
                imageId,
                MachinePinRenderer.renderPinBitmap(
                    context = context,
                    machine = machine,
                    isSelected = isSelected,
                ),
            )
        }
        Feature.fromGeometry(Point.fromLngLat(machine.longitude, machine.latitude)).apply {
            addNumberProperty(PROP_MACHINE_ID, machine.id)
            addStringProperty(PROP_PIN_IMAGE_ID, imageId)
        }
    }

    val collection = FeatureCollection.fromFeatures(features)
    val existingSource = style.getSourceAs<GeoJsonSource>(MACHINES_SOURCE_ID)
    if (existingSource != null) {
        existingSource.setGeoJson(collection)
    } else {
        style.addSource(GeoJsonSource(MACHINES_SOURCE_ID, collection))
    }

    if (style.getLayer(MACHINES_LAYER_ID) == null) {
        val symbolLayer = SymbolLayer(MACHINES_LAYER_ID, MACHINES_SOURCE_ID).withProperties(
            PropertyFactory.iconImage(Expression.get(PROP_PIN_IMAGE_ID)),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
        )
        style.addLayer(symbolLayer)
    }
}

@SuppressLint("MissingPermission")
private fun updateLocationComponent(
    map: MapLibreMap,
    style: Style,
    hasPermission: Boolean,
    context: Context,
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
