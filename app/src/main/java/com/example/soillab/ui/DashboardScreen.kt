package com.example.soillab.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.MainActivity
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.AdBanner
import com.example.soillab.ui.components.BoreholeInfoBottomSheet
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.map.*
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.example.soillab.ui.map.offline.OfflineMapViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.utils.findActivity
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardRoute(
    projectViewModel: ProjectViewModel = hiltViewModel(),
    offlineMapViewModel: OfflineMapViewModel = hiltViewModel(),
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val localTileProvider: LocalTileProvider = offlineMapViewModel.localTileProvider
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }
    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSaveAreaNameDialog by remember { mutableStateOf(false) }
    var areaToInspect by remember { mutableStateOf<com.example.soillab.project.NamedArea?>(null) }
    var tempBoreholeLocation by remember { mutableStateOf<LatLng?>(null) }
    var showCreateBoreholeSheet by remember { mutableStateOf(false) }
    var selectedBorehole by remember { mutableStateOf<Borehole?>(null) }


    val kmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                try {
                    Toast.makeText(context, "جاري تهيئة المشروع...", Toast.LENGTH_SHORT).show()
                    context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: SecurityException) {
                   //
                }
                projectViewModel.importMapFile(it, context)
            }
        }
    )

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrBlank()) {
                Toast.makeText(context, context.getString(R.string.searching_for, spokenText), Toast.LENGTH_SHORT).show()
                // TODO: Navigate to search with spokenText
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
                is ProjectViewModel.UiEvent.AnimateMapToBounds -> {
                    scope.launch {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngBounds(event.bounds, 100), // 100 is padding
                            1000 // duration in ms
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

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            onDismissRequest = { showLanguageDialog = false },
            onLanguageSelected = { languageCode ->
                updateAppLocale(context, languageCode)
                showLanguageDialog = false
            }
        )
    }
    if (showSaveAreaNameDialog) {
        SaveAreaNameDialog(
            onDismissRequest = { showSaveAreaNameDialog = false },
            onSave = { name -> projectViewModel.saveDrawnArea(name) }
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

    selectedBorehole?.let {
        BoreholeInfoBottomSheet(
            borehole = it,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismiss = { selectedBorehole = null },
            onStartTestClick = { onNavigateToBorehole(it.boreholeId.toString(), it.boreholeName) },
            onNavigateClick = {
                val gmmIntentUri = Uri.parse("google.navigation:q=${it.latitude},${it.longitude}")
                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                mapIntent.setPackage("com.google.android.apps.maps")
                context.startActivity(mapIntent)
            },
            onEditClick = { onNavigateToBorehole(it.boreholeId.toString(), it.boreholeName) }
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
        onBoreholeClick = { b -> selectedBorehole = b },
        onNavigateToCurrentLocation = onNavigateToCurrentLocation,
        onExportClick = { /*TODO: show export dialog*/ },
        onKmlLoadClick = { kmlLauncher.launch(arrayOf("*/*")) },
        onKmlUnloadClick = { projectViewModel.clearKmlLayer() },
        onKmlError = { projectViewModel.onKmlRenderFailed() },
        onKmlSuccess = { projectViewModel.onKmlRenderSucceeded() },
        onHeatmapSettingsClick = { /*TODO: show heatmap settings*/ },
        onLanguageClick = { showLanguageDialog = true },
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
        onTestClick = { testName -> context.findActivity()?.let { projectViewModel.onNavigate(it) { onTestClick(testName) } } },
        onNavigateToProjectList = { context.findActivity()?.let { projectViewModel.onNavigate(it, onNavigateToProjectList) } },
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
        onNavigateToQuickTest = { context.findActivity()?.let { projectViewModel.onNavigate(it, onNavigateToQuickTest) } },
        onNavigateToLibrary = { context.findActivity()?.let { projectViewModel.onNavigate(it, onNavigateToLibrary) } },
        onNavigateToSavedReports = { context.findActivity()?.let { projectViewModel.onNavigate(it, onNavigateToSavedReports) } },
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
    onKmlError: () -> Unit,
    onKmlSuccess: () -> Unit,
    onHeatmapSettingsClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSaveArea: () -> Unit,
    onAddNewBorehole: () -> Unit,
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    projectViewModel: ProjectViewModel
) {
    val scope = rememberCoroutineScope()
    val bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.Expanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState)
    val navBottomSheetState = rememberModalBottomSheetState()
    var showNavBottomSheet by remember { mutableStateOf(false) }


    val isMapExpanded by remember {
        derivedStateOf { bottomSheetState.currentValue != SheetValue.Expanded }
    }

    val onToggleMapExpansion: () -> Unit = {
        scope.launch {
            if (bottomSheetState.currentValue == SheetValue.Expanded) {
                bottomSheetState.partialExpand()
            } else {
                bottomSheetState.expand()
            }
        }
    }

    if (showNavBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNavBottomSheet = false },
            sheetState = navBottomSheetState
        ) {
            DashboardDrawerContent(
                onNavigateToSearch = onNavigateToSearch,
                onNavigateToProjectList = onNavigateToProjectList,
                onNavigateToQuickTest = onNavigateToQuickTest,
                onNavigateToLibrary = onNavigateToLibrary,
                onNavigateToSavedReports = onNavigateToSavedReports,
                onShowOfflineDialog = { /* TODO */ },
                onKmlLoadClick = onKmlLoadClick,
                onExportClick = onExportClick,
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
                onClose = {
                    scope.launch {
                        navBottomSheetState.hide()
                    }.invokeOnCompletion {
                        if (!navBottomSheetState.isVisible) {
                            showNavBottomSheet = false
                        }
                    }
                }
            )
        }
    }


    // Handle System Back Button
    BackHandler(enabled = isMapExpanded) {
        onToggleMapExpansion()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BottomSheetScaffold(
            modifier = Modifier.weight(1f),
            scaffoldState = scaffoldState,
            sheetPeekHeight = 140.dp,
            sheetShape = MaterialTheme.shapes.extraLarge,
            sheetSwipeEnabled = !isMapExpanded,
            sheetDragHandle = null, // REMOVED DRAG HANDLE
            snackbarHost = { SnackbarHost(snackbarHostState) },
            sheetContent = {
                DashboardSheetContent(
                    uiState = uiState,
                    onNavigateToProjectList = onNavigateToSavedReports,
                    onProjectClick = { },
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
                    onLanguageClick = onLanguageClick
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                DashboardMapContainer(
                    isExpanded = isMapExpanded,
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
                    onKmlError = onKmlError,
                    onKmlSuccess = onKmlSuccess,
                    modifier = Modifier.matchParentSize()
                )

                MapSearchAndFilterBar()

                ExpandableMapFab(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    onAddBorehole = onAddNewBorehole,
                    onDrawArea = { projectViewModel.setDrawingMode(DrawingMode.POLYGON) },
                    onImportKml = onKmlLoadClick
                )

                // NEW: BACK TO LIST BUTTON (Visible only when map is expanded)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isMapExpanded,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 85.dp) // Adjusted position
                ) {
                    FloatingActionButton(
                        onClick = onToggleMapExpansion,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_to_list)
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isMapExpanded,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MapUtilitiesStack(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 150.dp, end = 16.dp),
                            is3dMode = uiState.is3dMode,
                            onMapStyleChange = { /* TODO */ },
                            onToggle3D = { projectViewModel.toggle3dMode() },
                            onOfflineMapsClick = { /* TODO */ }
                        )

                        FloatingActionButton(
                            onClick = onNavigateToCurrentLocation,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 180.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = "My Location")
                        }

                        FloatingDrawingControls(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 100.dp),
                            drawingState = uiState.drawingState,
                            isFilterActive = uiState.activeFilterArea != null,
                            onSetDrawingMode = { projectViewModel.setDrawingMode(it) },
                            onUndo = { projectViewModel.undoLastPoint() },
                            onClearDrawing = { projectViewModel.clearDrawing() },
                            onClearFilter = { projectViewModel.clearPolygonFilter() },
                            onSaveArea = onSaveArea
                        )
                    }
                }
            }
        }
        AdBanner()
    }
}

@Composable
fun DashboardTopBar(
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    isMapExpanded: Boolean,
    onToggleMapExpansion: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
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
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Default.Menu, stringResource(R.string.menu), tint = MaterialTheme.colorScheme.primary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSearchClick() }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(stringResource(R.string.search_borehole_hint), color = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = onVoiceSearchClick) {
                    Icon(Icons.Default.Mic, stringResource(R.string.voice_search))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        FilledIconButton(
            onClick = onToggleMapExpansion,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            AnimatedContent(targetState = isMapExpanded, label = stringResource(R.string.toggle_map_icon_label)) { expanded ->
                if (expanded) {
                    Icon(Icons.Default.KeyboardArrowDown, stringResource(R.string.toggle_map_view))
                } else {
                    Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.toggle_map_view))
                }
            }
        }
    }
}


@Composable
fun DashboardMapContainer(
    modifier: Modifier = Modifier,
    isExpanded: Boolean,
    uiState: DashboardUiState,
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider?,
    hasLocationPermission: Boolean,
    tempBoreholeLocation: LatLng?,
    onBoreholeClick: (Borehole) -> Unit,
    onMapClick: (LatLng) -> Unit,
    onAreaClick: (com.example.soillab.project.NamedArea) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onMyLocationClick: () -> Unit,
    onKmlError: () -> Unit,
    onKmlSuccess: () -> Unit
) {
    AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        DashboardMapContent(
            uiState = uiState,
            onBoreholeClick = onBoreholeClick,
            onMapClick = onMapClick,
            onAreaClick = onAreaClick,
            onMapLongClick = onMapLongClick,
            onMyLocationClick = onMyLocationClick,
            cameraPositionState = cameraPositionState,
            localTileProvider = localTileProvider,
            contentPadding = PaddingValues(bottom = 0.dp),
            tempBoreholeLocation = tempBoreholeLocation,
            kmlData = uiState.activeKmlData,
            hasLocationPermission = hasLocationPermission,
            onKmlError = onKmlError,
            onKmlSuccess = onKmlSuccess,
            modifier = modifier
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardDrawerContent(
    onNavigateToSearch: () -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    onShowOfflineDialog: () -> Unit,
    onKmlLoadClick: () -> Unit,
    onExportClick: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.padding(12.dp)) {
        Text(
            stringResource(R.string.toolbox),
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        HorizontalDivider()

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Search, null) },
            label = { Text(stringResource(R.string.global_search)) },
            selected = false,
            onClick = { onClose(); onNavigateToSearch() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Folder, null) },
            label = { Text(stringResource(R.string.projects)) },
            selected = false,
            onClick = { onClose(); onNavigateToProjectList() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.ai_assistant), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Calculate, null) },
            label = { Text(stringResource(R.string.quick_test_with_en)) },
            selected = false,
            onClick = { onClose(); onNavigateToQuickTest() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Outlined.LibraryBooks, null) },
            label = { Text(stringResource(R.string.engineering_library)) },
            selected = false,
            onClick = { onClose(); onNavigateToLibrary() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Description, null) },
            label = { Text(stringResource(R.string.reports_archive)) },
            selected = false,
            onClick = { onClose(); onNavigateToSavedReports() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.map_tools), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.CloudDownload, null) },
            label = { Text(stringResource(R.string.offline_maps)) },
            selected = false,
            onClick = { onClose(); onShowOfflineDialog() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Layers, null) },
            label = { Text(stringResource(R.string.kml_layers)) },
            selected = false,
            onClick = { onClose(); onKmlLoadClick() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.FileDownload, null) },
            label = { Text(stringResource(R.string.export_map)) },
            selected = false,
            onClick = { onClose(); onKmlLoadClick() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        Spacer(Modifier.weight(1f))

        // Developer Info
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Info, null) },
            label = { Text(stringResource(R.string.developer_info)) },
            selected = false,
            onClick = { onClose(); onNavigateToDeveloperInfo() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Settings, null) },
            label = { Text(stringResource(R.string.settings)) },
            selected = false,
            onClick = { onClose(); onNavigateToSettings() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        Spacer(Modifier.height(12.dp))
    }
}


@Composable
fun LanguageSelectionDialog(
    onDismissRequest: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.select_language)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.language_english),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageSelected("en") }
                        .padding(vertical = 12.dp)
                )
                Text(
                    text = stringResource(R.string.language_arabic),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLanguageSelected("ar") }
                        .padding(vertical = 12.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveAreaNameDialog(
    onDismissRequest: () -> Unit,
    onSave: (String) -> Unit
) {
    var areaName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(R.string.save_area_title)) },
        text = {
            OutlinedTextField(
                value = areaName,
                onValueChange = { areaName = it },
                label = { Text(stringResource(R.string.area_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(areaName) },
                enabled = areaName.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun updateAppLocale(context: Context, language: String) {
    val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(language)
    AppCompatDelegate.setApplicationLocales(appLocale)

    context.findActivity()?.let {
        val intent = Intent(it, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        it.startActivity(intent)
        it.finish()
    }
}
