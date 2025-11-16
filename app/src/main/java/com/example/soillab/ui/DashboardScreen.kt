package com.example.soillab.ui

import android.Manifest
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
import androidx.compose.foundation.background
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.kml.MapExporter
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.map.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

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
    onUnitWeightClick: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // إعداد الكاميرا
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }

    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    // --- حالات التفاعل (State) ---
    var showSaveAreaDialog by remember { mutableStateOf(false) }
    var showHeatmapSettings by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var areaToInspect by remember { mutableStateOf<com.example.soillab.project.NamedArea?>(null) }
    var tempBoreholeLocation by remember { mutableStateOf<LatLng?>(null) }
    var showCreateBoreholeSheet by remember { mutableStateOf(false) }
    var kmlUri by remember { mutableStateOf<Uri?>(null) }

    // متغير لحفظ محتوى التصدير مؤقتاً قبل الحفظ
    var pendingExportContent by remember { mutableStateOf("") }

    // --- مشغلات (Launchers) ---
    val kmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val contentResolver = context.contentResolver
            try {
                contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
            }
            kmlUri = it
        }
    }

    // مشغل حفظ ملف التصدير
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
                e.printStackTrace()
            }
        }
    }

    // 🟢 مشغل البحث الصوتي
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.get(0)

            if (!spokenText.isNullOrBlank()) {
                Toast.makeText(context, "Searching for: $spokenText", Toast.LENGTH_SHORT).show()
                // ملاحظة: في التطبيق الكامل، يمكنك هنا استدعاء دالة البحث وتمرير النص
                // onNavigateToSearch(spokenText)
            }
        }
    }

    // --- النوافذ (Dialogs) ---
    if (showHeatmapSettings) {
        HeatmapSettingsDialog(
            currentRadius = uiState.heatmapRadius,
            currentOpacity = uiState.heatmapOpacity,
            onRadiusChange = { projectViewModel.setHeatmapRadius(it) },
            onOpacityChange = { projectViewModel.setHeatmapOpacity(it) },
            onDismiss = { showHeatmapSettings = false }
        )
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

                if (content.isEmpty()) {
                    Toast.makeText(context, "No data to export", Toast.LENGTH_SHORT).show()
                } else {
                    pendingExportContent = content
                    showExportDialog = false
                    val fileName = "soil_lab_export_${System.currentTimeMillis()}.${MapExporter.getFileExtension(format)}"
                    createDocumentLauncher.launch(fileName)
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
            onDelete = {
                projectViewModel.deleteArea(areaToInspect!!.id)
                areaToInspect = null
            },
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
            onBoreholeCreated = {
                showCreateBoreholeSheet = false
                tempBoreholeLocation = null
            }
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

            DashboardMapContent(
                uiState = uiState,
                projectViewModel = projectViewModel,
                onNavigateToBorehole = onNavigateToBorehole,
                hasLocationPermission = locationPermission.status.isGranted,
                paddingValues = PaddingValues(bottom = 140.dp),
                cameraPositionState = cameraPositionState,
                onAreaClick = { areaToInspect = it },
                kmlUri = kmlUri,
                tempBoreholeLocation = tempBoreholeLocation,
                onMapLongClick = { latLng ->
                    tempBoreholeLocation = latLng
                    scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLng(latLng)) }
                }
            )

            // 🟢 تحديث شريط البحث ليشمل البحث الصوتي
            EnhancedMapSearchBar(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 50.dp, start = 16.dp, end = 16.dp),
                onSearchClick = onNavigateToSearch,
                onVoiceSearchClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search...")
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    }
                    try {
                        voiceSearchLauncher.launch(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Voice search not available", Toast.LENGTH_SHORT).show()
                    }
                },
                onSettingsClick = onNavigateToSettings,
                onProfileClick = { }
            )

            EnhancedMapOverlayControls(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 120.dp, end = 16.dp),
                uiState = uiState,
                onMapStyleChange = { style -> projectViewModel.setMapStyleMode(style) },
                onToggleHeatmap = { projectViewModel.toggleHeatmap() },
                onHeatmapSettingsClick = { showHeatmapSettings = true },
                onToggle3D = { projectViewModel.toggle3dMode() },
                onRequestLocation = { locationPermission.launchPermissionRequest() },
                onLoadKml = {
                    kmlLauncher.launch(arrayOf("application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz"))
                },
                isKmlLoaded = kmlUri != null,
                onUnloadKml = { kmlUri = null },
                onExportClick = { showExportDialog = true }
            )

            FloatingDrawingControls(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 160.dp),
                drawingState = uiState.drawingState,
                isFilterActive = uiState.activeFilterArea != null,
                onSetDrawingMode = { projectViewModel.setDrawingMode(it) },
                onClearDrawing = { projectViewModel.clearDrawing() },
                onClearFilter = { projectViewModel.clearPolygonFilter() },
                onSaveArea = { showSaveAreaDialog = true }
            )

            MeasurementInfoOverlay(
                drawingState = uiState.drawingState,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 110.dp)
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