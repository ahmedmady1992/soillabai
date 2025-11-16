package com.example.soillab.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import com.example.soillab.data.Borehole
import com.example.soillab.kml.*
// 🟢 (جديد) استيراد بيانات القطعة
import com.example.soillab.project.MeasurementSegment
import com.example.soillab.project.NamedArea
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.*
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.PolyUtil
import com.google.maps.android.compose.*
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.kml.KmlContainer
import com.google.maps.android.data.kml.KmlLayer
import com.google.maps.android.data.kml.KmlLineString
import com.google.maps.android.data.kml.KmlMultiGeometry
import com.google.maps.android.data.kml.KmlPlacemark
import com.google.maps.android.data.kml.KmlPoint
import com.google.maps.android.data.kml.KmlPolygon
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import com.google.maps.android.heatmaps.Gradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.util.Locale
import androidx.compose.ui.graphics.Color as ComposeColor

// 🟢 (احترافي) تجميع بيانات KML في كلاس
private data class KmlData(
    val stream: InputStream,
    val bounds: LatLngBounds?
)

fun computeCentroid(points: List<LatLng>): LatLng {
    val lat = points.map { it.latitude }.average()
    val lng = points.map { it.longitude }.average()
    return LatLng(lat, lng)
}

class BoreholeClusterItem(
    val borehole: Borehole,
    private val itemPosition: LatLng,
    private val itemTitle: String,
    private val itemSnippet: String
) : com.google.maps.android.clustering.ClusterItem {
    override fun getPosition(): LatLng = itemPosition
    override fun getTitle() = itemTitle
    override fun getSnippet() = itemSnippet
    override fun getZIndex(): Float? = 0f
}

// ... (دوال loadJsonFromRaw و getKmlBounds بدون تغيير) ...
suspend fun loadJsonFromRaw(context: Context, resId: Int): String? =
    withContext(Dispatchers.IO) {
        try {
            context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.e("MapSection", "Failed to read JSON from raw", e)
            null
        }
    }
private suspend fun getKmlBounds(container: KmlContainer?): LatLngBounds? = withContext(Dispatchers.Default) {
    container ?: return@withContext null
    val builder = LatLngBounds.builder()
    var hasPoints = false

    fun includeCoordinates(placemark: KmlPlacemark) {
        placemark.getGeometry()?.let { geometry ->
            when (val geo = geometry.getGeometryObject()) {
                is KmlPolygon -> {
                    geo.getOuterBoundaryCoordinates().forEach { builder.include(it); hasPoints = true }
                    geo.getInnerBoundaryCoordinates().forEach { inner ->
                        inner.forEach { latLng -> builder.include(latLng); hasPoints = true }
                    }
                }
                is KmlLineString -> {
                    geo.getGeometryObject().forEach { builder.include(it); hasPoints = true }
                }
                is KmlPoint -> {
                    builder.include(geo.getGeometryObject())
                    hasPoints = true
                }
                is KmlMultiGeometry -> {
                    geo.getGeometryObject().forEach { g ->
                        when (g) {
                            is KmlPolygon -> {
                                g.getOuterBoundaryCoordinates().forEach { builder.include(it); hasPoints = true }
                                g.getInnerBoundaryCoordinates().forEach { inner ->
                                    inner.forEach { latLng -> builder.include(latLng); hasPoints = true }
                                }
                            }
                            is KmlLineString -> {
                                g.getGeometryObject().forEach { builder.include(it); hasPoints = true }
                            }
                            is KmlPoint -> {
                                builder.include(g.getGeometryObject())
                                hasPoints = true
                            }
                        }
                    }
                }
            }
        }
    }
    container.getPlacemarks().forEach { includeCoordinates(it) }
    if (hasPoints) builder.build() else null
}

// -----------------------------------------------------------
// 🟢 (احترافي) تحديث توقيع MapSection
// -----------------------------------------------------------
@Composable
fun MapSection(
    boreholes: List<Borehole>,
    modifier: Modifier = Modifier,
    onBoreholeClick: (String) -> Unit,
    hasLocationPermission: Boolean,
    mapType: MapType,
    isMapStyleDark: Boolean,
    showHeatmap: Boolean,
    drawingMode: DrawingMode = DrawingMode.NONE,
    drawnPoints: List<LatLng> = emptyList(),
    totalDistance: Double = 0.0, // لا يزال مفيداً للملخص
    area: Double = 0.0,
    // 🟢 (جديد) استقبال بيانات القياس الاحترافية
    segments: List<MeasurementSegment> = emptyList(),
    radius: Double = 0.0,
    //
    namedAreas: List<NamedArea> = emptyList(),
    onAreaClick: (NamedArea) -> Unit = {},
    onAreaLongClick: (NamedArea) -> Unit,
    is3dMode: Boolean = false,
    kmlUri: Uri? = null,
    soilJsonRes: Int? = null,
    projectJsonRes: Int? = null,
    onMapClick: ((LatLng) -> Unit)? = null,
    onMapTouch: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val latestOnMapTouch by rememberUpdatedState(onMapTouch)

    // ... (الحالات الداخلية و LaunchedEffects بدون تغيير) ...
    var heatmapData by remember { mutableStateOf<List<WeightedLatLng>?>(null) }
    var clusterItems by remember { mutableStateOf<List<BoreholeClusterItem>?>(null) }
    var soilLayer by remember { mutableStateOf<GeoJsonLayer?>(null) }
    var projectLayer by remember { mutableStateOf<GeoJsonLayer?>(null) }
    var kmlError by remember { mutableStateOf<String?>(null) }
    var isLoadingKml by remember { mutableStateOf(false) }
    var activeKmlLayer by remember { mutableStateOf<KmlLayer?>(null) }
    val mapStyleOptions = if (isMapStyleDark) MapStyle.darkStyle() else MapStyle.lightStyle()

    LaunchedEffect(boreholes) {
        heatmapData = withContext(Dispatchers.Default) {
            boreholes.mapNotNull { b ->
                val lat = b.latitude ?: return@mapNotNull null
                val lng = b.longitude ?: return@mapNotNull null
                WeightedLatLng(LatLng(lat, lng), b.depth.coerceAtLeast(1.0))
            }
        }
        clusterItems = withContext(Dispatchers.Default) {
            boreholes.mapNotNull { b ->
                val lat = b.latitude ?: return@mapNotNull null
                val lng = b.longitude ?: return@mapNotNull null
                BoreholeClusterItem(b, LatLng(lat, lng), b.name, "اضغط للمزيد")
            }
        }
    }
    LaunchedEffect(soilJsonRes, projectJsonRes) {
        soilJsonRes?.let {
            loadJsonFromRaw(context, it)?.let { json ->
                soilLayer = GeoJsonLayer(null, JSONObject(json))
            }
        }
        projectJsonRes?.let {
            loadJsonFromRaw(context, it)?.let { json ->
                projectLayer = GeoJsonLayer(null, JSONObject(json))
            }
        }
    }

    val defaultLocation = LatLng(26.4207, 50.0888)
    val initialLocation = clusterItems?.firstOrNull()?.position ?: defaultLocation
    val cameraPositionState = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(initialLocation, 12f) }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnMapTouch(true)
                        waitForUpOrCancellation()
                        latestOnMapTouch(false)
                    }
                }
            }
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            onMapClick = { latLng -> onMapClick?.invoke(latLng) },
            onMapLongClick = { latLng ->
                val clickedArea = namedAreas.find { area ->
                    PolyUtil.containsLocation(latLng, area.points, false)
                }
                if (clickedArea != null) {
                    onAreaLongClick(clickedArea)
                }
            },
            properties = MapProperties(
                isBuildingEnabled = true,
                mapType = mapType,
                isMyLocationEnabled = hasLocationPermission,
                mapStyleOptions = mapStyleOptions
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = true,
                myLocationButtonEnabled = hasLocationPermission,
                compassEnabled = true,
                tiltGesturesEnabled = true,
                rotationGesturesEnabled = true
            )
        ) {
            // ... (MapEffect لـ 3dMode و Heatmap و Clustering و Layers بدون تغيير) ...
            MapEffect(is3dMode) { map ->
                val newTilt = if (is3dMode) 65f else 0f
                map.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.builder(map.cameraPosition)
                            .tilt(newTilt)
                            .build()
                    ),
                    1000,
                    null
                )
            }
            if(showHeatmap) {
                heatmapData?.let { data ->
                    var heatmapOverlay by remember { mutableStateOf<TileOverlay?>(null) }
                    MapEffect(data) { map ->
                        heatmapOverlay?.remove()
                        val provider = HeatmapTileProvider.Builder().weightedData(data).radius(50).opacity(0.7)
                            .gradient(Gradient(intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.GREEN, android.graphics.Color.YELLOW, android.graphics.Color.RED), floatArrayOf(0f,0.2f,0.6f,1f))).build()
                        heatmapOverlay = map.addTileOverlay(TileOverlayOptions().tileProvider(provider))
                    }
                    DisposableEffect(Unit) { onDispose { heatmapOverlay?.remove(); heatmapOverlay = null } }
                }
            }
            clusterItems?.let { items -> Clustering(items = items, onClusterItemClick = { onBoreholeClick(it.borehole.id); true }) }
            soilLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }
            projectLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }

            // -----------------------------------------------------------
            // 🟢 (احترافي) منطق رسم القياسات المحدث
            // -----------------------------------------------------------
            if (drawnPoints.isNotEmpty()) {

                // 1. رسم نقاط الرأس (Vertex Markers) لجميع الأوضاع
                if (drawingMode != DrawingMode.NONE) {
                    drawnPoints.forEachIndexed { index, point ->
                        Marker(
                            state = rememberMarkerState(position = point),
                            title = "النقطة ${index + 1}",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                            zIndex = 1.0f // فوق الخطوط
                        )
                    }
                }

                // 2. رسم الأشكال الهندسية والبيانات
                if (drawingMode == DrawingMode.POLYGON && drawnPoints.size >= 3) {
                    Polygon(points = drawnPoints, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                }
                // ----------------------------------------------------
                // 🟢 (احترافي) رسم أداة القياس المحسنة
                // ----------------------------------------------------
                else if (drawingMode == DrawingMode.MEASURE && drawnPoints.size >= 2) {
                    // رسم الخط الرئيسي
                    Polyline(points = drawnPoints, width = 3f, color = MaterialTheme.colorScheme.primary)

                    // رسم علامات منتصف القطعة مع الطول والاتجاه
                    segments.forEach { segment ->
                        Marker(
                            state = rememberMarkerState(position = segment.midpoint),
                            title = String.format(Locale.US, "%.1f م", segment.length),
                            snippet = String.format(Locale.US, "الاتجاه: %.1f°", segment.bearing),
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN),
                            alpha = 0.8f,
                            flat = true // مسطحة على الخريطة
                        )
                    }
                }
                // ----------------------------------------------------
                else if (drawingMode == DrawingMode.RECTANGLE && drawnPoints.size == 2) {
                    val point1 = drawnPoints[0]
                    val point2 = drawnPoints[1]
                    val point3 = LatLng(point1.latitude, point2.longitude)
                    val point4 = LatLng(point2.latitude, point1.longitude)
                    Polygon(
                        points = listOf(point1, point3, point2, point4),
                        strokeWidth = 3f,
                        fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        strokeColor = MaterialTheme.colorScheme.primary
                    )
                }
                // ----------------------------------------------------
                // 🟢 (مبتكر) رسم أداة الدائرة
                // ----------------------------------------------------
                else if (drawingMode == DrawingMode.CIRCLE && drawnPoints.size == 2) {
                    // رسم الدائرة
                    Circle(
                        center = drawnPoints[0],
                        radius = radius,
                        strokeWidth = 3f,
                        fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        strokeColor = MaterialTheme.colorScheme.primary
                    )
                    // رسم خط نصف القطر (متقطع)
                    Polyline(
                        points = drawnPoints,
                        width = 3f,
                        color = MaterialTheme.colorScheme.primary,
                        pattern = listOf(Dash(20f), Gap(10f))
                    )
                }
            }

            // ... (رسم المناطق المسماة (namedAreas) بدون تغيير) ...
            namedAreas.forEach { area ->
                Polygon(
                    points = area.points,
                    strokeWidth = 4f,
                    fillColor = ComposeColor(0x66FF0000),
                    strokeColor = ComposeColor(0xCCFF0000),
                    clickable = true,
                    onClick = { onAreaClick(area) }

                )
                Marker(
                    state = rememberMarkerState(position = area.centroid),
                    title = area.name,
                    snippet = String.format(Locale.US, "%.2f هكتار", area.areaHectares),
                    onClick = {
                        onAreaClick(area)
                        true
                    }
                )
            }

            // ... (MapEffect و DisposableEffect لتحميل KML بدون تغيير) ...
            MapEffect(kmlUri) { map ->
                activeKmlLayer?.removeLayerFromMap()
                activeKmlLayer = null

                if (kmlUri == null) {
                    isLoadingKml = false
                    return@MapEffect
                }

                isLoadingKml = true
                kmlError = null

                coroutineScope.launch {
                    val result = analyzeAdvancedKmzSafe(context, kmlUri) // 👈 IO Thread

                    if (result.status == KmlFileStatus.READY && result.cleanedKmlStream != null) {

                        val layer = withContext(Dispatchers.IO) { // 👈 IO Thread
                            try {
                                KmlLayer(map, result.cleanedKmlStream, context)
                            } catch (e: Exception) {
                                Log.e("MapSection", "Failed KML Layer creation on background thread", e)
                                null
                            }
                        }

                        // 👈 العودة إلى Main Thread (بواسطة coroutineScope.launch)
                        if (layer != null) {
                            layer.addLayerToMap()
                            activeKmlLayer = layer

                            val bounds = withContext(Dispatchers.Default) { // 👈 Default Thread
                                getKmlBounds(layer.getContainers()?.firstOrNull())
                            }

                            // 👈 العودة إلى Main Thread
                            bounds?.let {
                                map.animateCamera(CameraUpdateFactory.newLatLngBounds(it, 100))
                            }
                        } else {
                            kmlError = "Failed to parse KML layer."
                        }
                    } else {
                        kmlError = result.errors.joinToString("\n")
                    }
                    isLoadingKml = false
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    activeKmlLayer?.removeLayerFromMap()
                }
            }
        }

        // ... (مؤشر التحميل بدون تغيير) ...
        if (isLoadingKml) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    }

    kmlError?.let { error -> LaunchedEffect(error) { coroutineScope.launch { snackbarHostState.showSnackbar(error) } } }
    SnackbarHost(hostState = snackbarHostState)
}