package com.example.soillab.ui.map

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.MapStyle
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import com.google.maps.android.SphericalUtil
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.data.Geometry
import com.google.maps.android.data.kml.KmlLayer
import com.google.maps.android.data.kml.KmlMultiGeometry
import com.google.maps.android.data.kml.KmlPoint
import com.google.maps.android.data.kml.KmlLineString
import com.google.maps.android.data.kml.KmlPolygon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    tempBoreholeLocation: LatLng? = null,
    kmlData: String? = null,
    hasLocationPermission: Boolean = false,
    onKmlError: () -> Unit,
    onKmlSuccess: () -> Unit
) {
    val context = LocalContext.current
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
            isBuildingEnabled = uiState.is3dMode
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
            val map = remember { mutableStateOf<GoogleMap?>(null) }
            MapEffect(Unit) {
                map.value = it
            }

            var kmlLayer by remember { mutableStateOf<KmlLayer?>(null) }

            DisposableEffect(kmlData, map.value) {
                val currentMap = map.value
                if (kmlData == null || currentMap == null) {
                    scope.launch(Dispatchers.Main) {
                        kmlLayer?.removeLayerFromMap()
                        kmlLayer = null
                    }
                    return@DisposableEffect onDispose {}
                }

                val job = scope.launch(Dispatchers.IO) {
                    try {
                        val inputStream = kmlData.byteInputStream()
                        val newLayer = KmlLayer(currentMap, inputStream, context)
                        
                        withContext(Dispatchers.Main) {
                            kmlLayer?.removeLayerFromMap()
                            newLayer.addLayerToMap()
                            kmlLayer = newLayer

                            val bounds = getKmlBounds(newLayer)
                            if (bounds != null) {
                                currentMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                                onKmlSuccess()
                            } else {
                                onKmlError()
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            onKmlError()
                        }
                    }
                }

                onDispose {
                    job.cancel()
                    scope.launch(Dispatchers.Main) {
                        kmlLayer?.removeLayerFromMap()
                    }
                }
            }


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
                },
            )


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
        }

        MapControls(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            onZoomIn = {
                scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomIn()) }
            },
            onZoomOut = {
                 scope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomOut()) }
            },
            onMyLocationClick = onMyLocationClick
        )
    }
}

private fun getKmlBounds(layer: KmlLayer): LatLngBounds? {
    val builder = LatLngBounds.builder()
    var hasGeometry = false

    fun includeGeometry(geometry: Geometry<*>) {
        hasGeometry = true
        when (geometry) {
            is KmlPoint -> builder.include(geometry.geometryObject)
            is KmlLineString -> geometry.geometryObject.forEach { builder.include(it) }
            is KmlPolygon -> geometry.outerBoundaryCoordinates.forEach { builder.include(it) }
            is KmlMultiGeometry -> geometry.geometryObject.forEach { includeGeometry(it) }
        }
    }

    layer.containers.forEach { container ->
        container.placemarks.forEach { placemark ->
            placemark.geometry?.let { includeGeometry(it) }
        }
    }

    return if (hasGeometry) builder.build() else null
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            FloatingActionButton(
                onClick = onZoomIn,
                modifier = Modifier.padding(0.dp),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.zoom_in))
            }
             FloatingActionButton(
                onClick = onZoomOut,
                 modifier = Modifier.padding(0.dp),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.zoom_out))
            }
        }

        FloatingActionButton(
            onClick = onMyLocationClick,
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.my_location))
        }
    }
}
