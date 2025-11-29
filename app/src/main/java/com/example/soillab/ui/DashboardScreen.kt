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
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.map.*
import com.example.soillab.ui.map.offline.LocalTileProvider
import com.example.soillab.ui.map.offline.OfflineMapViewModel
import com.example.soillab.util.InterstitialAdManager
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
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
    onNavigateToSavedReports: () -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    val localTileProvider: LocalTileProvider = offlineMapViewModel.localTileProvider
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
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
    var kmlUri by remember { mutableStateOf<Uri?>(null) }

    // Interstitial Ad logic
    var navigationCount by remember { mutableIntStateOf(0) }
    val activity = context as Activity

    val showAdThenNavigate: (() -> Unit) -> Unit = { navigateAction ->
        navigationCount++
        if (navigationCount % 4 == 0) {
            InterstitialAdManager.showAd(activity, onAdDismissed = navigateAction)
        } else {
            navigateAction()
        }
    }


    val kmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                try {
                    context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
                kmlUri = it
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
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(500) // Delay ad loading slightly
        InterstitialAdManager.loadAd(context) // Pre-load the ad
        val result = snackbarHostState.showSnackbar(
            message = context.getString(R.string.offline_map_prompt),
            actionLabel = context.getString(R.string.download),
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            // TODO: Show offline download dialog
        }
        projectViewModel.uiEvent.collect { event ->
            when (event) {
                is ProjectViewModel.UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
                ProjectViewModel.UiEvent.DismissSaveAreaDialog -> {
                    showSaveAreaNameDialog = false
                }
            }
        }
    }

    val navigateToCurrentLocation = remember {
        {
            if (locationPermission.status.isGranted) {
                @SuppressLint("MissingPermission")
                fun getLastLocation() {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        if (location != null) {
                            scope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 15f)
                                )
                            }
                        } else {
                            Toast.makeText(context, context.getString(R.string.location_not_available), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                getLastLocation()
            } else {
                locationPermission.launchPermissionRequest()
            }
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

    DashboardScreen(
        uiState = uiState,
        cameraPositionState = cameraPositionState,
        localTileProvider = localTileProvider,
        kmlUri = kmlUri,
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
        onNavigateToCurrentLocation = navigateToCurrentLocation,
        onDownloadClick = { /*TODO: show offline download dialog*/ },
        onExportClick = { /*TODO: show export dialog*/ },
        onKmlLoadClick = { kmlLauncher.launch(arrayOf("application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz")) },
        onKmlUnloadClick = { kmlUri = null },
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
                fun getLastLocationAndShowSheet() {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        tempBoreholeLocation = if (location != null) LatLng(location.latitude, location.longitude) else cameraPositionState.position.target
                        showCreateBoreholeSheet = true
                    }
                }
                getLastLocationAndShowSheet()
            } else {
                locationPermission.launchPermissionRequest()
            }
        },
        onTestClick = { testName -> showAdThenNavigate { onTestClick(testName) } },
        onNavigateToProjectList = { showAdThenNavigate(onNavigateToProjectList) },
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
        onNavigateToQuickTest = { showAdThenNavigate(onNavigateToQuickTest) },
        onNavigateToLibrary = { showAdThenNavigate(onNavigateToLibrary) },
        onNavigateToSavedReports = { showAdThenNavigate(onNavigateToSavedReports) },
        onHydrometerClick = { showAdThenNavigate(onHydrometerClick) },
        onPermeabilityClick = { showAdThenNavigate(onPermeabilityClick) },
        onDcpClick = { showAdThenNavigate(onDcpClick) },
        onMaterialStrengthClick = { showAdThenNavigate(onMaterialStrengthClick) },
        onFwdClick = { showAdThenNavigate(onFwdClick) },
        onAggregateSgClick = { showAdThenNavigate(onAggregateSgClick) },
        onUnitWeightClick = { showAdThenNavigate(onUnitWeightClick) },
        projectViewModel = projectViewModel
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardScreen(
    uiState: DashboardUiState,
    cameraPositionState: CameraPositionState,
    localTileProvider: LocalTileProvider,
    kmlUri: Uri?,
    snackbarHostState: SnackbarHostState,
    hasLocationPermission: Boolean,
    tempBoreholeLocation: LatLng?,
    onMapClick: (LatLng) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onAreaClick: (com.example.soillab.project.NamedArea) -> Unit,
    onBoreholeClick: (Borehole) -> Unit,
    onNavigateToCurrentLocation: () -> Unit,
    onDownloadClick: () -> Unit,
    onExportClick: () -> Unit,
    onKmlLoadClick: () -> Unit,
    onKmlUnloadClick: () -> Unit,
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
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    projectViewModel: ProjectViewModel
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.Expanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState)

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

    // Handle System Back Button
    BackHandler(enabled = isMapExpanded) {
        onToggleMapExpansion()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            DashboardDrawerContent(
                scope = scope,
                drawerState = drawerState,
                onNavigateToSearch = onNavigateToSearch,
                onNavigateToProjectList = onNavigateToProjectList,
                onNavigateToQuickTest = onNavigateToQuickTest,
                onNavigateToLibrary = onNavigateToLibrary,
                onNavigateToSavedReports = onNavigateToSavedReports,
                onShowOfflineDialog = onDownloadClick,
                onKmlLoadClick = onKmlLoadClick,
                onExportClick = onExportClick,
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToDeveloperInfo = onNavigateToDeveloperInfo
            )
        }
    ) {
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
                        onHydrometerClick = onHydrometerClick,
                        onPermeabilityClick = onPermeabilityClick,
                        onDcpClick = onDcpClick,
                        onMaterialStrengthClick = onMaterialStrengthClick,
                        onFwdClick = onFwdClick,
                        onAggregateSgClick = onAggregateSgClick,
                        onUnitWeightClick = onUnitWeightClick,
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
                        kmlUri = kmlUri,
                        hasLocationPermission = hasLocationPermission,
                        tempBoreholeLocation = tempBoreholeLocation,
                        onBoreholeClick = onBoreholeClick,
                        onMapClick = onMapClick,
                        onAreaClick = onAreaClick,
                        onMapLongClick = onMapLongClick,
                        onDownloadClick = onDownloadClick,
                        modifier = Modifier.matchParentSize()
                    )

                    DashboardTopBar(
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onSearchClick = onNavigateToSearch,
                        onVoiceSearchClick = onVoiceSearchClick,
                        isMapExpanded = isMapExpanded,
                        onToggleMapExpansion = onToggleMapExpansion,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )

                    // Drawer "Handle" Protrusion
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isMapExpanded,
                        enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
                        exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(80.dp)
                                .shadow(4.dp, RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
                                .clickable { scope.launch { drawerState.open() } },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // ADD NEW BOREHOLE BUTTON
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isMapExpanded,
                        enter = scaleIn(),
                        exit = scaleOut(),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp)
                    ) {
                        FloatingActionButton(onClick = onAddNewBorehole) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_new_borehole))
                        }
                    }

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
                            MeasurementInfoOverlay(
                                drawingState = uiState.drawingState,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 80.dp)
                            )

                            EnhancedMapOverlayControls(
                                modifier = Modifier.align(Alignment.TopEnd).padding(top = 85.dp, end = 16.dp),
                                uiState = uiState,
                                onMapStyleChange = { projectViewModel.setMapStyleMode(it) },
                                onToggleHeatmap = { projectViewModel.toggleHeatmap() },
                                onHeatmapSettingsClick = onHeatmapSettingsClick,
                                onToggle3D = { projectViewModel.toggle3dMode() },
                                onRequestLocation = onNavigateToCurrentLocation,
                                onLoadKml = onKmlLoadClick,
                                isKmlLoaded = kmlUri != null,
                                onUnloadKml = onKmlUnloadClick,
                                onExportClick = onExportClick
                            )
                            //ادوات الرسم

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
    kmlUri: Uri?,
    hasLocationPermission: Boolean,
    tempBoreholeLocation: LatLng?,
    onBoreholeClick: (Borehole) -> Unit,
    onMapClick: (LatLng) -> Unit,
    onAreaClick: (com.example.soillab.project.NamedArea) -> Unit,
    onMapLongClick: (LatLng) -> Unit,
    onDownloadClick: () -> Unit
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
            onDownloadClick = onDownloadClick,
            cameraPositionState = cameraPositionState,
            localTileProvider = localTileProvider,
            contentPadding = PaddingValues(bottom = 0.dp),
            tempBoreholeLocation = tempBoreholeLocation,
            kmlUri = kmlUri,
            hasLocationPermission = hasLocationPermission,
            modifier = modifier
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardDrawerContent(
    scope: CoroutineScope,
    drawerState: DrawerState,
    onNavigateToSearch: () -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    onShowOfflineDialog: () -> Unit,
    onKmlLoadClick: () -> Unit,
    onExportClick: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit
) {
    ModalDrawerSheet {
        Spacer(Modifier.height(12.dp))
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
            onClick = { scope.launch { drawerState.close() }; onNavigateToSearch() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Folder, null) },
            label = { Text(stringResource(R.string.projects)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToProjectList() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.ai_assistant), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Calculate, null) },
            label = { Text(stringResource(R.string.quick_test_with_en)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToQuickTest() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Outlined.LibraryBooks, null) },
            label = { Text(stringResource(R.string.engineering_library)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToLibrary() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Description, null) },
            label = { Text(stringResource(R.string.reports_archive)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToSavedReports() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.map_tools), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.CloudDownload, null) },
            label = { Text(stringResource(R.string.offline_maps)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onShowOfflineDialog() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Layers, null) },
            label = { Text(stringResource(R.string.kml_layers)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onKmlLoadClick() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.FileDownload, null) },
            label = { Text(stringResource(R.string.export_map)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onKmlLoadClick() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        Spacer(Modifier.weight(1f))

        // Developer Info
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Info, null) },
            label = { Text(stringResource(R.string.developer_info)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToDeveloperInfo() },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Settings, null) },
            label = { Text(stringResource(R.string.settings)) },
            selected = false,
            onClick = { scope.launch { drawerState.close() }; onNavigateToSettings() },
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
                    modifier = Modifier.fillMaxWidth().clickable { onLanguageSelected("en") }.padding(vertical = 12.dp)
                )
                Text(
                    text = stringResource(R.string.language_arabic),
                    modifier = Modifier.fillMaxWidth().clickable { onLanguageSelected("ar") }.padding(vertical = 12.dp)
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

    val activity = context as? Activity
    activity?.let {
        val intent = Intent(it, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        it.startActivity(intent)
        it.finish()
    }
}
