package com.example.soillab.ui

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.project.ReportSummaryCard
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.reports.ReportCategory
import com.example.soillab.reports.ReportsUiState
import com.example.soillab.reports.ReportsViewModel as ReportsVm
import com.example.soillab.reports.ReportCategory as Category
import com.example.soillab.ui.SettingsViewModel
import com.example.soillab.ui.components.MainTopBar
import com.example.soillab.ui.components.TestsHubContent
import com.example.soillab.ui.components.UniversalNavigationDrawer
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.ui.DashboardRoute
import com.example.soillab.util.LanguageViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import com.example.soillab.ui.map.HeatmapSettingsDialog
import com.example.soillab.ui.map.ExportMapDialog
import com.example.soillab.ui.components.LanguageSelectionDialog
import kotlinx.coroutines.launch

enum class MainTab { DASHBOARD, TEST_HUB, ARCHIVE, LIBRARY }

@Composable
fun MainContainerScreen(
    onTestClick: (String) -> Unit,
    onReportClick: (String, String, String) -> Unit, // New callback
    onProjectClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToAISpecAdvisor: () -> Unit,
    onNavigateToQuickTest: () -> Unit,
    onNavigateToChronometer: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onAsphaltHubClick: () -> Unit,
    onLogoutSuccess: () -> Unit,
    projectViewModel: ProjectViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    reportsViewModel: ReportsViewModel = hiltViewModel(),
    languageViewModel: LanguageViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var currentTab by remember { mutableStateOf(MainTab.TEST_HUB) } // Start at Tests Hub
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showHeatmapSettings by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    val uiState by projectViewModel.uiState.collectAsState()
    val currentLanguage by languageViewModel.currentLanguage.collectAsState()

    val kmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                try {
                    context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
                projectViewModel.loadKmlFile(it)
                currentTab = MainTab.DASHBOARD // Switch to map to see results
            }
        }
    )

    // Sync current tab to MainActivity for PiP/Bubble logic
    LaunchedEffect(currentTab) {
        (context as? com.example.soillab.MainActivity)?.updateCurrentTab(currentTab)
    }

    // Observe user messages from various ViewModels
    LaunchedEffect(Unit) {
        reportsViewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        com.example.soillab.util.InterstitialAdManager.loadAd(context)
    }

    val onCloseDrawer = { scope.launch { drawerState.close() }; Unit }
    val onOpenDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    UniversalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentTab != MainTab.DASHBOARD || drawerState.isOpen,
        onNavigateToProjectList = onNavigateToProjectList,
        onNavigateToLibrary = onNavigateToLibrary,
        onNavigateToSettings = onNavigateToSettings,
        onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
        onNavigateToSavedReports = { currentTab = MainTab.ARCHIVE; onCloseDrawer() },
        onNavigateToAISpecAdvisor = { onNavigateToAISpecAdvisor(); onCloseDrawer() },
        onKmlLoadClick = { 
            kmlLauncher.launch(arrayOf("application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz"))
            onCloseDrawer() 
        },
        onKmlUnloadClick = { projectViewModel.clearKml(); onCloseDrawer() },
        onHeatmapSettingsClick = { showHeatmapSettings = true; onCloseDrawer() },
        onExportClick = { showExportDialog = true; onCloseDrawer() },
        onCloseDrawer = onCloseDrawer
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentTab == MainTab.TEST_HUB,
                        onClick = { currentTab = MainTab.TEST_HUB },
                        icon = { Icon(Icons.Default.Science, null) },
                        label = { Text(stringResource(R.string.test_hub)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.DASHBOARD,
                        onClick = { currentTab = MainTab.DASHBOARD },
                        icon = { Icon(Icons.Default.Public, null) },
                        label = { Text(stringResource(R.string.tab_map)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.ARCHIVE,
                        onClick = { currentTab = MainTab.ARCHIVE },
                        icon = { Icon(Icons.Default.Archive, null) },
                        label = { Text(stringResource(R.string.archive_tab)) }
                    )
                    NavigationBarItem(
                        selected = currentTab == MainTab.LIBRARY,
                        onClick = { currentTab = MainTab.LIBRARY },
                        icon = { Icon(Icons.Default.MenuBook, null) },
                        label = { Text(stringResource(R.string.library_tab)) }
                    )
                }
            }
        ) { scaffoldPadding ->
            Box(modifier = Modifier.padding(scaffoldPadding)) {
                when (currentTab) {
                    MainTab.DASHBOARD -> DashboardRoute(
                        projectViewModel = projectViewModel,
                        onTestClick = onTestClick,
                        onProjectClick = onProjectClick,
                        onNavigateToProjectList = onNavigateToProjectList,
                        onNavigateToBorehole = onNavigateToBorehole,
                        onNavigateToSettings = onNavigateToSettings,
                        onNavigateToDeveloperInfo = onNavigateToDeveloperInfo,
                        onNavigateToAISpecAdvisor = onNavigateToAISpecAdvisor,
                        onNavigateToSavedReports = { currentTab = MainTab.ARCHIVE },
                        onNavigateToQuickTest = onNavigateToQuickTest,
                        onNavigateToLibrary = onNavigateToLibrary,
                        onNavigateToSearch = onNavigateToSearch,
                        onMenuClick = onOpenDrawer,
                        onLanguageClick = { showLanguageDialog = true },
                        onLogoutClick = { 
                            settingsViewModel.logout()
                            onLogoutSuccess()
                        },
                        onHeatmapSettingsClick = { showHeatmapSettings = true },
                        onExportClick = { showExportDialog = true },
                        onKmlLoadClick = { 
                            kmlLauncher.launch(arrayOf("application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz"))
                        }
                    )

                        MainTab.TEST_HUB -> TestsHubTabContent(
                        onMenuClick = onOpenDrawer,
                        onProfileClick = onNavigateToSettings,
                        onLogoutClick = { 
                            settingsViewModel.logout()
                            onLogoutSuccess()
                        },
                        onLanguageClick = { showLanguageDialog = true },
                        onSearchClick = onNavigateToSearch,
                        onTestClick = onTestClick,
                        onAsphaltClick = onAsphaltHubClick,
                        onQuickTestClick = onNavigateToQuickTest,
                        onChronometerClick = onNavigateToChronometer,
                        projectViewModel = projectViewModel
                    )

                    MainTab.ARCHIVE -> ReportsHubTabContent(
                        onMenuClick = onOpenDrawer,
                        onProfileClick = onNavigateToSettings,
                        onLogoutClick = { 
                            settingsViewModel.logout()
                            onLogoutSuccess()
                        },
                        onLanguageClick = { showLanguageDialog = true },
                        onSearchClick = onNavigateToSearch,
                        onTestClick = onTestClick,
                        onReportClick = onReportClick,
                        projectViewModel = projectViewModel,
                        onRefreshArchive = { reportsViewModel.refreshArchive() }
                    )

                    MainTab.LIBRARY -> com.example.soillab.library.LibraryScreen(
                        onNavigateBack = { currentTab = MainTab.TEST_HUB }
                    )
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguageCode = currentLanguage,
            onDismissRequest = { showLanguageDialog = false },
            onLanguageSelected = { languageCode ->
                languageViewModel.setLanguage(languageCode)
                showLanguageDialog = false
            }
        )
    }

    if (showHeatmapSettings) {
        HeatmapSettingsDialog(
            isEnabled = uiState.isHeatmapEnabled,
            currentRadius = uiState.heatmapRadius,
            currentOpacity = uiState.heatmapOpacity,
            currentCriterion = uiState.heatmapCriterion,
            isPro = uiState.userProfile?.isProUser ?: false,
            onEnabledChange = { projectViewModel.toggleHeatmap() },
            onRadiusChange = { projectViewModel.setHeatmapRadius(it) },
            onOpacityChange = { projectViewModel.setHeatmapOpacity(it) },
            onCriterionChange = { projectViewModel.setHeatmapCriterion(it) },
            onUpgradeClick = { 
                showHeatmapSettings = false
            },
            onDismiss = { showHeatmapSettings = false }
        )
    }

    if (showExportDialog) {
        ExportMapDialog(
            onDismiss = { showExportDialog = false },
            onExport = { format, includeBoreholes, includeAreas ->
                // Handle export logic here or in ViewModel
                showExportDialog = false
            }
        )
    }
}

@Composable
fun TestsHubTabContent(
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTestClick: (String) -> Unit,
    onAsphaltClick: () -> Unit,
    onQuickTestClick: () -> Unit,
    onChronometerClick: () -> Unit,
    projectViewModel: ProjectViewModel
) {
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()
    
    Scaffold(
        topBar = {
            MainTopBar(
                uiState = uiState,
                onMenuClick = onMenuClick,
                onSearchClick = onSearchClick,
                onNotificationClick = {},
                onProfileClick = onProfileClick,
                onLogoutClick = onLogoutClick,
                onLanguageClick = onLanguageClick
            )
        }
    ) { padding ->
        TestsHubContent(
            modifier = Modifier.padding(padding),
            onTestClick = onTestClick,
            onHydrometerClick = { onTestClick("HYDROMETER") },
            onPermeabilityClick = { onTestClick("PERMEABILITY") },
            onDcpClick = { onTestClick("DCP") },
            onMaterialStrengthClick = { onTestClick("MATERIAL_STRENGTH") },
            onFwdClick = { onTestClick("FWD") },
            onAggregateSgClick = { onTestClick("AGGREGATE_SG") },
            onUnitWeightClick = { onTestClick("AGGREGATE_UNIT_WEIGHT") },
            onAsphaltClick = onAsphaltClick,
            onQuickTestClick = onQuickTestClick,
            onChronometerClick = onChronometerClick
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsHubTabContent(
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onLanguageClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTestClick: (String) -> Unit,
    onReportClick: (String, String, String) -> Unit,
    projectViewModel: ProjectViewModel,
    onRefreshArchive: () -> Unit,
    reportsViewModel: ReportsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by reportsViewModel.uiState.collectAsStateWithLifecycle()
    val dashboardUiState by projectViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        onRefreshArchive()
    }
    
    Scaffold(
        topBar = {
            MainTopBar(
                uiState = dashboardUiState,
                onMenuClick = onMenuClick,
                onSearchClick = onSearchClick,
                onNotificationClick = {},
                onProfileClick = onProfileClick,
                onLogoutClick = onLogoutClick,
                onLanguageClick = onLanguageClick
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Stage 2: Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { reportsViewModel.updateSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search by Sample No or Test Type...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    { IconButton(onClick = { reportsViewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Clear, null)
                    }}
                } else null,
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            )

            // Stage 1: Category Chips
            ScrollableTabRow(
                selectedTabIndex = uiState.selectedCategory.ordinal,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                divider = {},
                indicator = {}
            ) {
                ReportCategory.entries.forEach { category ->
                    val selected = uiState.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { reportsViewModel.updateCategory(category) },
                        label = { Text(category.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.padding(end = 8.dp),
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.filteredReports.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Archive, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (uiState.searchQuery.isEmpty()) "No Saved Reports Found" else "No matching results",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.filteredReports) { report ->
                        ReportSummaryCard(
                            report = report,
                            onClick = { 
                                if (report.hasLocalDetails) {
                                    onReportClick(report.boreholeId ?: "new", report.reportId, report.testType)
                                } else {
                                    reportsViewModel.syncReportManually(report)
                                    Toast.makeText(context, "Downloading report details...", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onDelete = { reportsViewModel.deleteReport(report) },
                            onPreviewClick = { reportsViewModel.setPreviewReport(report) },
                            onExportClick = { 
                                reportsViewModel.exportReportToPdf(context as Activity, report) { uri, fileName ->
                                    uri?.let { shareReport(context, it, fileName) }
                                }
                            },
                            onSyncClick = {
                                reportsViewModel.syncReportManually(report)
                                Toast.makeText(context, "Syncing report...", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // Stage 3: Quick Preview Bottom Sheet
    uiState.selectedReportForPreview?.let { report ->
        ModalBottomSheet(
            onDismissRequest = { reportsViewModel.setPreviewReport(null) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = { reportsViewModel.setPreviewReport(null) }) {
                        Icon(Icons.Default.Close, null)
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = try { AppScreen.valueOf(report.testType).title } catch (e: Exception) { report.testType },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Standard: ${try { AppScreen.valueOf(report.testType).standard } catch (e: Exception) { "ASTM/AASHTO" }}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        HorizontalDivider(Modifier.padding(vertical = 12.dp))
                        Text(
                            text = report.summaryText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Sample No: ${report.sampleNo} • Date: ${report.testDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            reportsViewModel.setPreviewReport(null)
                            onReportClick(report.boreholeId ?: "new", report.reportId, report.testType)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Edit")
                    }

                    if (!report.isSynced) {
                        Button(
                            onClick = {
                                reportsViewModel.syncReportManually(report)
                                reportsViewModel.setPreviewReport(null)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.CloudUpload, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sync")
                        }
                    }
                    
                    OutlinedButton(
                        onClick = {
                            reportsViewModel.setPreviewReport(null)
                            reportsViewModel.exportReportToPdf(context as Activity, report) { uri, fileName ->
                                uri?.let { shareReport(context, it, fileName) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share")
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

private fun shareReport(context: android.content.Context, uri: android.net.Uri, fileName: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        putExtra(android.content.Intent.EXTRA_SUBJECT, fileName)
        putExtra(android.content.Intent.EXTRA_TITLE, fileName)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        
        // For Android 10+ to show the correct preview title/icon
        clipData = android.content.ClipData.newRawUri(null, uri)
    }
    context.startActivity(android.content.Intent.createChooser(intent, "Share Engineering Report"))
}
