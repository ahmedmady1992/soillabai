package com.example.soillab.ui.map

import android.annotation.SuppressLint
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.NamedArea
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.BoreholeClusterItem
import com.example.soillab.project.MapStyle
import com.example.soillab.ui.MapStyle as MapStyleHelper
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.maps.android.heatmaps.WeightedLatLng

@SuppressLint("MissingPermission")
@Composable
fun DashboardMapContent(
    uiState: DashboardUiState,
    projectViewModel: ProjectViewModel,
    onNavigateToBorehole: (String, String) -> Unit,
    hasLocationPermission: Boolean,
    paddingValues: PaddingValues,
    cameraPositionState: CameraPositionState,
    onMapLongClick: (LatLng) -> Unit, // 🟢 إضافة الـ Callback
// 🟢 نستقبل الكاميرا من الخارج
    onAreaClick: (NamedArea) -> Unit, // 🟢 نستقبل حدث النقر
    kmlUri: Uri?, // 🟢 استقبال ملف KML
    tempBoreholeLocation: LatLng? // 🟢 استقبال الموقع المؤقت
) {
    val context = LocalContext.current

    val mapProperties by remember(uiState.mapStyle, uiState.is3dMode, hasLocationPermission) {
        mutableStateOf(
            MapProperties(
                isMyLocationEnabled = hasLocationPermission,
                mapType = when (uiState.mapStyle) {
                    MapStyle.STANDARD -> MapType.NORMAL
                    MapStyle.SATELLITE -> MapType.SATELLITE
                    MapStyle.TERRAIN -> MapType.TERRAIN
                    MapStyle.HYBRID -> MapType.HYBRID
                },
                isBuildingEnabled = uiState.is3dMode,
                isTrafficEnabled = false,
                mapStyleOptions = if (uiState.mapStyle == MapStyle.STANDARD) {
                    MapStyleHelper.darkStyle()
                } else null
            )
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false, // نستخدم زرنا الخاص
            compassEnabled = false,
            mapToolbarEnabled = false,
            rotationGesturesEnabled = true
        )
    }

    val clusterItems = remember(uiState.boreholes) {
        uiState.boreholes.map { borehole ->
            BoreholeClusterItem(
                borehole = borehole,
                itemPosition = LatLng(borehole.latitude ?: 0.0, borehole.longitude ?: 0.0),
                itemTitle = borehole.name,
                itemSnippet = "Project: ${borehole.projectId}"
            )
        }
    }

    val heatmapData = remember(uiState.boreholes, uiState.isHeatmapEnabled) {
        if (uiState.isHeatmapEnabled) {
            uiState.boreholes.mapNotNull {
                if (it.latitude != null && it.longitude != null) WeightedLatLng(LatLng(it.latitude!!, it.longitude!!)) else null
            }
        } else null
    }

    MapScreenContent(
        cameraPositionState = cameraPositionState,
        mapProperties = mapProperties,
        mapUiSettings = mapUiSettings,
        boreholes = uiState.boreholes,
        heatmapData = heatmapData,
        clusterItems = clusterItems,
        soilLayer = null,
        projectLayer = null,
        kmlUri = kmlUri, // 🟢 تمرير الـ URI

        is3dMode = uiState.is3dMode,
        showHeatmap = uiState.isHeatmapEnabled,
        drawingMode = uiState.drawingState.drawingMode,
        drawnPoints = uiState.currentDrawingPoints,
        segments = uiState.drawingState.segments,
        radius = uiState.drawingState.radius,
        namedAreas = uiState.savedAreas,
        tempBoreholeLocation = tempBoreholeLocation, // 🟢 تمرير الموقع المؤقت

        contentPadding = paddingValues,
        onMapClick = { latLng -> projectViewModel.addDrawingPoint(latLng) },
        onMapLongClick = onMapLongClick, // 🟢 ربط الحدث

        onBoreholeClick = { id ->
            val borehole = uiState.boreholes.find { it.id == id }
            if (borehole != null) onNavigateToBorehole(borehole.id, borehole.projectId)
        },
        onAreaClick = onAreaClick // 🟢 تفعيل النقر
    )
}
