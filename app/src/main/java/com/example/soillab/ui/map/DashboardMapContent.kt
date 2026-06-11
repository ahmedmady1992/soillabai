package com.example.soillab.ui.map

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.soillab.R
import com.example.soillab.project.Borehole
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.*
import com.example.soillab.kml.KmlPlacemarkEntity
import com.example.soillab.kml.KmlStyleEntity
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
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.heatmaps.Gradient
import com.google.maps.android.heatmaps.HeatmapTileProvider
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(MapsComposeExperimentalApi::class)
@SuppressLint("MissingPermission")
@Composable
fun DashboardMapContent(
    modifier: Modifier = Modifier,
    uiState: DashboardUiState,
    onBoreholeClick: (Borehole) -> Unit,
    onMapClick: (LatLng) -> Unit,
    onAreaClick: (NamedArea) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onMyLocationClick: () -> Unit,
    onDrawingModeChange: (DrawingMode) -> Unit,
    onUndoDrawing: () -> Unit,
    onClearDrawing: () -> Unit,
    onSaveArea: () -> Unit,
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    tempBoreholeLocation: LatLng? = null,
    hasLocationPermission: Boolean = false
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val mapProperties = remember(uiState.mapStyle, uiState.is3dMode, hasLocationPermission) {
        MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapType = when (uiState.mapStyle) {
                MapStyle.STANDARD -> MapType.NORMAL
                MapStyle.SATELLITE -> MapType.SATELLITE
                MapStyle.TERRAIN -> MapType.TERRAIN
                MapStyle.HYBRID -> MapType.HYBRID
            },
            isBuildingEnabled = uiState.is3dMode,
            isTrafficEnabled = false
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            compassEnabled = true,
            mapToolbarEnabled = false,
            rotationGesturesEnabled = true,
            tiltGesturesEnabled = true,
            scrollGesturesEnabled = true,
            zoomGesturesEnabled = true,
            scrollGesturesEnabledDuringRotateOrZoom = true
        )
    }

    val boreholeClusterItems = remember(uiState.boreholes) {
        uiState.boreholes.mapNotNull { borehole ->
            if (borehole.latitude != null && borehole.longitude != null) {
                BoreholeClusterItem(borehole)
            } else {
                null
            }
        }
    }

    /* KML Clustering items removed to allow full individual point visibility */

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.any { it.pressed }) {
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
                TileOverlay(tileProvider = localTileProvider, zIndex = -1f)
            }
            
            Clustering(
                items = boreholeClusterItems,
                onClusterClick = { cluster ->
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(cluster.position, cameraPositionState.position.zoom + 1))
                    }
                    true
                },
                onClusterItemClick = { item ->
                    onBoreholeClick(item.borehole)
                    false
                }
            )

            // Individual KML Markers (Clustering removed for full visibility)
            uiState.kmlPlacemarks.forEach { placemark ->
                if (placemark.geometryType == "POINT" && placemark.coordinates.isNotEmpty()) {
                    Marker(
                        state = MarkerState(position = placemark.coordinates[0]),
                        title = placemark.name,
                        snippet = placemark.description,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET),
                        alpha = 0.9f
                    )
                }

                val style = uiState.kmlStyles[placemark.styleId]
                when (placemark.geometryType) {
                    "LINESTRING" -> {
                        Polyline(
                            points = placemark.coordinates,
                            color = style?.lineColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: Color.Blue,
                            width = style?.lineWidth ?: 8f
                        )
                    }
                    "POLYGON" -> {
                        Polygon(
                            points = placemark.coordinates,
                            fillColor = style?.polyColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: Color.Blue.copy(alpha = 0.3f),
                            strokeColor = style?.lineColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: Color.Blue,
                            strokeWidth = style?.lineWidth ?: 3f
                        )
                    }
                }
            }

            uiState.savedAreas.forEach { area ->
                if (area.points.isNotEmpty()) {
                    Polygon(
                        points = area.points,
                        fillColor = Color(0x332196F3),
                        strokeColor = Color(0xFF2196F3),
                        strokeWidth = 2f,
                        clickable = true,
                        onClick = { onAreaClick(area) }
                    )
                }
            }

            val currentPoints = uiState.currentDrawingPoints
            if (currentPoints.isNotEmpty()) {
                val mode = uiState.drawingState.drawingMode
                 if (mode == DrawingMode.CIRCLE && currentPoints.isNotEmpty()) {
                    val center = currentPoints[0]
                    val radius = if (currentPoints.size > 1) {
                        SphericalUtil.computeDistanceBetween(center, currentPoints[1])
                    } else 0.0

                    if (radius > 0) {
                        Circle(center = center, radius = radius, fillColor = Color(0x33FF5722), strokeColor = Color(0xFFFF5722), strokeWidth = 3f)
                    }
                }
                else if (mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER) {
                     Polygon(points = currentPoints, fillColor = Color(0x33FF5722), strokeColor = Color(0xFFFF5722), strokeWidth = 3f)
                }
                else if (mode == DrawingMode.POLYLINE) {
                    Polyline(points = currentPoints, color = Color(0xFFFF5722), width = 5f)
                }
            }
            if (tempBoreholeLocation != null) {
                Marker(state = MarkerState(position = tempBoreholeLocation), title = "New Location", icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            }

            // --- Geotechnical Heatmap Overlay ---
            if (uiState.isHeatmapEnabled && uiState.heatmapWeightedPoints.isNotEmpty()) {
                val gradient = remember(uiState.heatmapCriterion) {
                    when (uiState.heatmapCriterion) {
                        HeatmapCriterion.CBR_VALUES -> Gradient(
                            intArrayOf(android.graphics.Color.RED, android.graphics.Color.YELLOW, android.graphics.Color.GREEN),
                            floatArrayOf(0.2f, 0.5f, 1.0f)
                        )
                        HeatmapCriterion.DRY_DENSITY -> Gradient(
                            intArrayOf(android.graphics.Color.BLUE, android.graphics.Color.YELLOW, android.graphics.Color.MAGENTA),
                            floatArrayOf(0.2f, 0.5f, 1.0f)
                        )
                        HeatmapCriterion.SWELL_POTENTIAL -> Gradient(
                            intArrayOf(android.graphics.Color.GREEN, android.graphics.Color.YELLOW, android.graphics.Color.RED),
                            floatArrayOf(0.1f, 0.4f, 1.0f)
                        )
                        else -> null // Default
                    }
                }

                TileOverlay(
                    tileProvider = remember(uiState.heatmapWeightedPoints, uiState.heatmapRadius, uiState.heatmapOpacity, gradient) {
                        val builder = HeatmapTileProvider.Builder()
                            .weightedData(uiState.heatmapWeightedPoints)
                            .radius(uiState.heatmapRadius.coerceIn(10, 50))
                            .opacity(uiState.heatmapOpacity)
                        
                        gradient?.let { builder.gradient(it) }
                        builder.build()
                    }
                )
            }
        }

        // --- Adaptive UI Elements ---

        // Risk Legend (Bottom Start)
        if (uiState.isHeatmapEnabled && uiState.heatmapCriterion != HeatmapCriterion.BOREHOLE_DENSITY) {
            RiskLegend(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp + contentPadding.calculateBottomPadding()),
                criterion = uiState.heatmapCriterion
            )
        }

        // 1. Drawing Toolbar (Top Center)
        DrawingToolbar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            activeMode = uiState.drawingState.drawingMode,
            onModeChange = onDrawingModeChange,
            onUndo = onUndoDrawing,
            onClear = onClearDrawing,
            onSave = onSaveArea,
            hasPoints = uiState.currentDrawingPoints.isNotEmpty()
        )

        // 2. Map Controls (Bottom End - Adaptive to contentPadding)
        MapControls(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp + contentPadding.calculateBottomPadding()),
            onZoomIn = {
                scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomIn()) }
            },
            onZoomOut = {
                 scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomOut()) }
            },
            onMyLocationClick = onMyLocationClick
        )

        // 3. Drawing Stats (Top Start)
        if (uiState.drawingState.drawingMode != DrawingMode.NONE && uiState.currentDrawingPoints.isNotEmpty()) {
            DrawingStats(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
                distance = uiState.drawingState.totalDistance,
                area = uiState.drawingState.area
            )
        }
    }
}

@Composable
private fun RiskLegend(
    modifier: Modifier = Modifier,
    criterion: HeatmapCriterion
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(criterion.labelResId),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Gradient Bar
                val gradientBrush = remember(criterion) {
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        when (criterion) {
                            HeatmapCriterion.CBR_VALUES -> listOf(Color.Red, Color.Yellow, Color.Green)
                            HeatmapCriterion.DRY_DENSITY -> listOf(Color.Blue, Color.Yellow, Color.Magenta)
                            HeatmapCriterion.SWELL_POTENTIAL -> listOf(Color.Green, Color.Yellow, Color.Red)
                            else -> listOf(Color.Transparent, Color.Transparent)
                        }
                    )
                }
                
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(gradientBrush)
                )
            }
            
            Row(
                modifier = Modifier.width(100.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when(criterion) {
                        HeatmapCriterion.CBR_VALUES -> "Low"
                        HeatmapCriterion.SWELL_POTENTIAL -> "Safe"
                        else -> "Min"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    color = Color.Gray
                )
                Text(
                    text = when(criterion) {
                        HeatmapCriterion.CBR_VALUES -> "High"
                        HeatmapCriterion.SWELL_POTENTIAL -> "Risk"
                        else -> "Max"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun DrawingToolbar(
    modifier: Modifier = Modifier,
    activeMode: DrawingMode,
    onModeChange: (DrawingMode) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    hasPoints: Boolean
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrawingToolButton(
                icon = Icons.Outlined.Gesture,
                label = "Polygon",
                isSelected = activeMode == DrawingMode.POLYGON,
                onClick = { onModeChange(if (activeMode == DrawingMode.POLYGON) DrawingMode.NONE else DrawingMode.POLYGON) }
            )
            DrawingToolButton(
                icon = Icons.Outlined.Polyline,
                label = "Line",
                isSelected = activeMode == DrawingMode.POLYLINE,
                onClick = { onModeChange(if (activeMode == DrawingMode.POLYLINE) DrawingMode.NONE else DrawingMode.POLYLINE) }
            )
            DrawingToolButton(
                icon = Icons.Outlined.Circle,
                label = "Circle",
                isSelected = activeMode == DrawingMode.CIRCLE,
                onClick = { onModeChange(if (activeMode == DrawingMode.CIRCLE) DrawingMode.NONE else DrawingMode.CIRCLE) }
            )
            DrawingToolButton(
                icon = Icons.Outlined.FilterAlt,
                label = "Filter",
                isSelected = activeMode == DrawingMode.AREA_FILTER,
                onClick = { onModeChange(if (activeMode == DrawingMode.AREA_FILTER) DrawingMode.NONE else DrawingMode.AREA_FILTER) }
            )

            if (hasPoints) {
                Box(Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.outlineVariant))
                IconButton(onClick = onUndo) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onClear) {
                    Icon(Icons.Outlined.HighlightOff, contentDescription = "Clear", tint = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onSave, enabled = true) {
                    Icon(Icons.Default.Save, contentDescription = "Save", tint = Color(0xFF4CAF50))
                }
            }

            if (activeMode != DrawingMode.NONE) {
                IconButton(onClick = { onModeChange(DrawingMode.NONE) }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Tools")
                }
            }
        }
    }
}

@Composable
private fun DrawingToolButton(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = CircleShape,
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun DrawingStats(
    modifier: Modifier = Modifier,
    distance: Double,
    area: Double
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        tonalElevation = 2.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Distance: ${String.format(Locale.US, "%.1f m", distance)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (area > 0) {
                Text("Area: ${String.format(Locale.US, "%.2f km²", area / 1_000_000.0)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MapControls(
    modifier: Modifier = Modifier,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onMyLocationClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // My Location Button (Individual)
        FloatingActionButton(
            onClick = onMyLocationClick,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            shape = CircleShape,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.my_location))
        }

        // Zoom Group
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp
        ) {
            Column {
                IconButton(onClick = onZoomIn, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In")
                }
                Box(Modifier.width(24.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant).align(Alignment.CenterHorizontally))
                IconButton(onClick = onZoomOut, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out")
                }
            }
        }
    }
}
