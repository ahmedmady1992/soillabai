package com.example.soillab.ui.map

import android.annotation.SuppressLint
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.soillab.project.Borehole // Corrected import
import com.example.soillab.project.MeasurementSegment
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.BoreholeClusterItem
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.*
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.maps.android.heatmaps.WeightedLatLng
import java.util.Locale

// هذا الملف قد يكون قديماً أو بديلاً، ولكن سنقوم بتصحيحه لضمان عدم وجود أخطاء تجميع
// FIX: استبدال areaHectares بـ areaKm2

@SuppressLint("MissingPermission")
@Composable
fun MapScreenContent(
    cameraPositionState: CameraPositionState,
    mapProperties: MapProperties,
    mapUiSettings: MapUiSettings,
    boreholes: List<Borehole>,
    heatmapData: List<WeightedLatLng>?,
    clusterItems: List<BoreholeClusterItem>,
    soilLayer: Any?, // Placeholder
    projectLayer: Any?, // Placeholder
    kmlUri: Uri?,
    is3dMode: Boolean,
    showHeatmap: Boolean,
    drawingMode: DrawingMode,
    drawnPoints: List<LatLng>,
    segments: List<MeasurementSegment>,
    radius: Double,
    namedAreas: List<NamedArea>,
    tempBoreholeLocation: LatLng?,
    contentPadding: PaddingValues,
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onBoreholeClick: (String) -> Unit,
    onAreaClick: (NamedArea) -> Unit
) {
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = mapProperties,
        uiSettings = mapUiSettings,
        contentPadding = contentPadding,
        onMapClick = onMapClick,
        onMapLongClick = onMapLongClick
    ) {
        // --- Named Areas (Polygons) ---
        namedAreas.forEach { area ->
            if (area.points.isNotEmpty()) {
                Polygon(
                    points = area.points,
                    fillColor = Color(0x332196F3),
                    strokeColor = Color(0xFF2196F3),
                    strokeWidth = 2f,
                    clickable = true,
                    tag = area,
                    onClick = { onAreaClick(area) }
                )

                // Show label (Marker) at center
                val areaCenter = area.center
                if (areaCenter != null) {
                    Marker(
                        state = rememberMarkerState(position = areaCenter),
                        title = area.name,
                        // FIX: Use areaKm2
                        snippet = String.format(Locale.US, "%.2f km²", area.areaKm2),
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                        alpha = 0.9f
                    )
                }
            }
        }

        // --- Active Drawing ---
        if (drawnPoints.isNotEmpty()) {
            if (drawingMode == DrawingMode.POLYGON || drawingMode == DrawingMode.AREA_FILTER) {
                Polygon(
                    points = drawnPoints,
                    fillColor = Color(0x33FF5722),
                    strokeColor = Color(0xFFFF5722),
                    strokeWidth = 3f
                )
                // Snapping Circle
                Circle(
                    center = drawnPoints.first(),
                    radius = 20.0,
                    fillColor = Color(0x44FF5722),
                    strokeColor = Color(0xFFFF5722),
                    strokeWidth = 2f
                )
            } else if (drawingMode == DrawingMode.POLYLINE) {
                Polyline(
                    points = drawnPoints,
                    color = Color(0xFFFF5722),
                    width = 5f
                )
            } else if (drawingMode == DrawingMode.CIRCLE && drawnPoints.isNotEmpty()) { // Corrected size check
                val center = drawnPoints[0]
                val currentRadius = if (drawnPoints.size > 1) {
                    com.google.maps.android.SphericalUtil.computeDistanceBetween(center, drawnPoints[1])
                } else 0.0

                if (currentRadius > 0) {
                    Circle(
                        center = center,
                        radius = currentRadius,
                        fillColor = Color(0x33FF5722),
                        strokeColor = Color(0xFFFF5722),
                        strokeWidth = 3f
                    )
                }
            }

            // Draw markers for points
            drawnPoints.forEachIndexed { index, point ->
                Marker(
                    state = rememberMarkerState(position = point),
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
                    title = "Point ${index + 1}",
                    anchor = androidx.compose.ui.geometry.Offset(0.5f, 1.0f)
                )
            }
        }

        // --- Boreholes (Cluster or Markers) ---
        // For simplicity, drawing standard markers.
        // If you use clustering, replace this block with your clustering logic.
        boreholes.forEach { borehole ->
            val lat = borehole.latitude
            val lng = borehole.longitude
            if (lat != null && lng != null) {
                Marker(
                    state = MarkerState(position = LatLng(lat, lng)),
                    title = borehole.boreholeName, // Corrected .name to .boreholeName
                    snippet = borehole.depth?.let { "Depth: ${it}m" } ?: "Depth: N/A", // Handled nullability of depth
                    onClick = {
                        onBoreholeClick(borehole.boreholeId.toString()) // Corrected .id to .boreholeId.toString()
                        false
                    }
                )
            }
        }

        // --- Temp Location ---
        if (tempBoreholeLocation != null) {
            Marker(
                state = MarkerState(position = tempBoreholeLocation),
                title = "New Location",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )
        }

        // --- Heatmap ---
        if (showHeatmap && !heatmapData.isNullOrEmpty()) {
            TileOverlay(
                tileProvider = com.google.maps.android.heatmaps.HeatmapTileProvider.Builder()
                    .weightedData(heatmapData)
                    .radius(50)
                    .opacity(0.7)
                    .build()
            )
        }
    }
}