package com.example.soillab.ui.map

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.soillab.project.Borehole
import com.example.soillab.kml.AdvancedKmlParser
import com.example.soillab.kml.KmlDocument
import com.example.soillab.kml.KmlGeometry
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.MapStyle
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.maps.android.SphericalUtil
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun DashboardMapContent(
    modifier: Modifier = Modifier,
    uiState: DashboardUiState,
    onBoreholeClick: (Borehole) -> Unit,
    onMapClick: (LatLng) -> Unit,
    onAreaClick: (NamedArea) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onDownloadClick: () -> Unit,
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    tempBoreholeLocation: LatLng? = null,
    kmlUri: Uri? = null,
    hasLocationPermission: Boolean = false
) {
    val context = LocalContext.current
    val view = LocalView.current

    val mapProperties = remember(uiState.mapStyle, uiState.is3dMode, hasLocationPermission) {
        MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapType = when (uiState.mapStyle) {
                MapStyle.STANDARD -> MapType.NORMAL
                MapStyle.SATELLITE -> MapType.SATELLITE
                MapStyle.TERRAIN -> MapType.TERRAIN
                MapStyle.HYBRID -> MapType.HYBRID
            },
            isBuildingEnabled = uiState.is3dMode
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = true,
            rotationGesturesEnabled = true,
            tiltGesturesEnabled = true,
            scrollGesturesEnabled = true,
            zoomGesturesEnabled = true,
            scrollGesturesEnabledDuringRotateOrZoom = true
        )
    }

    var kmlDocument by remember { mutableStateOf<KmlDocument?>(null) }

    LaunchedEffect(Unit) {
        try {
            val doc = AdvancedKmlParser.parse(context)
            kmlDocument = doc
        } catch (e: Exception) {
            Log.e("DashboardMapContent", "Error loading saved KML", e)
        }
    }

    LaunchedEffect(kmlUri) {
        if (kmlUri != null) {
            try {
                val doc = AdvancedKmlParser.parse(context, kmlUri)
                kmlDocument = doc
                val bounds = AdvancedKmlParser.getBounds(doc)
                if (bounds != null) {
                    try {
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                    } catch (_: Exception) { Log.w("MapContent", "Anim failed") }
                }
            } catch (_: Exception) { kmlDocument = null }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
                                // Request parent (Scaffold/Sheet) not to intercept gestures
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                        }
                    }
                },
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
            contentPadding = contentPadding,
            onMapLongClick = onMapLongClick,
            onMapClick = onMapClick
        ) {
            if (localTileProvider != null) {
                TileOverlay(tileProvider = localTileProvider, zIndex = -1f, transparency = 0f)
            }

            // KML Items
            kmlDocument?.placemarks?.forEach { placemark ->
                when (val geometry = placemark.geometry) {
                    is KmlGeometry.Point -> Marker(state = rememberMarkerState(position = geometry.coordinate), title = placemark.name, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET))
                    is KmlGeometry.LineString -> Polyline(points = geometry.coordinates, color = Color.Blue, width = 8f)
                    is KmlGeometry.Polygon -> Polygon(points = geometry.outerBoundary, fillColor = Color.Blue.copy(alpha = 0.3f), strokeColor = Color.Blue, strokeWidth = 3f)
                    is KmlGeometry.MultiGeometry -> geometry.geometries.forEach { if (it is KmlGeometry.Point) Marker(state = rememberMarkerState(position = it.coordinate), title = placemark.name) }
                    null -> {}
                }
            }

            // Regions
            uiState.savedAreas.forEach { area ->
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

                    if (area.center != null) {
                        Marker(
                            state = rememberMarkerState(position = area.center),
                            title = area.name,
                            snippet = String.format(Locale.US, "%.2f km²", area.areaKm2),
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                        )
                    }
                }
            }

            // Drawing logic
            val currentPoints = uiState.currentDrawingPoints
            if (currentPoints.isNotEmpty()) {
                val mode = uiState.drawingState.drawingMode
                if (mode == DrawingMode.CIRCLE && currentPoints.isNotEmpty()) {
                    val center = currentPoints[0]
                    val radius = if (currentPoints.size > 1) {
                        SphericalUtil.computeDistanceBetween(center, currentPoints[1])
                    } else 0.0

                    if (radius > 0) {
                        Circle(
                            center = center,
                            radius = radius,
                            fillColor = Color(0x33FF5722),
                            strokeColor = Color(0xFFFF5722),
                            strokeWidth = 3f
                        )
                    }
                }
                else if (mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER) {
                    Polygon(
                        points = currentPoints,
                        fillColor = Color(0x33FF5722),
                        strokeColor = Color(0xFFFF5722),
                        strokeWidth = 3f
                    )
                    Circle(center = currentPoints.first(), radius = 20.0, fillColor = Color(0x44FF5722), strokeColor = Color(0xFFFF5722), strokeWidth = 2f)
                }
                else if (mode == DrawingMode.POLYLINE) {
                    Polyline(points = currentPoints, color = Color(0xFFFF5722), width = 5f)
                }

                currentPoints.forEachIndexed { index, point ->
                    Marker(
                        state = rememberMarkerState(position = point),
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
                        title = "Point ${index + 1}",
                        snippet = "${point.latitude}, ${point.longitude}",
                        anchor = androidx.compose.ui.geometry.Offset(0.5f, 1.0f)
                    )
                }
            }

            // Boreholes
            uiState.boreholes.forEach { borehole ->
                val lat = borehole.latitude; val lng = borehole.longitude
                if (lat != null && lng != null) {
                    Marker(state = MarkerState(position = LatLng(lat, lng)), title = borehole.boreholeName, snippet = "Depth: ${borehole.depth?.toString() ?: "N/A"}m", onClick = { onBoreholeClick(borehole); false })
                }
            }

            if (tempBoreholeLocation != null) {
                Marker(state = MarkerState(position = tempBoreholeLocation), title = "New Location", icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            }
        }

        Column(modifier = Modifier.align(Alignment.TopEnd).padding(top = contentPadding.calculateTopPadding() + 80.dp, end = 16.dp)) {
            SmallFloatingActionButton(onClick = onDownloadClick, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                Icon(Icons.Default.Download, contentDescription = "Download Offline Map")
            }
        }
    }
}
