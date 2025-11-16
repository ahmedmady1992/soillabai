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
// 🟢 Import New KML Parser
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Color as ComposeColor
import java.util.Locale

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
    drawingMode: DrawingMode,
    drawnPoints: List<LatLng>,
    segments: List<MeasurementSegment>,
    radius: Double,
    namedAreas: List<NamedArea>,
    tempBoreholeLocation: LatLng? = null,
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onBoreholeClick: (String) -> Unit,
    onAreaClick: (NamedArea) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // 🟢 State for parsed KML
    var kmlDocument by remember { mutableStateOf<KmlDocument?>(null) }
    var isLoadingKml by remember { mutableStateOf(false) }

    // 🟢 Initialize Icons Safely
    // We use mutableStateOf to hold the icons. They will be null initially.
    var boreholeIcon by remember { mutableStateOf<BitmapDescriptor?>(null) }
    var newLocationIcon by remember { mutableStateOf<BitmapDescriptor?>(null) }

    // 🟢 Create icons inside a LaunchedEffect to ensure Maps SDK is likely ready
    // or simply catch the exception if it fails on first frame
    LaunchedEffect(Unit) {
        try {
            // Try creating them. If Maps isn't initialized, this might still fail *if* called too early
            // but usually inside LaunchedEffect on the main thread is safer.
            // Even better: we'll create them only when we actually render markers,
            // or wrap this in a try-catch block.
            boreholeIcon = bitmapDescriptorFromVector(context, android.R.drawable.ic_menu_mylocation, android.graphics.Color.parseColor("#FF5722"))
            newLocationIcon = bitmapDescriptorFromVector(context, android.R.drawable.ic_menu_add, android.graphics.Color.parseColor("#4CAF50"))
        } catch (e: Exception) {
            Log.e("MapScreenContent", "Error creating icons", e)
        }
    }

    // Move Camera to New Location
    LaunchedEffect(tempBoreholeLocation) {
        tempBoreholeLocation?.let {
            cameraPositionState.animate(CameraUpdateFactory.newLatLng(it), 1000)
        }
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            onMapClick = onMapClick,
            onMapLongClick = onMapLongClick
        ) {
            // 1. 3D Effect
            MapEffect(is3dMode) { map ->
                val newTilt = if (is3dMode) 65f else 0f
                map.animateCamera(CameraUpdateFactory.newCameraPosition(
                    CameraPosition.builder(map.cameraPosition).tilt(newTilt).build()), 1000, null)
            }

            // 2. Layers
            soilLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }
            projectLayer?.let { layer -> MapEffect(layer) { layer.map = it; layer.addLayerToMap() }; DisposableEffect(layer) { onDispose { layer.removeLayerFromMap() } } }

            // 3. KML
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

            // Draw KML Elements
            kmlDocument?.placemarks?.forEach { placemark ->
                when (val geometry = placemark.geometry) {
                    is KmlGeometry.Point -> {
                        Marker(
                            state = rememberMarkerState(position = geometry.coordinate),
                            title = placemark.name,
                            snippet = placemark.description
                        )
                    }
                    is KmlGeometry.LineString -> {
                        val style = kmlDocument?.styles?.get(placemark.styleUrl?.removePrefix("#"))
                        val color = style?.lineColor?.let { parseColor(it) } ?: ComposeColor.Blue
                        Polyline(
                            points = geometry.coordinates,
                            color = color,
                            width = style?.lineWidth ?: 5f
                        )
                    }
                    is KmlGeometry.Polygon -> {
                        val style = kmlDocument?.styles?.get(placemark.styleUrl?.removePrefix("#"))
                        val fillColor = style?.polyColor?.let { parseColor(it) } ?: ComposeColor.Blue.copy(alpha = 0.3f)
                        val strokeColor = style?.lineColor?.let { parseColor(it) } ?: ComposeColor.Blue
                        Polygon(
                            points = geometry.outerBoundary,
                            fillColor = fillColor,
                            strokeColor = strokeColor,
                            strokeWidth = style?.lineWidth ?: 2f
                        )
                    }
                    else -> {}
                }
            }

            // 4. Heatmap
            if (showHeatmap && heatmapData != null) {
                val provider = remember(heatmapData) { HeatmapTileProvider.Builder().weightedData(heatmapData).radius(50).opacity(0.7).build() }
                TileOverlay(tileProvider = provider)
            }

            // 5. Boreholes Markers
            if (clusterItems != null) {
                Clustering(
                    items = clusterItems,
                    onClusterItemClick = { onBoreholeClick(it.borehole.id); true }
                )
            } else {
                boreholes.forEach { borehole ->
                    val lat = borehole.latitude
                    val lng = borehole.longitude
                    if (lat != null && lng != null) {
                        // Only draw marker if icon is ready or use default
                        val icon = boreholeIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                        Marker(
                            state = rememberMarkerState(position = LatLng(lat, lng)),
                            title = borehole.name,
                            snippet = "Depth: ${borehole.depth}m",
                            icon = icon,
                            onClick = { onBoreholeClick(borehole.id); false }
                        )
                    }
                }
            }

            // 6. Drawing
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
                    DrawingMode.CIRCLE -> if (drawnPoints.size == 2) Circle(center = drawnPoints[0], radius = radius, strokeWidth = 3f, fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), strokeColor = MaterialTheme.colorScheme.primary)
                    else -> {}
                }
            }

            // 7. Named Areas
            namedAreas.forEach { area ->
                Polygon(points = area.points, strokeWidth = 4f, fillColor = ComposeColor(0x66FF0000), strokeColor = ComposeColor(0xCCFF0000), clickable = true, onClick = { onAreaClick(area) })
                Marker(state = rememberMarkerState(position = getCenterOfPolygon(area.points)), title = area.name, snippet = String.format(Locale.US, "%.2f m²", area.areaHectares * 10000), icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE), onClick = { onAreaClick(area); false })
            }

            // 8. Temporary Marker
            tempBoreholeLocation?.let { location ->
                Marker(
                    state = rememberMarkerState(position = location),
                    title = "New Location",
                    snippet = "Tap 'Create' to confirm",
                    icon = newLocationIcon ?: BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                    alpha = 1.0f
                )
                Circle(
                    center = location,
                    radius = 15.0,
                    strokeColor = ComposeColor(0xFF4CAF50),
                    strokeWidth = 3f,
                    fillColor = ComposeColor(0xFF4CAF50).copy(alpha = 0.2f)
                )
            }
        }

        if (isLoadingKml) CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
    }
}

// Helper to parse hex color
fun parseColor(hexColor: String): ComposeColor {
    return try {
        ComposeColor(android.graphics.Color.parseColor(hexColor))
    } catch (e: Exception) {
        ComposeColor.Blue
    }
}