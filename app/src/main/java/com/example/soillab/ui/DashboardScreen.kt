package com.example.soillab.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity // Added back
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource // Added this import
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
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
import com.example.soillab.R // Import R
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
    val localTileProvider: LocalTileProvider = offlineMapViewModel.localTileProvider
    val context = LocalContext.current
    // val activity = (LocalContext.current as? Activity) // Removed unused variable
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }
    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)
    var showLanguageDialog by remember { mutableStateOf(false) }
    var isMapExpanded by remember { mutableStateOf(false) }

    // Navigation Drawer Content
    val drawerContent = @Composable {
        ModalDrawerSheet {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.toolbox),
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider()
            // Replaced DrawerItem with NavigationDrawerItem and added necessary imports
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.Search, null) }, label = { Text(stringResource(R.string.global_search)) }, selected = false, onClick = { scope.launch { drawerState.close() }; onNavigateToSearch() }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.Folder, null) }, label = { Text(stringResource(R.string.projects)) }, selected = false, onClick = { scope.launch { drawerState.close() }; onNavigateToProjectList() }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.CloudDownload, null) }, label = { Text(stringResource(R.string.offline_maps)) }, selected = false, onClick = { scope.launch { drawerState.close() }; /* Trigger Download Dialog logic */ }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.Layers, null) }, label = { Text(stringResource(R.string.kml_layers)) }, selected = false, onClick = { scope.launch { drawerState.close() }; /* Load KML logic */ }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.FileDownload, null) }, label = { Text(stringResource(R.string.export_map)) }, selected = false, onClick = { scope.launch { drawerState.close() }; /* Show Export Dialog */ }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))

            NavigationDrawerItem(icon = { Icon(Icons.Outlined.Language, null) }, label = { Text(stringResource(R.string.change_language)) }, selected = false, onClick = {
                scope.launch { drawerState.close() }
                showLanguageDialog = true
            }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))

            Spacer(Modifier.weight(1f))
            NavigationDrawerItem(icon = { Icon(Icons.Outlined.Settings, null) }, label = { Text(stringResource(R.string.settings)) }, selected = false, onClick = { scope.launch { drawerState.close() }; onNavigateToSettings() }, modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding))
            Spacer(Modifier.height(12.dp))
        }
    }
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.select_language)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.arabic),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                val localeList = LocaleListCompat.forLanguageTags("ar")
                                AppCompatDelegate.setApplicationLocales(localeList)
                                showLanguageDialog = false
                            }
                            .padding(vertical = 12.dp)
                    )
                    Text(
                        text = stringResource(R.string.english),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                val localeList = LocaleListCompat.forLanguageTags("en")
                                AppCompatDelegate.setApplicationLocales(localeList)
                                showLanguageDialog = false
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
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
                        Toast.makeText(context, context.getString(R.string.location_not_available), Toast.LENGTH_SHORT).show()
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
            try { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { } // Replaced e with _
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
                Toast.makeText(context, context.getString(R.string.file_exported_successfully), Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, context.getString(R.string.export_failed, e.localizedMessage), Toast.LENGTH_LONG).show()
            }
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) { // Resolved Activity.RESULT_OK
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrBlank()) {
                Toast.makeText(context, context.getString(R.string.searching_for, spokenText), Toast.LENGTH_SHORT).show()
            }
        }
    }

    // --- Notification ---
    LaunchedEffect(Unit) {
        val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.offline_map_prompt),
            actionLabel = context.getString(R.string.download),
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
            Toast.makeText(context, context.getString(R.string.map_not_ready_yet), Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, context.getString(R.string.no_data_to_export), Toast.LENGTH_SHORT).show()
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = drawerContent,
        gesturesEnabled = true
    ) {
        val scaffoldState = rememberBottomSheetScaffoldState(
            bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded, skipHiddenState = true)
        )

        LaunchedEffect(isMapExpanded) {
            if (isMapExpanded) {
                scaffoldState.bottomSheetState.partialExpand()
            } else {
                scaffoldState.bottomSheetState.expand()
            }
        }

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

                // --- Collapsible Map Section ---
                AnimatedVisibility(
                    visible = isMapExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    DashboardMapContent(
                        uiState = uiState,
                        onBoreholeClick = { b -> onNavigateToBorehole(b.boreholeId.toString(), b.boreholeName) }, // Corrected .id and .name
                        onMapClick = { latLng ->
                            if (tempBoreholeLocation != null) {
                                tempBoreholeLocation = null
                            } else if (areaToInspect != null) {
                                areaToInspect = null
                            } else if (showHeatmapSettings) {
                                showHeatmapSettings = false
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
                        contentPadding = PaddingValues(bottom = 0.dp),
                        tempBoreholeLocation = tempBoreholeLocation,
                        kmlUri = kmlUri,
                        hasLocationPermission = locationPermission.status.isGranted,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Toolbar overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, stringResource(R.string.menu))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigateToSearch() }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(stringResource(R.string.search_borehole_hint), color = MaterialTheme.colorScheme.outline)
                            }
                            IconButton(onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, context.getString(R.string.speak_to_search))
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                }
                                try { voiceSearchLauncher.launch(intent) } catch (_: Exception) { // Replaced e with _
                                    Toast.makeText(context, context.getString(R.string.voice_search_not_available), Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Mic, stringResource(R.string.voice_search))
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    FilledIconButton(
                        onClick = { isMapExpanded = !isMapExpanded },
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (isMapExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp, stringResource(R.string.toggle_map_view))
                    }
                }

                if (isMapExpanded) {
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
                        onUndo = { projectViewModel.undoLastPoint() },
                        onClearDrawing = { projectViewModel.clearDrawing() },
                        onClearFilter = { projectViewModel.clearPolygonFilter() },
                        onSaveArea = { showSaveAreaDialog = true }
                    )
                }
            }
        }
    }
}