package com.example.soillab.ui.map

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.soillab.data.Borehole
import com.example.soillab.kml.KmlFileStatus
import com.example.soillab.kml.analyzeAdvancedKmzSafe
import com.example.soillab.project.MeasurementSegment
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.BoreholeClusterItem
import com.example.soillab.ui.DrawingMode
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.kml.KmlLayer
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.ui.graphics.Color as ComposeColor

// 🟢 دالة مساعدة لحساب مركز المضلع لوضع الاسم
fun getCenterOfPolygon(points: List<LatLng>): LatLng {
    if (points.isEmpty()) return LatLng(0.0, 0.0)
    var lat = 0.0
    var lng = 0.0
    points.forEach {
        lat += it.latitude
        lng += it.longitude
    }
    return LatLng(lat / points.size, lng / points.size)
}

@Composable
fun MapScreenContent(
    modifier: Modifier = Modifier,
    cameraPositionState: CameraPositionState,
    mapProperties: MapProperties,
    mapUiSettings: MapUiSettings,
    boreholes: List<Borehole>,
    heatmapData: List<WeightedLatLng>?,
    clusterItems: List<BoreholeClusterItem>?,
    soilLayer: GeoJsonLayer?,
    projectLayer: GeoJsonLayer?,
    kmlUri: Uri?,
    is3dMode: Boolean,
    showHeatmap: Boolean,
    // Drawing Params
    drawingMode: DrawingMode,
    drawnPoints: List<LatLng>,
    segments: List<MeasurementSegment>,
    radius: Double,
    namedAreas: List<NamedArea>,
    // Callbacks
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onBoreholeClick: (String) -> Unit,
    onAreaClick: (NamedArea) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var activeKmlLayer by remember { mutableStateOf<KmlLayer?>(null) }
    var isLoadingKml by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            onMapClick = onMapClick,
            onMapLongClick = onMapLongClick
        ) {
            // 1. تأثير 3D
            MapEffect(is3dMode) { map ->
                val newTilt = if (is3dMode) 65f else 0f
                map.animateCamera(CameraUpdateFactory.newCameraPosition(
                    CameraPosition.builder(map.cameraPosition).tilt(newTilt).build()), 1000, null)
            }

            // 2. الطبقات (Layers)
            soilLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }
            projectLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }

            // 3. KML
            MapEffect(kmlUri) { map ->
                activeKmlLayer?.removeLayerFromMap()
                activeKmlLayer = null

                if (kmlUri != null) {
                    isLoadingKml = true
                    coroutineScope.launch {
                        val result = analyzeAdvancedKmzSafe(context, kmlUri)
                        if (result.status == KmlFileStatus.READY && result.cleanedKmlStream != null) {
                            val layer = withContext(Dispatchers.Main) {
                                try { KmlLayer(map, result.cleanedKmlStream, context) } catch (e: Exception) { null }
                            }
                            if (layer != null) {
                                layer.addLayerToMap()
                                activeKmlLayer = layer
                            }
                        }
                        isLoadingKml = false
                    }
                } else { isLoadingKml = false }
            }
            DisposableEffect(Unit) { onDispose { activeKmlLayer?.removeLayerFromMap() } }

            // 4. Heatmap & Clustering
            if (showHeatmap && heatmapData != null) {
                val provider = remember(heatmapData) { HeatmapTileProvider.Builder().weightedData(heatmapData).radius(50).opacity(0.7).build() }
                TileOverlay(tileProvider = provider)
            }
            clusterItems?.let { items ->
                Clustering(items = items, onClusterItemClick = { onBoreholeClick(it.borehole.id); true })
            }

            // 5. الرسم (Drawing)
            if (drawnPoints.isNotEmpty()) {
                if (drawingMode != DrawingMode.NONE) {
                    drawnPoints.forEachIndexed { index, point ->
                        Marker(state = rememberMarkerState(position = point), title = "P${index + 1}", icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                    }
                }
                when (drawingMode) {
                    DrawingMode.POLYGON -> if (drawnPoints.size >= 3) Polygon(points = drawnPoints, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                    DrawingMode.MEASURE -> {
                        if (drawnPoints.size >= 2) {
                            Polyline(points = drawnPoints, width = 3f, color = MaterialTheme.colorScheme.primary)
                            segments.forEach { segment ->
                                Marker(state = rememberMarkerState(position = segment.midpoint), title = String.format(Locale.US, "%.1f m", segment.length), icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN), alpha = 0.8f)
                            }
                        }
                    }
                    DrawingMode.CIRCLE -> if (drawnPoints.size == 2) {
                        Circle(center = drawnPoints[0], radius = radius, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                    }
                    else -> {}
                }
            }

            // 6. المناطق المحفوظة (Named Areas)
            namedAreas.forEach { area ->
                // رسم المضلع
                Polygon(
                    points = area.points,
                    strokeWidth = 4f,
                    fillColor = ComposeColor(0x66FF0000),
                    strokeColor = ComposeColor(0xCCFF0000),
                    clickable = true,
                    onClick = { onAreaClick(area) }
                )
                // 🟢 (جديد) إضافة Marker يعرض اسم المنطقة ومساحتها في المنتصف
                Marker(
                    state = rememberMarkerState(position = getCenterOfPolygon(area.points)),
                    title = area.name,
                    snippet = String.format(Locale.US, "%.2f m²", area.areaHectares * 10000),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE),
                    onClick = {
                        onAreaClick(area)
                        false // Allow default info window
                    }
                )
            }
        }

        if (isLoadingKml) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}