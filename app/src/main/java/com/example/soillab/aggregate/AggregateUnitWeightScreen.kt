package com.example.soillab.aggregate

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateUnitWeightScreen(
    viewModel: AggregateUnitWeightViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: com.example.soillab.ui.ai.SpecAdvisorViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isExporting by remember { mutableStateOf(false) }

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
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
            onBoreholeCreated = { _ -> showBoreholeSelector = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AggregateUnitWeightDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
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
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.AggregateQuality(
                            testName = "Aggregate Unit Weight (Bulk Density)",
                            resultValue = res.unitWeight,
                            unit = " kg/m³",
                            isPassing = null,
                            additionalContext = "Method: ${uiState.method}, NMAS: ${uiState.nmas}, Voids: ${res.voidsPercent}%"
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
                                    Text(stringResource(R.string.unit_weight_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM C29", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit Header")
                                }
                                IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        isExporting = true
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                isExporting = false
                                                val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(pdfIntent, "Open Report"))
                                            },
                                            onError = { msg ->
                                                isExporting = false
                                                Toast.makeText(context, "Export failed: $msg", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                }, enabled = uiState.result != null && !isExporting) {
                                    if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    else Icon(Icons.Default.PictureAsPdf, null)
                                }
                            }
                        )
                        TabRow(
                            selectedTabIndex = uiState.selectedTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                Tab(
                                    selected = uiState.selectedTab == index,
                                    onClick = { viewModel.updateTab(index) },
                                    text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) }
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (uiState.selectedTab) {
                        0 -> UnitWeightInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> UnitWeightDataTab(uiState, viewModel)
                        2 -> UnitWeightResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun UnitWeightInfoTab(state: AggregateUnitWeightUiState, onLinkBorehole: () -> Unit, viewModel: AggregateUnitWeightViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DataPanel(title = stringResource(R.string.project_identifiers)) {
            IdentityRow(
                label = stringResource(R.string.location_bh),
                value = state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                onAction = onLinkBorehole,
                actionIcon = if (state.boreholeId == null) Icons.Default.Link else Icons.Default.LinkOff
            )
        }

        SectionCard(title = stringResource(R.string.parameters_label), icon = Icons.Outlined.Tune) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsPanel(state.nmas, state.method, onUpdate = viewModel::onSettingsChange)
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Smart Calibration Mode: Volume is automatically derived from measure weight and water temperature using ASTM C29 density standards.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun UnitWeightDataTab(state: AggregateUnitWeightUiState, viewModel: AggregateUnitWeightViewModel) {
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
                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.example_data), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Simulate multi-trial calibration and determination", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(onClick = { viewModel.loadExampleData() }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.randomize))
                    }
                }
            }
        }

        item {
            SectionCard(title = "Calibration of Measure (Volume)", icon = Icons.Outlined.Build) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.calibrationTrials.forEachIndexed { index, trial ->
                        CalibrationTrialRow(index, trial, onUpdate = viewModel::updateCalibration)
                        if (index < state.calibrationTrials.size - 1) HorizontalDivider(Modifier.padding(vertical = 4.dp), thickness = 0.5.dp)
                    }
                    Button(onClick = viewModel::addCalibrationTrial, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Calibration Trial")
                    }
                }
            }
        }

        item {
            SectionCard(title = "Unit Mass Determination", icon = Icons.Outlined.Scale) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.massTrials.forEachIndexed { index, trial ->
                        MassTrialRow(index, trial, onUpdate = viewModel::updateMassTrial)
                        if (index < state.massTrials.size - 1) HorizontalDivider(Modifier.padding(vertical = 4.dp), thickness = 0.5.dp)
                    }
                    Button(onClick = viewModel::addMassTrial, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Determination Trial")
                    }
                }
            }
        }
        
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
fun CalibrationTrialRow(index: Int, trial: UnitWeightCalibrationTrial, onUpdate: (UnitWeightCalibrationTrial) -> Unit) {
    Column {
        Text("Trial #${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(value = trial.massMeasureAndWater, onValueChange = { onUpdate(trial.copy(massMeasureAndWater = it)) }, label = "Measure + Water (g)", modifier = Modifier.weight(1f))
            NeuralInput(value = trial.massEmptyMeasure, onValueChange = { onUpdate(trial.copy(massEmptyMeasure = it)) }, label = "Empty Measure (g)", modifier = Modifier.weight(1f))
            NeuralInput(value = trial.testTemperature.toString(), onValueChange = { onUpdate(trial.copy(testTemperature = it.toDoubleOrNull() ?: 23.0)) }, label = "T (°C)", modifier = Modifier.width(60.dp))
        }
    }
}

@Composable
fun MassTrialRow(index: Int, trial: UnitWeightMassTrial, onUpdate: (UnitWeightMassTrial) -> Unit) {
    Column {
        Text("Determination #${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = trial.massMeasureAndSample, onValueChange = { onUpdate(trial.copy(massMeasureAndSample = it)) }, label = "Measure + Sample (g)", modifier = Modifier.weight(1f))
            NeuralInput(value = trial.massEmptyMeasure, onValueChange = { onUpdate(trial.copy(massEmptyMeasure = it)) }, label = "Empty Measure (g)", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun UnitWeightResultsTab(state: AggregateUnitWeightUiState) {
    if (!state.isCalculated || state.result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.enter_data_to_analyze), color = MaterialTheme.colorScheme.outline)
        }
        return
    }

    val res = state.result!!
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ResultDisplay(title = stringResource(R.string.unit_weight_title), value = String.format(Locale.US, "%.1f kg/m³", res.unitWeight), isPrimary = true)

        SectionCard(title = "Average Analysis Results", icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay(title = "Calibrated Volume", value = String.format(Locale.US, "%.5f m³", res.measureVolume))
                ResultDisplay(title = stringResource(R.string.unit_weight_title), value = String.format(Locale.US, "%.1f kg/m³", res.unitWeight))
                res.voidsPercent?.let { ResultDisplay(title = stringResource(R.string.uw_voids_pct), value = String.format(Locale.US, "%.1f %%", it)) }
            }
        }

        SectionCard(title = "Void Content Analysis", icon = Icons.Outlined.Hub) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(value = state.bulkSpecificGravity, onValueChange = { /* handled in VM */ }, label = stringResource(R.string.uw_bulk_gs))
                Text("Note: Voids are calculated using the calibrated unit mass and bulk specific gravity (Gs) of the aggregate.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPanel(nmas: String, method: UnitWeightMethod, onUpdate: (String, UnitWeightMethod) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var nmasExpanded by remember { mutableStateOf(false) }
        val nmasOptions = listOf("12.5 mm (1/2 in.)", "19.0 mm (3/4 in.)", "25.0 mm (1 in.)", "37.5 mm (1 1/2 in.)", "75.0 mm (3 in.)")
        ExposedDropdownMenuBox(expanded = nmasExpanded, onExpandedChange = { nmasExpanded = !nmasExpanded }) {
            OutlinedTextField(value = nmas, onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.uw_nmas_label)) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(nmasExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
            ExposedDropdownMenu(expanded = nmasExpanded, onDismissRequest = { nmasExpanded = false }) {
                nmasOptions.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { onUpdate(option, method); nmasExpanded = false }) }
            }
        }

        SegmentedControl(label = stringResource(R.string.uw_method_label), options = listOf("Rodding", "Jigging", "Shoveling"), selectedIndex = method.ordinal, onOptionSelected = { onUpdate(nmas, UnitWeightMethod.entries[it]) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateUnitWeightDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
