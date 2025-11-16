package com.example.soillab.ui.map

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.soillab.data.Borehole
import com.example.soillab.kml.AdvancedKmlParser
import com.example.soillab.kml.KmlDocument
import com.example.soillab.kml.KmlGeometry
import com.example.soillab.project.MeasurementSegment
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.BoreholeClusterItem
import com.example.soillab.ui.DrawingMode
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.google.maps.android.heatmaps.WeightedLatLng
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun MapScreenContent(
    modifier: Modifier = Modifier,
    cameraPositionState: CameraPositionState,
    mapProperties: MapProperties,
    mapUiSettings: MapUiSettings,
    // البيانات
    boreholes: List<Borehole>,
    heatmapData: List<WeightedLatLng>?,
    clusterItems: List<BoreholeClusterItem>?,
    soilLayer: GeoJsonLayer?,
    projectLayer: GeoJsonLayer?,
    kmlUri: Uri?,
    // حالات العرض
    is3dMode: Boolean,
    showHeatmap: Boolean,
    drawingMode: DrawingMode,
    drawnPoints: List<LatLng>,
    segments: List<MeasurementSegment>,
    radius: Double,
    namedAreas: List<NamedArea>,
    tempBoreholeLocation: LatLng? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    // الأحداث
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onBoreholeClick: (String) -> Unit,
    onAreaClick: (NamedArea) -> Unit
) {
    val context = LocalContext.current
    var kmlDocument by remember { mutableStateOf<KmlDocument?>(null) }
    var isLoadingKml by remember { mutableStateOf(false) }
    var boreholeIcon by remember { mutableStateOf<BitmapDescriptor?>(null) }
    var newLocationIcon by remember { mutableStateOf<BitmapDescriptor?>(null) }

    LaunchedEffect(Unit) {
        try {
            boreholeIcon = bitmapDescriptorFromVector(context, android.R.drawable.ic_menu_mylocation, android.graphics.Color.parseColor("#FF5722"))
            newLocationIcon = bitmapDescriptorFromVector(context, android.R.drawable.ic_menu_add, android.graphics.Color.parseColor("#4CAF50"))
        } catch (e: Exception) {
            Log.e("MapScreenContent", "Error creating icons", e)
        }
    }

    LaunchedEffect(tempBoreholeLocation) {
        tempBoreholeLocation?.let { cameraPositionState.animate(CameraUpdateFactory.newLatLng(it), 1000) }
    }

    LaunchedEffect(kmlUri) {
        if (kmlUri != null) {
            isLoadingKml = true
            val doc = AdvancedKmlParser.parse(context, kmlUri)
            kmlDocument = doc
            val bounds = AdvancedKmlParser.getBounds(doc)
            if (bounds != null) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 100))
            }
            isLoadingKml = false
        } else {
            kmlDocument = null
            isLoadingKml = false
        }
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            contentPadding = contentPadding,
            onMapClick = onMapClick,
            onMapLongClick = onMapLongClick
        ) {
            MapEffect(is3dMode) { map ->
                val newTilt = if (is3dMode) 65f else 0f
                map.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.builder(map.cameraPosition).tilt(newTilt).build()), 1000, null)
            }

            soilLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }
            projectLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }

            // عرض KML
            kmlDocument?.placemarks?.forEach { placemark ->
                when (val geometry = placemark.geometry) {
                    is KmlGeometry.Point -> Marker(state = rememberMarkerState(position = geometry.coordinate), title = placemark.name, snippet = placemark.description)
                    is KmlGeometry.LineString -> Polyline(points = geometry.coordinates, color = ComposeColor.Blue, width = 5f)
                    is KmlGeometry.Polygon -> Polygon(points = geometry.outerBoundary, fillColor = ComposeColor.Blue.copy(alpha = 0.3f), strokeColor = ComposeColor.Blue)
                    else -> {}
                }
            }

            if (showHeatmap && heatmapData != null && heatmapData.isNotEmpty()) {
                val provider = remember(heatmapData) { HeatmapTileProvider.Builder().weightedData(heatmapData).radius(50).opacity(0.7).build() }
                TileOverlay(tileProvider = provider)
            }

            if (clusterItems != null && clusterItems.isNotEmpty()) {
                Clustering(items = clusterItems, onClusterItemClick = { onBoreholeClick(it.borehole.id); true })
            } else {
                boreholes.forEach { borehole ->
                    val lat = borehole.latitude
                    val lng = borehole.longitude
                    if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
                        val icon = boreholeIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                        Marker(state = rememberMarkerState(position = LatLng(lat, lng)), title = borehole.name, snippet = "Depth: ${borehole.depth}m", icon = icon, onClick = { onBoreholeClick(borehole.id); false })
                    }
                }
            }

            // 🟢 الرسم المباشر (Live Drawing)
            if (drawnPoints.isNotEmpty()) {
                if (drawingMode != DrawingMode.NONE) {
                    drawnPoints.forEachIndexed { index, point -> Marker(state = rememberMarkerState(position = point), title = "P${index + 1}", icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)) }
                }
                when (drawingMode) {
                    DrawingMode.POLYGON -> if (drawnPoints.size >= 3) Polygon(points = drawnPoints, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                    DrawingMode.MEASURE -> if (drawnPoints.size >= 2) Polyline(points = drawnPoints, width = 3f, color = MaterialTheme.colorScheme.primary)
                    DrawingMode.CIRCLE -> if (drawnPoints.size == 2) Circle(center = drawnPoints[0], radius = radius, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                    else -> {}
                }
            }

            // 🟢 عرض المناطق المحفوظة (Saved Areas)
            namedAreas.forEach { area ->
                Polygon(
                    points = area.points,
                    strokeWidth = 4f,
                    fillColor = ComposeColor(0x66FF0000),
                    strokeColor = ComposeColor(0xCCFF0000),
                    clickable = true,
                    onClick = { onAreaClick(area) } // هذا يفتح حوار التفاصيل/الحذف
                )
                // تسمية المنطقة
                Marker(
                    state = rememberMarkerState(position = getCenterOfPolygon(area.points)),
                    title = area.name,
                    snippet = String.format(Locale.US, "%.2f m²", area.areaHectares * 10000),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE),
                    onClick = { onAreaClick(area); false }
                )
            }

            tempBoreholeLocation?.let { location ->
                Marker(state = rememberMarkerState(position = location), title = "New Location", snippet = "Tap 'Create' to confirm", icon = newLocationIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                Circle(center = location, radius = 15.0, strokeColor = ComposeColor(0xFF4CAF50), strokeWidth = 3f, fillColor = ComposeColor(0xFF4CAF50).copy(alpha = 0.2f))
            }
        }

        if (isLoadingKml) CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
    }
}

// Helper
fun getCenterOfPolygon(points: List<LatLng>): LatLng {
    if (points.isEmpty()) return LatLng(0.0, 0.0)
    var lat = 0.0; var lng = 0.0
    points.forEach { lat += it.latitude; lng += it.longitude }
    return LatLng(lat / points.size, lng / points.size)
}