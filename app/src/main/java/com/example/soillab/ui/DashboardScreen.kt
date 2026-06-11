package com.example.soillab.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.map.offline.OfflineMapViewModel
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.ai.components.AIFloatingButton
import com.example.soillab.ui.components.MainTopBar
import com.example.soillab.ui.map.DashboardMapContent
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.navigation.AppScreen
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.google.accompanist.permissions.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardRoute(
    projectViewModel: ProjectViewModel = hiltViewModel(),
    offlineMapViewModel: OfflineMapViewModel = hiltViewModel(),
    onTestClick: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    onNavigateToAISpecAdvisor: () -> Unit,
    onLanguageClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onMenuClick: () -> Unit,
    onHeatmapSettingsClick: () -> Unit,
    onExportClick: () -> Unit,
    onKmlLoadClick: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val localTileProvider: LocalTileProvider = offlineMapViewModel.localTileProvider
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()

    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }
    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    var showSaveAreaNameDialog by remember { mutableStateOf(false) }
    var showUpgradeDialog by remember { mutableStateOf(false) }
    
    var areaToInspect by remember { mutableStateOf<com.example.soillab.project.NamedArea?>(null) }
    var tempBoreholeLocation by remember { mutableStateOf<LatLng?>(null) }
    var showCreateBoreholeSheet by remember { mutableStateOf(false) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrBlank()) {
                Toast.makeText(context, context.getString(R.string.searching_for, spokenText), Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        projectViewModel.uiEvent.collect { event ->
            when (event) {
                is ProjectViewModel.UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                is ProjectViewModel.UiEvent.AnimateMapToLocation -> {
                     scope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(event.latLng, 15f)
                        )
                    }
                }
                ProjectViewModel.UiEvent.DismissSaveAreaDialog -> {
                    showSaveAreaNameDialog = false
                }
            }
        }
    }
    
    val onNavigateToCurrentLocation = {
        if (locationPermission.status.isGranted) {
            projectViewModel.requestCurrentLocation()
        } else {
            locationPermission.launchPermissionRequest()
        }
    }

    if (showSaveAreaNameDialog) {
        SaveAreaNameDialog(
            onDismissRequest = { showSaveAreaNameDialog = false },
            onSave = { name, notes -> 
                projectViewModel.saveDrawnArea(name, notes)
                showSaveAreaNameDialog = false
            }
        )
    }

    areaToInspect?.let { area ->
        AreaDetailsBottomSheet(
            area = area,
            onDismiss = { areaToInspect = null },
            onUpdate = { updated -> 
                projectViewModel.updateSavedArea(updated)
                areaToInspect = null
            },
            onDelete = { id -> 
                projectViewModel.deleteSavedArea(id)
                areaToInspect = null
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

    if (showUpgradeDialog) {
        UpgradeToProDialog(
            onDismiss = { showUpgradeDialog = false }
        )
    }

    DashboardScreen(
        uiState = uiState,
        cameraPositionState = cameraPositionState,
        localTileProvider = localTileProvider,
        snackbarHostState = snackbarHostState,
        hasLocationPermission = locationPermission.status.isGranted,
        tempBoreholeLocation = tempBoreholeLocation,
        onMapClick = { latLng ->
            if (tempBoreholeLocation != null) {
                tempBoreholeLocation = null
            } else if (areaToInspect != null) {
                areaToInspect = null
            }
            projectViewModel.addDrawingPoint(latLng)
        },
        onMapLongClick = { latLng ->
            tempBoreholeLocation = latLng
            showCreateBoreholeSheet = true
        },
        onAreaClick = { area -> areaToInspect = area },
        onBoreholeClick = { b -> onNavigateToBorehole(b.boreholeId.toString(), b.boreholeName) },
        onNavigateToCurrentLocation = onNavigateToCurrentLocation,
        onExportClick = onExportClick,
        onKmlLoadClick = onKmlLoadClick,
        onKmlUnloadClick = { projectViewModel.clearKml() },
        onHeatmapSettingsClick = onHeatmapSettingsClick,
        onLanguageClick = onLanguageClick,
        onLogoutClick = onLogoutClick,
        onMenuClick = onMenuClick,
        onVoiceSearchClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            voiceSearchLauncher.launch(intent)
        },
        onSaveArea = { showSaveAreaNameDialog = true },
        onAddNewBorehole = {
            if (locationPermission.status.isGranted) {
                @SuppressLint("MissingPermission")
                 projectViewModel.requestCurrentLocation()
                 scope.launch {
                    val lastLoc = cameraPositionState.position.target
                    tempBoreholeLocation = lastLoc
                    showCreateBoreholeSheet = true
                 }
            } else {
                locationPermission.launchPermissionRequest()
            }
        },
        onTestClick = { testName -> projectViewModel.onNavigate(activity) { onTestClick(testName) } },
        onProjectClick = { pid -> projectViewModel.onNavigate(activity) { onProjectClick(pid) } },
        onNavigateToProjectList = { projectViewModel.onNavigate(activity, onNavigateToProjectList) },
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
        onNavigateToQuickTest = { projectViewModel.onNavigate(activity, onNavigateToQuickTest) },
        onNavigateToLibrary = { projectViewModel.onNavigate(activity, onNavigateToLibrary) },
        onNavigateToSavedReports = { projectViewModel.onNavigate(activity, onNavigateToSavedReports) },
        onNavigateToAISpecAdvisor = { projectViewModel.onNavigate(activity, onNavigateToAISpecAdvisor) },
        onUpgradeClick = { showUpgradeDialog = true },
        projectViewModel = projectViewModel
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(
    uiState: DashboardUiState,
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider,
    snackbarHostState: SnackbarHostState,
    hasLocationPermission: Boolean,
    tempBoreholeLocation: LatLng?,
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onAreaClick: (com.example.soillab.project.NamedArea) -> Unit,
    onBoreholeClick: (Borehole) -> Unit,
    onNavigateToCurrentLocation: () -> Unit,
    onExportClick: () -> Unit,
    onKmlLoadClick: () -> Unit,
    onKmlUnloadClick: () -> Unit,
    onHeatmapSettingsClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onMenuClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSaveArea: () -> Unit,
    onAddNewBorehole: () -> Unit,
    onTestClick: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    onNavigateToAISpecAdvisor: () -> Unit,
    onUpgradeClick: () -> Unit,
    projectViewModel: ProjectViewModel
) {
    val scope = rememberCoroutineScope()
    var isMapExpanded by remember { mutableStateOf(false) }

    val onToggleMapExpansion = { isMapExpanded = !isMapExpanded }

    BottomSheetScaffold(
        topBar = {
            MainTopBar(
                uiState = uiState,
                onMenuClick = onMenuClick,
                onSearchClick = onNavigateToSearch,
                onNotificationClick = { /* TODO */ },
                onProfileClick = onNavigateToSettings,
                onLogoutClick = onLogoutClick,
                onLanguageClick = onLanguageClick
            )
        },
        sheetContent = {
            DashboardSheetContent(
                uiState = uiState,
                onNavigateToProjectList = onNavigateToSavedReports,
                onProjectClick = onProjectClick,
                onTestClick = onTestClick,
                onNavigateToLibrary = onNavigateToLibrary,
                onHydrometerClick = { onTestClick(AppScreen.HYDROMETER.name) },
                onPermeabilityClick = { onTestClick(AppScreen.PERMEABILITY.name) },
                onDcpClick = { onTestClick(AppScreen.DCP.name) },
                onMaterialStrengthClick = { onTestClick(AppScreen.MATERIAL_STRENGTH.name) },
                onFwdClick = { onTestClick(AppScreen.FWD.name) },
                onAggregateSgClick = { onTestClick(AppScreen.AGGREGATE_SG.name) },
                onUnitWeightClick = { onTestClick(AppScreen.AGGREGATE_UNIT_WEIGHT.name) },
                onToggleMapExpansion = onToggleMapExpansion,
                onLanguageClick = onLanguageClick,
                onProfileClick = onNavigateToSettings,
                onMenuClick = onMenuClick,
                onVoiceSearchClick = onVoiceSearchClick,
                onQuickTestClick = onNavigateToQuickTest,
                onUpgradeClick = onUpgradeClick
            )
        },
        scaffoldState = rememberBottomSheetScaffoldState(),
        sheetPeekHeight = 140.dp,
        sheetShape = MaterialTheme.shapes.extraLarge,
        sheetSwipeEnabled = !isMapExpanded,
        sheetDragHandle = null,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            DashboardMapContent(
                uiState = uiState,
                cameraPositionState = cameraPositionState,
                localTileProvider = localTileProvider,
                hasLocationPermission = hasLocationPermission,
                tempBoreholeLocation = tempBoreholeLocation,
                onBoreholeClick = onBoreholeClick,
                onMapClick = onMapClick,
                onAreaClick = onAreaClick,
                onMapLongClick = onMapLongClick,
                onMyLocationClick = onNavigateToCurrentLocation,
                onDrawingModeChange = { projectViewModel.setDrawingMode(it) },
                onUndoDrawing = { projectViewModel.undoLastPoint() },
                onClearDrawing = { projectViewModel.clearDrawing() },
                onSaveArea = onSaveArea,
                contentPadding = PaddingValues(bottom = if (isMapExpanded) 0.dp else 140.dp)
            )

            if (uiState.kmlProcessingProgress != null) {
                LinearProgressIndicator(
                    progress = { uiState.kmlProcessingProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }

        // AI Spec Advisor Button
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = if (isMapExpanded) 16.dp else 160.dp, end = 16.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            AIFloatingButton(onClick = onNavigateToAISpecAdvisor)
        }
        
        // Map Expansion Toggle
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 16.dp, end = 16.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            IconButton(
                onClick = onToggleMapExpansion,
                modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), CircleShape)
            ) {
                Icon(
                    if (isMapExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = "Toggle Map"
                )
            }
        }
    }
}

@Composable
fun UpgradeToProDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("SoilMaster PRO", fontWeight = FontWeight.Black)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Take your engineering work to the next level with PRO features:")
                ProFeatureItem("No Interstitial Advertisements")
                ProFeatureItem("Geotechnical Risk Heatmaps")
                ProFeatureItem("Unlimited Projects & Records")
                ProFeatureItem("Custom Branding & Digital Signature")
                Spacer(Modifier.height(8.dp))
                Text("Support the development of professional geotechnical tools.", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(12.dp)) {
                Text("Upgrade Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Later")
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
private fun ProFeatureItem(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SaveAreaNameDialog(
    onDismissRequest: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Save Measured Area") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Area Name") },
                    placeholder = { Text("e.g., Block A Foundation") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, notes) },
                enabled = name.isNotBlank()
            ) {
                Text("Save Area")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaDetailsBottomSheet(
    area: com.example.soillab.project.NamedArea,
    onDismiss: () -> Unit,
    onUpdate: (com.example.soillab.project.NamedArea) -> Unit,
    onDelete: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(area.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onDelete(area.id) }) {
                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Area Details", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Area Size:")
                        Text("${String.format("%.2f", area.areaSize)} m²", fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Hectares:")
                        Text("${String.format("%.4f", area.areaHectares)} ha", fontWeight = FontWeight.Bold)
                    }
                }
            }

            var notes by remember { mutableStateOf(area.notes) }
            var name by remember { mutableStateOf(area.name) }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Update Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Update Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = { onUpdate(area.copy(name = name, notes = notes)) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = name.isNotBlank() && (name != area.name || notes != area.notes)
            ) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("Save Changes")
            }
        }
    }
}
