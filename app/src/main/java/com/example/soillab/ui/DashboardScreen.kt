package com.example.soillab.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.kml.MapExporter
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.map.*
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.example.soillab.ui.map.offline.OfflineDownloadDialog
import com.example.soillab.ui.map.offline.OfflineMapViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    offlineMapViewModel: OfflineMapViewModel = hiltViewModel()
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val localTileProvider: LocalTileProvider? = offlineMapViewModel.localTileProvider
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    val snackbarHostState = remember { SnackbarHostState() }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }

    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    // دالة الانتقال للموقع الحالي
    val navigateToCurrentLocation: () -> Unit = {
        if (locationPermission.status.isGranted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    if (location != null) {
                        scope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(location.latitude, location.longitude),
                                    15f
                                )
                            )
                        }
                    } else {
                        Toast.makeText(context, "Location not available", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            locationPermission.launchPermissionRequest()
        }
    }

    // --- State Variables ---
    var showSaveAreaDialog by remember { mutableStateOf(false) }
    var showHeatmapSettings by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showOfflineDownloadDialog by remember { mutableStateOf(false) }
    var areaToInspect by remember { mutableStateOf<com.example.soillab.project.NamedArea?>(null) }
    var tempBoreholeLocation by remember { mutableStateOf<LatLng?>(null) }
    var showCreateBoreholeSheet by remember { mutableStateOf(false) }
    var kmlUri by remember { mutableStateOf<Uri?>(null) }
    var pendingExportContent by remember { mutableStateOf("") }

    // --- Launchers ---
    val kmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) { }
            kmlUri = it
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { safeUri ->
            try {
                context.contentResolver.openOutputStream(safeUri)?.use { outputStream ->
                    outputStream.write(pendingExportContent.toByteArray())
                }
                Toast.makeText(context, "File exported successfully", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrBlank()) {
                Toast.makeText(context, "Searching for: $spokenText", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- Notification ---
    LaunchedEffect(Unit) {
        val result = snackbarHostState.showSnackbar(
            message = "هل ستعمل في منطقة نائية؟ قم بتنزيل الخريطة.",
            actionLabel = "تنزيل",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            showOfflineDownloadDialog = true
        }
    }

    // --- Dialogs ---
    if (showHeatmapSettings) {
        HeatmapSettingsDialog(
            currentRadius = uiState.heatmapRadius,
            currentOpacity = uiState.heatmapOpacity,
            onRadiusChange = { projectViewModel.setHeatmapRadius(it) },
            onOpacityChange = { projectViewModel.setHeatmapOpacity(it) },
            onDismiss = { showHeatmapSettings = false }
        )
    }

    if (showOfflineDownloadDialog) {
        val visibleRegion = cameraPositionState.projection?.visibleRegion
        if (visibleRegion != null) {
            OfflineDownloadDialog(
                bounds = visibleRegion.latLngBounds,
                onDismiss = { showOfflineDownloadDialog = false }
            )
        } else {
            Toast.makeText(context, "الخريطة غير جاهزة بعد، حاول مرة أخرى", Toast.LENGTH_SHORT).show()
            showOfflineDownloadDialog = false
        }
    }

    if (showExportDialog) {
        ExportMapDialog(
            onDismiss = { showExportDialog = false },
            onExport = { format, includeBoreholes, includeAreas ->
                val content = MapExporter.generateExportContent(
                    boreholes = if (includeBoreholes) uiState.boreholes else emptyList(),
                    areas = if (includeAreas) uiState.savedAreas else emptyList(),
                    format = format
                )
                if (content.isNotEmpty()) {
                    pendingExportContent = content
                    showExportDialog = false
                    val fileName = "soil_lab_export_${System.currentTimeMillis()}.${MapExporter.getFileExtension(format)}"
                    createDocumentLauncher.launch(fileName)
                } else {
                    Toast.makeText(context, "No data to export", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showSaveAreaDialog) {
        NameAreaDialog(
            onDismiss = { showSaveAreaDialog = false },
            onConfirm = { name -> projectViewModel.saveAreaAndApplyFilter(name); showSaveAreaDialog = false }
        )
    }

    if (areaToInspect != null) {
        AreaInfoDialog(
            area = areaToInspect!!,
            onDismiss = { areaToInspect = null },
            onDelete = { projectViewModel.deleteArea(areaToInspect!!.id); areaToInspect = null },
            onRename = { newName ->
                projectViewModel.updateAreaName(areaToInspect!!.id, newName)
                areaToInspect = areaToInspect!!.copy(name = newName)
            }
        )
    }

    if (showCreateBoreholeSheet) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            initialLocation = tempBoreholeLocation,
            onDismiss = { showCreateBoreholeSheet = false },
            onBoreholeSelected = { _, _ -> },
            onBoreholeCreated = { showCreateBoreholeSheet = false; tempBoreholeLocation = null }
        )
    }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded, skipHiddenState = true)
    )

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 140.dp,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
        topBar = {}
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {

            // --- استدعاء الخريطة المحدث ---
            DashboardMapContent(
                uiState = uiState,
                onBoreholeClick = { b -> onNavigateToBorehole(b.id, b.name) },
                // تعديل هنا: عند النقر على الخريطة، نخفي العناصر المفتوحة أولاً
                onMapClick = { latLng ->
                    if (tempBoreholeLocation != null) {
                        tempBoreholeLocation = null
                    } else if (areaToInspect != null) {
                        areaToInspect = null
                    } else if (showHeatmapSettings) {
                        showHeatmapSettings = false // إغلاق إعدادات الحرارة إذا كانت مفتوحة
                    } else {
                        projectViewModel.addDrawingPoint(latLng)
                    }
                },
                onAreaClick = { area -> areaToInspect = area },
                onMapLongClick = { latLng ->
                    tempBoreholeLocation = latLng
                    scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLng(latLng)) }
                },
                onDownloadClick = { showOfflineDownloadDialog = true },
                cameraPositionState = cameraPositionState,
                localTileProvider = localTileProvider,
                contentPadding = PaddingValues(bottom = 140.dp),
                tempBoreholeLocation = tempBoreholeLocation,
                kmlUri = kmlUri, // <-- تمرير ملف KML
                hasLocationPermission = locationPermission.status.isGranted, // <-- تمرير حالة الإذن
                modifier = Modifier.fillMaxSize()
            )

            // باقي عناصر الواجهة (شريط البحث، الأزرار، إلخ)
            EnhancedMapSearchBar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp),
                onSearchClick = onNavigateToSearch,
                onVoiceSearchClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search...")
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    }
                    try { voiceSearchLauncher.launch(intent) } catch (e: Exception) {
                        Toast.makeText(context, "Voice search not available", Toast.LENGTH_SHORT).show()
                    }
                },
                onSettingsClick = onNavigateToSettings,
                onProfileClick = { }
            )

            MeasurementInfoOverlay(
                drawingState = uiState.drawingState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
            )

            EnhancedMapOverlayControls(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 85.dp, end = 16.dp),
                uiState = uiState,
                onMapStyleChange = { projectViewModel.setMapStyleMode(it) },
                onToggleHeatmap = { projectViewModel.toggleHeatmap() },
                onHeatmapSettingsClick = { showHeatmapSettings = true },
                onToggle3D = { projectViewModel.toggle3dMode() },
                onRequestLocation = navigateToCurrentLocation,
                onLoadKml = { kmlLauncher.launch(arrayOf("application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz")) },
                isKmlLoaded = kmlUri != null,
                onUnloadKml = { kmlUri = null },
                onExportClick = { showExportDialog = true }
            )

            FloatingDrawingControls(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 160.dp),
                drawingState = uiState.drawingState,
                isFilterActive = uiState.activeFilterArea != null,
                onSetDrawingMode = { projectViewModel.setDrawingMode(it) },
                onClearDrawing = { projectViewModel.clearDrawing() },
                onClearFilter = { projectViewModel.clearPolygonFilter() },
                onSaveArea = { showSaveAreaDialog = true }
            )

            AnimatedVisibility(
                visible = tempBoreholeLocation != null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 160.dp),
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    elevation = CardDefaults.cardElevation(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Selected Location", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = String.format(Locale.US, "%.5f, %.5f", tempBoreholeLocation?.latitude ?: 0.0, tempBoreholeLocation?.longitude ?: 0.0),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(onClick = { showCreateBoreholeSheet = true }) {
                            Icon(Icons.Default.AddLocation, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Create Here")
                        }
                        IconButton(onClick = { tempBoreholeLocation = null }) {
                            Icon(Icons.Default.Close, null)
                        }
                    }
                }
            }
        }
    }
}