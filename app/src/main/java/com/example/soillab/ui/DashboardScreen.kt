package com.example.soillab.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.R
import com.example.soillab.project.NamedArea
import com.example.soillab.project.ProjectListUiState
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.ModernProjectCard
import com.example.soillab.ui.components.StatsHeader
import com.example.soillab.ui.components.TestGridComponent
import com.example.soillab.ui.components.TestItem
import com.example.soillab.ui.map.*
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapType
import com.google.maps.android.PolyUtil

// ... (Enums remain the same)
enum class MapStyleMode { NORMAL, DARK, SATELLITE }
enum class AppScreen {
    ATTERBERG_LIMITS_TEST, SIEVE_ANALYSIS, CBR_TEST, PROCTOR_TEST, SPECIFIC_GRAVITY,
    FIELD_DENSITY, LA_ABRASION_TEST, PARTICLE_SHAPE_TEST, SOUNDNESS_TEST, CLAY_LUMPS_TEST,
    SAND_EQUIVALENT_TEST, RESILIENT_MODULUS, OVERSIZE_CORRECTION, DIRECT_SHEAR,
    UNCONFINED_TEST, TRIAXIAL_TEST, CONSOLIDATION_TEST, HYDROMETER, PERMEABILITY,
    DCP, MATERIAL_STRENGTH, FWD, AGGREGATE_SG, AGGREGATE_UNIT_WEIGHT, RELATIVE_DENSITY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (boreholeId: String, projectId: String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasLocationPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasLocationPermission = it }
    LaunchedEffect(Unit) { if (!hasLocationPermission) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }

    val sheetState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded, skipHiddenState = true)
    )

    BottomSheetScaffold(
        scaffoldState = sheetState,
        sheetPeekHeight = 140.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContent = {
            DashboardSheetContent(
                uiState = uiState,
                onNavigateToProjectList = onNavigateToProjectList,
                onProjectClick = { },
                onTestClick = onTestClick,
                onHydrometerClick = onHydrometerClick,
                onPermeabilityClick = onPermeabilityClick,
                onDcpClick = onDcpClick,
                onMaterialStrengthClick = onMaterialStrengthClick,
                onFwdClick = onFwdClick,
                onAggregateSgClick = onAggregateSgClick,
                onUnitWeightClick = onUnitWeightClick
            )
        },
        topBar = { DashboardTopBar(onSearch = onNavigateToSearch, onSettings = onNavigateToSettings) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            DashboardMapSection(
                uiState = uiState,
                projectViewModel = projectViewModel,
                onNavigateToBorehole = onNavigateToBorehole,
                hasLocationPermission = hasLocationPermission,
                onMapTouch = { }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardTopBar(onSearch: () -> Unit, onSettings: () -> Unit) {
    CenterAlignedTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
            }
        },
        actions = {
            IconButton(onClick = onSearch) { Icon(Icons.Default.Search, contentDescription = "Search") }
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
    )
}

@Composable
fun DashboardSheetContent(
    uiState: ProjectListUiState,
    onNavigateToProjectList: () -> Unit,
    onProjectClick: (String) -> Unit,
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Box(Modifier.width(32.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.outlineVariant)) } }

        item {
            StatsHeader(uiState = uiState)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onNavigateToProjectList, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text("Manage Projects"); Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowForward, null)
            }
        }

        item {
            Text("All Laboratory Tests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            DashboardQuickServices(onTestClick, onHydrometerClick, onPermeabilityClick, onDcpClick, onMaterialStrengthClick, onFwdClick, onAggregateSgClick, onUnitWeightClick)
        }

        item { Text("Recent Projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(uiState.visibleProjects.take(3)) { projectItem ->
            ModernProjectCard(projectItem = projectItem, onClick = { onProjectClick(projectItem.project.id) })
            Spacer(Modifier.height(8.dp))
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
fun DashboardQuickServices(
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val soilColor = Color(0xFF795548); val aggColor = Color(0xFF607D8B); val concreteColor = Color(0xFF9E9E9E); val fieldColor = Color(0xFFE91E63); val specialColor = Color(0xFF673AB7)
    val testItems = listOf(
        TestItem("Sieve Analysis", Icons.Default.Grain, "sieve", soilColor),
        TestItem("Atterberg Limits", Icons.Default.WaterDrop, "atterberg", soilColor),
        TestItem("Hydrometer", Icons.Default.Science, "hydrometer", soilColor),
        TestItem("Specific Gravity", Icons.Default.Iso, "specific_gravity", soilColor),
        TestItem("Permeability", Icons.Default.FilterAlt, "permeability", soilColor),
        TestItem("Proctor", Icons.Default.LineWeight, "proctor", soilColor),
        TestItem("CBR", Icons.Default.Compress, "cbr", soilColor),
        TestItem("Direct Shear", Icons.Default.ContentCut, "direct_shear", soilColor),
        TestItem("Unconfined Comp.", Icons.Default.VerticalAlignCenter, "unconfined", soilColor),
        TestItem("Triaxial", Icons.Default.DonutLarge, "triaxial", soilColor),
        TestItem("Consolidation", Icons.Default.ArrowDownward, "consolidation", soilColor),
        TestItem("Resilient Modulus", Icons.Default.Analytics, "resilient_modulus", specialColor),
        TestItem("L.A. Abrasion", Icons.Default.Diamond, "la_abrasion", aggColor),
        TestItem("Soundness", Icons.Default.AcUnit, "soundness", aggColor),
        TestItem("Sand Equivalent", Icons.Default.HourglassEmpty, "sand_equivalent", aggColor),
        TestItem("Clay Lumps", Icons.Default.BubbleChart, "clay_lumps", aggColor),
        TestItem("Particle Shape", Icons.Default.AspectRatio, "particle_shape", aggColor),
        TestItem("Agg. Specific Gravity", Icons.Default.ScatterPlot, "agg_sg", aggColor),
        TestItem("Agg. Unit Weight", Icons.Default.FitnessCenter, "agg_unit_weight", aggColor),
        TestItem("Oversize Correction", Icons.Default.Calculate, "correction", aggColor),
        TestItem("Sand Cone", Icons.Default.Grass, "sand_cone", fieldColor),
        TestItem("DCP", Icons.Default.TrendingDown, "dcp", fieldColor),
        TestItem("FWD", Icons.Default.Waves, "fwd", fieldColor),
        TestItem("Material Strength", Icons.Default.Bolt, "strength", concreteColor),
    )
    TestGridComponent(testItems = testItems, modifier = modifier, onTestClick = { test ->
        when (test.route) {
            "sieve" -> onTestClick(AppScreen.SIEVE_ANALYSIS.name)
            "atterberg" -> onTestClick(AppScreen.ATTERBERG_LIMITS_TEST.name)
            "hydrometer" -> onHydrometerClick()
            "specific_gravity" -> onTestClick(AppScreen.SPECIFIC_GRAVITY.name)
            "permeability" -> onPermeabilityClick()
            "proctor" -> onTestClick(AppScreen.PROCTOR_TEST.name)
            "cbr" -> onTestClick(AppScreen.CBR_TEST.name)
            "direct_shear" -> onTestClick(AppScreen.DIRECT_SHEAR.name)
            "unconfined" -> onTestClick(AppScreen.UNCONFINED_TEST.name)
            "triaxial" -> onTestClick(AppScreen.TRIAXIAL_TEST.name)
            "consolidation" -> onTestClick(AppScreen.CONSOLIDATION_TEST.name)
            "resilient_modulus" -> onTestClick(AppScreen.RESILIENT_MODULUS.name)
            "la_abrasion" -> onTestClick(AppScreen.LA_ABRASION_TEST.name)
            "soundness" -> onTestClick(AppScreen.SOUNDNESS_TEST.name)
            "sand_equivalent" -> onTestClick(AppScreen.SAND_EQUIVALENT_TEST.name)
            "clay_lumps" -> onTestClick(AppScreen.CLAY_LUMPS_TEST.name)
            "particle_shape" -> onTestClick(AppScreen.PARTICLE_SHAPE_TEST.name)
            "agg_sg" -> onAggregateSgClick()
            "agg_unit_weight" -> onUnitWeightClick()
            "correction" -> onTestClick(AppScreen.OVERSIZE_CORRECTION.name)
            "sand_cone" -> onTestClick(AppScreen.FIELD_DENSITY.name)
            "dcp" -> onDcpClick()
            "fwd" -> onFwdClick()
            "strength" -> onMaterialStrengthClick()
        }
    })
}

@Composable
private fun DashboardMapSection(
    uiState: ProjectListUiState,
    projectViewModel: ProjectViewModel,
    onNavigateToBorehole: (String, String) -> Unit,
    hasLocationPermission: Boolean,
    onMapTouch: (Boolean) -> Unit
) {
    val drawingState = uiState.mapDrawingState
    val filteredBoreholes = uiState.visibleProjects.flatMap { it.boreholes }
    val context = LocalContext.current

    var showNameAreaDialog by remember { mutableStateOf(false) }
    var areaToEdit by remember { mutableStateOf<NamedArea?>(null) }
    var areaToDelete by remember { mutableStateOf<NamedArea?>(null) }
    var areaToInspect by remember { mutableStateOf<NamedArea?>(null) }
    var areaToManage by remember { mutableStateOf<NamedArea?>(null) }

    // 🟢 1. حالة الموقع المؤقت
    var tempBoreholeLocation by remember { mutableStateOf<LatLng?>(null) }
    // 🟢 2. حالة حوار الإنشاء (يفتح فقط بعد التأكيد)
    var showCreateBoreholeDialog by remember { mutableStateOf(false) }

    if (showNameAreaDialog) { NameAreaDialog(onDismiss = { showNameAreaDialog = false }, onConfirm = { projectViewModel.saveAreaAndApplyFilter(it); showNameAreaDialog = false }) }
    if (areaToInspect != null) { AreaInfoDialog(area = areaToInspect!!, onDismiss = { areaToInspect = null }) }
    if (areaToManage != null) { ManageAreaDialog(area = areaToManage!!, onDismiss = { areaToManage = null }, onEdit = { areaToEdit = areaToManage; areaToManage = null }, onDelete = { areaToDelete = areaToManage; areaToManage = null }) }
    if (areaToEdit != null) { EditAreaDialog(area = areaToEdit!!, onDismiss = { areaToEdit = null }, onUpdateName = { projectViewModel.updateAreaName(areaToEdit!!.id, it); areaToEdit = null }) }
    if (areaToDelete != null) { DeleteAreaConfirmationDialog(areaName = areaToDelete!!.name, onDismiss = { areaToDelete = null }, onConfirm = { projectViewModel.deleteArea(areaToDelete!!.id); areaToDelete = null }) }

    // حوار إنشاء الجسّة (يظهر فقط عندما نضغط زر Create في البطاقة السفلية)
    if (showCreateBoreholeDialog && tempBoreholeLocation != null) {
        CreateBoreholeDialog(
            lat = tempBoreholeLocation!!.latitude,
            lng = tempBoreholeLocation!!.longitude,
            projects = uiState.visibleProjects.map { it.project },
            onDismiss = { showCreateBoreholeDialog = false },
            onConfirm = { name, projectId ->
                projectViewModel.createBoreholeAtLocation(tempBoreholeLocation!!, name, projectId)
                tempBoreholeLocation = null
                showCreateBoreholeDialog = false
            }
        )
    }

    val kmlFilePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); projectViewModel.setPinnedKmlUri(uri) }
            catch (e: Exception) { projectViewModel.setPinnedKmlUri(uri) }
        }
    }
    val onLoadKml = { kmlFilePickerLauncher.launch(arrayOf("application/vnd.google-earth.kmz", "application/vnd.google-earth.kml+xml", "application/octet-stream")) }
    val onUnloadKml = { try { drawingState.pinnedKmlUri?.let { context.contentResolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } } catch (e: Exception) {}; projectViewModel.setPinnedKmlUri(null) }

    Box(Modifier.fillMaxSize()) {
        MapScreenContent(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = com.google.maps.android.compose.rememberCameraPositionState { position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(LatLng(26.4207, 50.0888), 10f) },
            mapProperties = com.google.maps.android.compose.MapProperties(isMyLocationEnabled = hasLocationPermission, mapType = if (uiState.mapStyleMode == MapStyleMode.SATELLITE) MapType.SATELLITE else MapType.NORMAL, mapStyleOptions = if (uiState.mapStyleMode == MapStyleMode.DARK) com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(LocalContext.current, R.raw.map_style_dark) else null),
            mapUiSettings = com.google.maps.android.compose.MapUiSettings(zoomControlsEnabled = false),
            boreholes = filteredBoreholes,
            heatmapData = null, clusterItems = null, soilLayer = null, projectLayer = null,
            kmlUri = drawingState.pinnedKmlUri, is3dMode = uiState.is3dMode, showHeatmap = uiState.showHeatmap,
            drawingMode = drawingState.drawingMode, drawnPoints = drawingState.drawnPoints, segments = drawingState.segments, radius = drawingState.radius, namedAreas = uiState.namedAreas,

            // 🟢 تمرير الموقع المؤقت لعرض الدبوس الأخضر
            tempBoreholeLocation = tempBoreholeLocation,

            onMapClick = {
                if (drawingState.drawingMode != DrawingMode.NONE) {
                    projectViewModel.addDrawingPoint(it)
                } else {
                    // النقرة العادية تلغي التحديد
                    tempBoreholeLocation = null
                }
            },
            onMapLongClick = { latLng ->
                val clickedArea = uiState.namedAreas.find { area -> PolyUtil.containsLocation(latLng, area.points, false) }
                if (clickedArea != null) {
                    areaToManage = clickedArea
                } else {
                    // تعيين الموقع المؤقت فقط (بدون فتح حوار)
                    tempBoreholeLocation = latLng
                }
            },
            onBoreholeClick = { },
            onAreaClick = { area -> areaToInspect = area }
        )

        MeasurementInfoOverlay(
            drawingState = drawingState,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
        )

        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 80.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            MapSettingsFab(
                currentStyleMode = uiState.mapStyleMode,
                showHeatmap = uiState.showHeatmap,
                is3dMode = uiState.is3dMode,
                isKmlLoaded = drawingState.pinnedKmlUri != null,
                onMapStyleModeChange = projectViewModel::setMapStyleMode,
                onShowHeatmapChange = projectViewModel::toggleHeatmap,
                onIs3dModeChange = projectViewModel::toggle3dMode,
                onLoadKml = onLoadKml,
                onUnloadKml = onUnloadKml
            )
            FloatingDrawingControls(
                drawingState = drawingState,
                isFilterActive = uiState.isPolygonFilterActive,
                onSetDrawingMode = projectViewModel::setDrawingMode,
                onClearDrawing = projectViewModel::clearDrawing,
                onClearFilter = projectViewModel::clearPolygonFilter
            )
        }

        AnimatedVisibility(
            visible = drawingState.drawnPoints.isNotEmpty() && (drawingState.drawingMode == DrawingMode.POLYGON || drawingState.drawingMode == DrawingMode.RECTANGLE || drawingState.drawingMode == DrawingMode.CIRCLE),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 180.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = { showNameAreaDialog = true },
                icon = { Icon(Icons.Default.Check, null) },
                text = { Text(stringResource(R.string.place_area)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        // 🟢 3. بطاقة تأكيد الموقع (تظهر عند وجود علامة مؤقتة)
        AnimatedVisibility(
            visible = tempBoreholeLocation != null,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 160.dp), // فوق الـ Bottom Sheet
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Card(
                elevation = CardDefaults.cardElevation(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Selected Location", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${String.format("%.5f", tempBoreholeLocation?.latitude ?: 0.0)}, ${String.format("%.5f", tempBoreholeLocation?.longitude ?: 0.0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { tempBoreholeLocation = null }) {
                            Text("Cancel")
                        }
                        Button(onClick = { showCreateBoreholeDialog = true }) {
                            Icon(Icons.Default.AddLocation, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Borehole")
                        }
                    }
                }
            }
        }
    }
}