package com.kaucjomat.go.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.kaucjomat.go.data.local.LearnedPhotoCache
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import com.kaucjomat.go.domain.model.RoutePoint
import com.kaucjomat.go.location.UserLocation
import com.kaucjomat.go.ui.util.MachinePhotoFallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val DEFAULT_MAPLIBRE_ZOOM = 13.8
private const val CLUSTER_MAX_ZOOM = 14
private const val CLUSTER_RADIUS_PX = 52
private const val MACHINES_SOURCE_ID = "kaucjomat-machines-source"
private const val MACHINES_LAYER_ID = "kaucjomat-machines-layer"
private const val CLUSTER_HALO_LAYER_ID = "kaucjomat-cluster-halo-layer"
private const val CLUSTER_CIRCLES_LAYER_ID = "kaucjomat-cluster-circles-layer"
private const val CLUSTER_COUNT_LAYER_ID = "kaucjomat-cluster-count-layer"
private const val ROUTE_SOURCE_ID = "kaucjomat-route-source"
private const val ROUTE_LAYER_ID = "kaucjomat-route-layer"
private const val PROP_MACHINE_ID = "machine_id"
private const val PROP_PIN_IMAGE_ID = "pin_image_id"
private const val PROP_IS_WORKING = "is_working"
private const val PROP_IS_ALMOST = "is_almost"
private const val PROP_CLUSTER_WORKING = "working_count"
private const val PROP_CLUSTER_ALMOST = "almost_count"

/**
 * Widok wektorowej mapy MapLibre z auto-centrowaniem GPS, linią trasy oraz pinezkami ze zdjęciem.
 */
@Composable
fun MapLibreMapView(
    centerLocation: UserLocation,
    hasLocationPermission: Boolean,
    hasGpsFix: Boolean,
    recenterTrigger: Int,
    modifier: Modifier = Modifier,
    initialCameraLocation: UserLocation = centerLocation,
    initialZoom: Double = DEFAULT_MAPLIBRE_ZOOM,
    allowInitialAutoCenterOnGps: Boolean = true,
    onInitialAutoCenterConsumed: () -> Unit = {},
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    machines: List<Machine> = emptyList(),
    selectedMachineId: Long? = null,
    routePoints: List<RoutePoint> = emptyList(),
    routeFocusTrigger: Int = 0,
    searchFocusPoints: List<RoutePoint> = emptyList(),
    searchFocusTrigger: Int = 0,
    onMachineSelected: (Long) -> Unit = {},
    onMapMovedByUser: (UserLocation) -> Unit = {},
    onCameraIdle: (UserLocation, Double) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMachineSelected by rememberUpdatedState(onMachineSelected)
    val currentOnMapMovedByUser by rememberUpdatedState(onMapMovedByUser)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)
    val currentOnInitialAutoCenterConsumed by rememberUpdatedState(onInitialAutoCenterConsumed)

    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        // TextureView zapewnia płynne przesuwanie mapy w animacjach przejść i HorizontalPager bez artefaktów SurfaceView
        val options = MapLibreMapOptions.createFromAttributes(context).textureMode(true)
        MapView(context, options).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    var isDisposed by remember { mutableStateOf(false) }
    var hasAutoCenteredOnGps by remember { mutableStateOf(!allowInitialAutoCenterOnGps) }
    var lastHandledRecenterTrigger by remember { mutableIntStateOf(recenterTrigger) }
    var lastHandledRouteFocusTrigger by remember { mutableIntStateOf(routeFocusTrigger) }
    var lastHandledSearchFocusTrigger by remember { mutableIntStateOf(searchFocusTrigger) }
    var isUserGestureMove by remember { mutableStateOf(false) }
    val machinePinPhotos = remember { mutableStateMapOf<Long, Bitmap>() }
    val fallbackBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }
    val loadedSourceKeys = remember { mutableStateMapOf<Long, String>() }
    var photoRevision by remember { mutableIntStateOf(0) }
    val styleUrl = MapLibreStyle.styleUrl(isDarkTheme)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            if (isDisposed) return@getMapAsync
            mapLibreMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(initialCameraLocation.latitude, initialCameraLocation.longitude))
                .zoom(initialZoom)
                .build()
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    isUserGestureMove = true
                }
            }
            map.addOnCameraIdleListener {
                val target = map.cameraPosition.target
                if (target != null) {
                    val loc = UserLocation(target.latitude, target.longitude)
                    currentOnCameraIdle(loc, map.cameraPosition.zoom)
                    if (isUserGestureMove) {
                        isUserGestureMove = false
                        currentOnMapMovedByUser(loc)
                    }
                }
            }
            map.addOnMapClickListener { latLng ->
                val screenPoint = map.projection.toScreenLocation(latLng)
                val hits = map.queryRenderedFeatures(screenPoint, MACHINES_LAYER_ID)
                val clickedId = hits.firstOrNull()?.getNumberProperty(PROP_MACHINE_ID)?.toLong()
                if (clickedId != null) {
                    currentOnMachineSelected(clickedId)
                    return@addOnMapClickListener true
                }

                val clusterHits = map.queryRenderedFeatures(screenPoint, CLUSTER_CIRCLES_LAYER_ID)
                val clusterFeature = clusterHits.firstOrNull() ?: return@addOnMapClickListener false
                val clusterPoint = clusterFeature.geometry() as? Point ?: return@addOnMapClickListener false
                val source = map.style?.getSourceAs<GeoJsonSource>(MACHINES_SOURCE_ID)
                    ?: return@addOnMapClickListener false
                val expansionZoom = runCatching {
                    source.getClusterExpansionZoom(clusterFeature).toDouble()
                }.getOrElse { map.cameraPosition.zoom + 1.6 }
                val targetZoom = maxOf(expansionZoom + 0.35, map.cameraPosition.zoom + 1.2)
                    .coerceAtMost(18.0)
                map.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(clusterPoint.latitude(), clusterPoint.longitude()))
                            .zoom(targetZoom)
                            .build(),
                    ),
                    500,
                )
                true
            }
        }
    }

    LaunchedEffect(mapLibreMap, styleUrl) {
        val map = mapLibreMap ?: return@LaunchedEffect
        loadedStyle = null
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            if (isDisposed) return@setStyle
            loadedStyle = style
        }
    }

    LaunchedEffect(mapLibreMap, loadedStyle, hasLocationPermission) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        if (isDisposed || !style.isFullyLoaded) return@LaunchedEffect
        updateLocationComponent(
            map = map,
            style = style,
            hasPermission = hasLocationPermission,
            context = context,
        )
    }

    // Natychmiastowe centrowanie mapy przy pierwszym odczycie GPS (jeśli nie przywracamy stanu) oraz przy kliknięciu GPS
    LaunchedEffect(mapLibreMap, hasGpsFix, recenterTrigger, centerLocation, allowInitialAutoCenterOnGps) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val shouldCenterInitial = allowInitialAutoCenterOnGps && hasGpsFix && !hasAutoCenteredOnGps
        val shouldCenterManual = recenterTrigger != lastHandledRecenterTrigger
        if (shouldCenterInitial || shouldCenterManual) {
            if (shouldCenterInitial) {
                hasAutoCenteredOnGps = true
                currentOnInitialAutoCenterConsumed()
            }
            lastHandledRecenterTrigger = recenterTrigger
            val targetPosition = CameraPosition.Builder()
                .target(LatLng(centerLocation.latitude, centerLocation.longitude))
                .zoom(DEFAULT_MAPLIBRE_ZOOM)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(targetPosition), 650)
        }
    }

    LaunchedEffect(machines, selectedMachineId) {
        if (machines.isEmpty()) return@LaunchedEffect
        // Współdzielony singleton Coil ImageLoader (brak wycieku pul wątków i cache przy kliknięciach pinezek)
        val imageLoader = context.imageLoader

        // Wczytaj wyłącznie unikalne ikony zapasowe dla używanych sieci w wątku roboczym (zero blokowania Main)
        val existingFallbackKeys = fallbackBitmaps.keys.toSet()
        val decodedFallbacks = withContext(Dispatchers.Default) {
            val distinctFallbacks = machines.map { MachinePhotoFallback.drawableResFor(it) }.distinct()
            distinctFallbacks.mapNotNull { fallbackRes ->
                if (fallbackRes in existingFallbackKeys) {
                    null
                } else {
                    val bmp = runCatching {
                        ContextCompat.getDrawable(context, fallbackRes)?.toBitmap(96, 96)
                    }.getOrNull()
                    bmp?.let { fallbackRes to it }
                }
            }
        }
        if (decodedFallbacks.isNotEmpty()) {
            decodedFallbacks.forEach { (resId, bmp) -> fallbackBitmaps[resId] = bmp }
            photoRevision++
        }

        // Snapshot stanu na wątku głównym przed wejściem na Dispatchers.IO
        val loadedKeysSnapshot = loadedSourceKeys.toMap()

        // Ładuj bitmapy wyłącznie dla najbliższych 36 punktów i wybranego (zero zapytań do Google API w tle)
        val priorityTargets = (machines.take(36) + listOfNotNull(machines.firstOrNull { it.id == selectedMachineId }))
            .distinctBy { it.id }

        coroutineScope {
            priorityTargets.map { machine ->
                async(Dispatchers.IO) {
                    val resolvedUrl = machine.photoUrl?.takeIf { it.isNotBlank() && !it.contains("key=") }
                        ?: LearnedPhotoCache.getLearnedPhotoUri(machine.id)
                        ?: return@async null

                    if (loadedKeysSnapshot[machine.id] == resolvedUrl) return@async null

                    val loadedBitmap = runCatching {
                        val request = ImageRequest.Builder(context)
                            .data(resolvedUrl)
                            .allowHardware(false)
                            .size(120, 120)
                            .build()
                        val result = imageLoader.execute(request)
                        val drawable = (result as? SuccessResult)?.drawable
                        (drawable as? BitmapDrawable)?.bitmap ?: drawable?.toBitmap(120, 120)
                    }.getOrNull() ?: return@async null

                    Triple(machine.id, resolvedUrl, loadedBitmap)
                }
            }.awaitAll()
                .filterNotNull()
                .forEach { (machineId, resolvedUrl, loadedBitmap) ->
                    machinePinPhotos[machineId] = loadedBitmap
                    loadedSourceKeys[machineId] = resolvedUrl
                    photoRevision++
                }
        }
    }

    LaunchedEffect(loadedStyle, machines, selectedMachineId, photoRevision) {
        val style = loadedStyle ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect
        renderMachinePins(
            context = context,
            style = style,
            machines = machines,
            selectedMachineId = selectedMachineId,
            machinePinPhotos = machinePinPhotos,
            fallbackBitmaps = fallbackBitmaps,
        )
    }

    LaunchedEffect(loadedStyle, routePoints) {
        val style = loadedStyle ?: return@LaunchedEffect
        if (!style.isFullyLoaded) return@LaunchedEffect
        renderRouteLine(style = style, routePoints = routePoints)
    }

    LaunchedEffect(mapLibreMap, routeFocusTrigger, routePoints) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (routeFocusTrigger != lastHandledRouteFocusTrigger && routePoints.size >= 2) {
            lastHandledRouteFocusTrigger = routeFocusTrigger
            val boundsBuilder = LatLngBounds.Builder()
            routePoints.forEach { pt -> boundsBuilder.include(LatLng(pt.latitude, pt.longitude)) }
            val paddingPx = (64f * context.resources.displayMetrics.density).toInt()
            runCatching {
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), paddingPx), 700)
            }
        }
    }

    LaunchedEffect(mapLibreMap, searchFocusTrigger, searchFocusPoints) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (searchFocusTrigger == lastHandledSearchFocusTrigger || searchFocusPoints.isEmpty()) return@LaunchedEffect
        lastHandledSearchFocusTrigger = searchFocusTrigger
        val distinctPts = searchFocusPoints.distinctBy { "${it.latitude}|${it.longitude}" }
        runCatching {
            if (distinctPts.size == 1) {
                val target = distinctPts.first()
                val position = CameraPosition.Builder()
                    .target(LatLng(target.latitude, target.longitude))
                    .zoom(15.2)
                    .build()
                map.animateCamera(CameraUpdateFactory.newCameraPosition(position), 650)
            } else {
                val boundsBuilder = LatLngBounds.Builder()
                distinctPts.forEach { pt -> boundsBuilder.include(LatLng(pt.latitude, pt.longitude)) }
                val paddingPx = (80f * context.resources.displayMetrics.density).toInt()
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), paddingPx), 650)
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var isStarted = false
        var isResumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (!isStarted) {
                        mapView.onStart()
                        isStarted = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isResumed) {
                        mapView.onResume()
                        isResumed = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (isResumed) {
                        mapView.onPause()
                        isResumed = false
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isStarted) {
                        mapView.onStop()
                        isStarted = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDisposed = true
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isResumed) {
                runCatching { mapView.onPause() }
                isResumed = false
            }
            if (isStarted) {
                runCatching { mapView.onStop() }
                isStarted = false
            }
            runCatching { mapView.onDestroy() }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
    )
}

private suspend fun renderMachinePins(
    context: Context,
    style: Style,
    machines: List<Machine>,
    selectedMachineId: Long?,
    machinePinPhotos: Map<Long, Bitmap>,
    fallbackBitmaps: Map<Int, Bitmap>,
) {
    val pendingBitmaps = LinkedHashMap<String, Bitmap>()

    val specs = withContext(Dispatchers.Default) {
        val detailedIds = (machines.take(36).map { it.id } + listOfNotNull(selectedMachineId)).toSet()
        machines.map { machine ->
            val isSelected = machine.id == selectedMachineId
            val resolvedPhoto = machinePinPhotos[machine.id]
            val fallbackRes = MachinePhotoFallback.drawableResFor(machine)
            val fallbackPhoto = fallbackBitmaps[fallbackRes]
            val useDetailed = isSelected || machine.id in detailedIds || resolvedPhoto != null
            val imageId = if (useDetailed) {
                "${MachinePinRenderer.pinImageId(machine, isSelected, resolvedPhoto != null)}_${resolvedPhoto?.generationId ?: 0}_fb$fallbackRes"
            } else {
                MachinePinRenderer.compactPinImageId(fallbackRes, machine.status)
            }
            Triple(machine, imageId, Triple(useDetailed, isSelected, resolvedPhoto ?: fallbackPhoto))
        }
    }
    if (!style.isFullyLoaded) return

    val missingSpecs = specs.filter { (_, imageId, _) -> style.getImage(imageId) == null }
        .distinctBy { (_, imageId, _) -> imageId }

    if (missingSpecs.isNotEmpty()) {
        val rendered = withContext(Dispatchers.Default) {
            missingSpecs.map { (machine, imageId, meta) ->
                val (useDetailed, isSelected, iconBmp) = meta
                val bmp = if (useDetailed) {
                    MachinePinRenderer.renderPinBitmap(
                        context = context,
                        machine = machine,
                        isSelected = isSelected,
                        photoBitmap = iconBmp,
                    )
                } else {
                    MachinePinRenderer.renderCompactPinBitmap(
                        context = context,
                        status = machine.status,
                        iconBitmap = iconBmp,
                    )
                }
                imageId to bmp
            }
        }
        rendered.forEach { (id, bmp) -> pendingBitmaps[id] = bmp }
    }
    if (!style.isFullyLoaded) return

    pendingBitmaps.forEach { (id, bmp) ->
        if (style.getImage(id) == null) {
            style.addImage(id, bmp)
        }
    }

    val collection = withContext(Dispatchers.Default) {
        val features = ArrayList<Feature>(specs.size)
        specs.forEach { (machine, imageId, _) ->
            features.add(
                Feature.fromGeometry(Point.fromLngLat(machine.longitude, machine.latitude)).apply {
                    addNumberProperty(PROP_MACHINE_ID, machine.id)
                    addStringProperty(PROP_PIN_IMAGE_ID, imageId)
                    addNumberProperty(PROP_IS_WORKING, if (machine.status == MachineStatus.WORKING) 1 else 0)
                    addNumberProperty(PROP_IS_ALMOST, if (machine.status == MachineStatus.ALMOST_FULL) 1 else 0)
                },
            )
        }
        FeatureCollection.fromFeatures(features)
    }
    if (!style.isFullyLoaded) return
    val existingSource = style.getSourceAs<GeoJsonSource>(MACHINES_SOURCE_ID)
    if (existingSource != null) {
        existingSource.setGeoJson(collection)
    } else {
        val clusterOptions = GeoJsonOptions()
            .withCluster(true)
            .withClusterMaxZoom(CLUSTER_MAX_ZOOM)
            .withClusterRadius(CLUSTER_RADIUS_PX)
            .withClusterMinPoints(2)
            .withClusterProperty(
                PROP_CLUSTER_WORKING,
                Expression.sum(Expression.accumulated(), Expression.get(PROP_CLUSTER_WORKING)),
                Expression.get(PROP_IS_WORKING),
            )
            .withClusterProperty(
                PROP_CLUSTER_ALMOST,
                Expression.sum(Expression.accumulated(), Expression.get(PROP_CLUSTER_ALMOST)),
                Expression.get(PROP_IS_ALMOST),
            )
        style.addSource(GeoJsonSource(MACHINES_SOURCE_ID, collection, clusterOptions))
    }

    if (style.getLayer(MACHINES_LAYER_ID) == null) {
        val symbolLayer = SymbolLayer(MACHINES_LAYER_ID, MACHINES_SOURCE_ID)
            .withFilter(Expression.not(Expression.has("point_count")))
            .withProperties(
                PropertyFactory.iconImage(Expression.get(PROP_PIN_IMAGE_ID)),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
            )
        style.addLayer(symbolLayer)
    }

    // Inteligentny kolor klastra wg dostępności: zielony = są sprawne, bursztynowy = tylko prawie pełne, czerwony = wszystkie pełne/awaria
    val clusterColorExpression = Expression.switchCase(
        Expression.gt(Expression.get(PROP_CLUSTER_WORKING), Expression.literal(0)),
        Expression.step(
            Expression.get("point_count"),
            Expression.color(0xFF1B6D3D.toInt()),
            Expression.stop(10, Expression.color(0xFF13552F.toInt())),
            Expression.stop(30, Expression.color(0xFF0A3D20.toInt())),
        ),
        Expression.gt(Expression.get(PROP_CLUSTER_ALMOST), Expression.literal(0)),
        Expression.color(0xFFD97706.toInt()),
        Expression.color(0xFFBA1A1A.toInt()),
    )

    if (style.getLayer(CLUSTER_HALO_LAYER_ID) == null) {
        val haloLayer = CircleLayer(CLUSTER_HALO_LAYER_ID, MACHINES_SOURCE_ID)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleColor(clusterColorExpression),
                PropertyFactory.circleOpacity(0.24f),
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(24f),
                        Expression.stop(10, 28f),
                        Expression.stop(30, 33f),
                        Expression.stop(100, 38f),
                    ),
                ),
            )
        style.addLayer(haloLayer)
    }

    if (style.getLayer(CLUSTER_CIRCLES_LAYER_ID) == null) {
        val clusterCircleLayer = CircleLayer(CLUSTER_CIRCLES_LAYER_ID, MACHINES_SOURCE_ID)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.circleColor(clusterColorExpression),
                PropertyFactory.circleRadius(
                    Expression.step(
                        Expression.get("point_count"),
                        Expression.literal(18f),
                        Expression.stop(10, 22f),
                        Expression.stop(30, 26f),
                        Expression.stop(100, 30f),
                    ),
                ),
                PropertyFactory.circleStrokeWidth(2.5f),
                PropertyFactory.circleStrokeColor("#FFFFFF"),
            )
        style.addLayer(clusterCircleLayer)
    }

    if (style.getLayer(CLUSTER_COUNT_LAYER_ID) == null) {
        val clusterCountLayer = SymbolLayer(CLUSTER_COUNT_LAYER_ID, MACHINES_SOURCE_ID)
            .withFilter(Expression.has("point_count"))
            .withProperties(
                PropertyFactory.textField(
                    Expression.coalesce(
                        Expression.get("point_count_abbreviated"),
                        Expression.toString(Expression.get("point_count")),
                    ),
                ),
                PropertyFactory.textSize(13f),
                PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                PropertyFactory.textIgnorePlacement(true),
                PropertyFactory.textAllowOverlap(true),
            )
        style.addLayer(clusterCountLayer)
    }
}

private fun renderRouteLine(
    style: Style,
    routePoints: List<RoutePoint>,
) {
    val collection = if (routePoints.size >= 2) {
        val linePoints = routePoints.map { Point.fromLngLat(it.longitude, it.latitude) }
        FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(linePoints)))
    } else {
        FeatureCollection.fromFeatures(emptyList())
    }

    val existingSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
    if (existingSource != null) {
        existingSource.setGeoJson(collection)
    } else {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, collection))
    }

    if (style.getLayer(ROUTE_LAYER_ID) == null) {
        val lineLayer = LineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
            PropertyFactory.lineColor("#1B6D3D"),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            PropertyFactory.lineOpacity(0.9f),
        )
        if (style.getLayer(MACHINES_LAYER_ID) != null) {
            style.addLayerBelow(lineLayer, MACHINES_LAYER_ID)
        } else {
            style.addLayer(lineLayer)
        }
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
