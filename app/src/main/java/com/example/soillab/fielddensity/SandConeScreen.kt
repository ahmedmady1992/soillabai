package com.example.soillab.fielddensity

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.ui.theme.Green500
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeScreen(
    viewModel: SandConeViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onBoreholeSelected(project, borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                projectViewModel.uiState.value.currentProject?.let { currentProject ->
                    viewModel.onBoreholeSelected(currentProject, borehole)
                }
                showBoreholeSelector = false
            }
        )
    }

    if (uiState.showProctorSelector) {
        ProctorSelectorSheet(
            reports = uiState.availableProctorTests,
            onDismiss = { viewModel.toggleProctorSelector(false) },
            onSelected = { viewModel.onProctorReportSelected(it) }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SandConeDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.result?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.FieldDensity(
                            dryDensity = res.dryDensity,
                            moisture = uiState.fieldTestData.moistureContent.toDoubleOrNull() ?: 0.0,
                            compactionPercent = res.compactionPercentage,
                            requiredCompaction = uiState.fieldTestData.requiredCompaction.toDoubleOrNull() ?: 95.0
                        )
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.sand_cone_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.FIELD_DENSITY.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit Header")
                                }
                                IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Open Report"))
                                            },
                                            onError = { _ -> }
                                        )
                                    }
                                }, enabled = uiState.result != null) {
                                    Icon(Icons.Default.PictureAsPdf, null)
                                }
                            }
                        )
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> SandConeInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> SandConeDataTab(uiState, viewModel)
                        2 -> SandConeResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun SandConeInfoTab(state: SandConeUiState, onLinkBorehole: () -> Unit, viewModel: SandConeViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Identity Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onLinkBorehole) {
                    Icon(if (state.boreholeId == null) Icons.Default.Link else Icons.Default.LinkOff, contentDescription = "Toggle Link")
                }
            }
        }

        SectionCard(title = stringResource(R.string.sandcone_calibration_title), icon = Icons.Outlined.Settings) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(value = state.calibrationData.sandDensity, onValueChange = { viewModel.onCalibrationDataChange(state.calibrationData.copy(sandDensity = it)) }, label = stringResource(R.string.sandcone_sand_density_g_cm3))
                NeuralInput(value = state.calibrationData.coneWeight, onValueChange = { viewModel.onCalibrationDataChange(state.calibrationData.copy(coneWeight = it)) }, label = stringResource(R.string.sandcone_cone_weight_g))
            }
        }
    }
}

@Composable
fun SandConeDataTab(state: SandConeUiState, viewModel: SandConeViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Example Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Load random field density measurements", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = { viewModel.loadExampleData() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Randomize")
                    }
                }
            }
        }

        item {
            SectionCard(title = stringResource(R.string.sandcone_field_test_title), icon = Icons.Outlined.EditNote) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NeuralInput(value = state.fieldTestData.initialWeight, onValueChange = { viewModel.onFieldDataChange(state.fieldTestData.copy(initialWeight = it)) }, label = stringResource(R.string.sandcone_initial_weight_g))
                    NeuralInput(value = state.fieldTestData.finalWeight, onValueChange = { viewModel.onFieldDataChange(state.fieldTestData.copy(finalWeight = it)) }, label = stringResource(R.string.sandcone_final_weight_g))
                    NeuralInput(value = state.fieldTestData.wetSoilWeight, onValueChange = { viewModel.onFieldDataChange(state.fieldTestData.copy(wetSoilWeight = it)) }, label = stringResource(R.string.sandcone_wet_soil_weight_g))
                    NeuralInput(value = state.fieldTestData.moistureContent, onValueChange = { viewModel.onFieldDataChange(state.fieldTestData.copy(moistureContent = it)) }, label = "Moisture (%)")
                }
            }
        }

        item {
            UnifiedProctorLinkagePanel(state, viewModel)
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedProctorLinkagePanel(state: SandConeUiState, viewModel: SandConeViewModel) {
    SectionCard(title = stringResource(R.string.compaction_reference_title), icon = Icons.Outlined.Analytics) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Task 2: Smart Import UI
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = state.manualMdd,
                    onValueChange = viewModel::onManualMddChange,
                    label = stringResource(R.string.proctor_mdd_label),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = { viewModel.toggleProctorSelector(true) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ManageSearch, contentDescription = "Import from Proctor")
                }
            }
            
            NeuralInput(
                value = state.fieldTestData.requiredCompaction,
                onValueChange = { viewModel.onFieldDataChange(state.fieldTestData.copy(requiredCompaction = it)) },
                label = stringResource(R.string.required_compaction_pct)
            )

            if (state.selectedProctorTest != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    ListItem(
                        overlineContent = { Text(stringResource(R.string.linked_proctor)) },
                        headlineContent = { Text("${state.selectedProctorTest.test.testInfo.boreholeNo} / ${state.selectedProctorTest.test.testInfo.sampleNo}") },
                        trailingContent = {
                            IconButton(onClick = { viewModel.onProctorReportSelected(null) }) {
                                Icon(Icons.Default.LinkOff, contentDescription = "Unlink")
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorSelectorSheet(
    reports: List<ProctorTestWithDetails>,
    onDismiss: () -> Unit,
    onSelected: (ProctorTestWithDetails) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(16.dp).padding(bottom = 32.dp)) {
            Text(stringResource(R.string.select_proctor_ref), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            
            if (reports.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_proctor_reports_found), color = MaterialTheme.colorScheme.outline)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reports) { item ->
                        ElevatedCard(
                            onClick = { onSelected(item) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ListItem(
                                headlineContent = { Text("Sample: ${item.test.testInfo.sampleNo}") },
                                supportingContent = { 
                                    Text("MDD: ${String.format(Locale.US, "%.3f", item.result?.maxDryDensity)} | OMC: ${item.result?.optimumMoistureContent}%") 
                                },
                                trailingContent = { Text(item.test.testInfo.testDate) },
                                leadingContent = { Icon(Icons.Default.Link, contentDescription = "Link", tint = MaterialTheme.colorScheme.primary) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SandConeResultsTab(state: SandConeUiState) {
    if (state.result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QueryStats, contentDescription = null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                Text(stringResource(R.string.no_results_yet), color = MaterialTheme.colorScheme.outline)
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UnifiedSandConeResultsPanel(state.result!!, state.fieldTestData.requiredCompaction.toDoubleOrNull() ?: 95.0)
        }
    }
}

@Composable
fun UnifiedSandConeResultsPanel(result: SandConeResult, required: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Dry Density", String.format(Locale.US, "%.3f", result.dryDensity))
                VerticalDivider(Modifier.height(40.dp))
                val color = if ((result.compactionPercentage ?: 0.0) >= required) Green500 else MaterialTheme.colorScheme.error
                ResultMetric("Compaction", "${String.format(Locale.US, "%.1f", result.compactionPercentage ?: 0.0)}%")
            }
        }

        SectionCard(title = "Detailed Calculations", icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay("Sand in Hole", String.format(Locale.US, "%.1f g", result.sandInHoleWeight))
                ResultDisplay("Hole Volume", String.format(Locale.US, "%.1f cm³", result.holeVolume))
                ResultDisplay("Wet Density", String.format(Locale.US, "%.3f g/cm³", result.wetDensity))
                HorizontalDivider()
                ResultDisplay("Reference MDD", String.format(Locale.US, "%.3f g/cm³", result.proctorMDD ?: 0.0))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, null) }
            }
            HorizontalDivider()
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange)
        }
    }
}
