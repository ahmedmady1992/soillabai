package com.example.soillab.aggregate

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    viewModel: AggregateSgViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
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
            onBoreholeCreated = { _ -> showBoreholeSelector = false }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AggregateSgDrawerContent(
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
                            testName = "Aggregate Specific Gravity",
                            resultValue = res.avgBulkDryGs,
                            unit = " (Bulk SG)",
                            isPassing = null,
                            additionalContext = "Type: ${uiState.testType}, Absorption: ${String.format("%.2f", res.avgAbsorption)}%"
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
                                    Text(stringResource(R.string.agg_sg_abs_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.AGGREGATE_SG.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (uiState.selectedTab) {
                        0 -> AggregateSgInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> AggregateSgDataTab(uiState, viewModel)
                        2 -> AggregateSgResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgInfoTab(state: AggregateSgUiState, onLinkBorehole: () -> Unit, viewModel: AggregateSgViewModel) {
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

        SectionCard(title = stringResource(R.string.agg_sg_type_label), icon = Icons.Outlined.Tune) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SegmentedControl(
                    label = stringResource(R.string.test_method),
                    options = listOf("Coarse (C127)", "Fine (C128)"),
                    selectedIndex = if (state.testType == AggregateSgTestType.COARSE) 0 else 1,
                    onOptionSelected = { viewModel.onTestTypeChange(if (it == 0) AggregateSgTestType.COARSE else AggregateSgTestType.FINE) }
                )

                NeuralInput(
                    value = state.data.testTemperature,
                    onValueChange = { viewModel.onTemperatureChange(it) },
                    label = stringResource(R.string.temperature_c)
                )

                if (state.testType == AggregateSgTestType.COARSE) {
                    var expanded by remember { mutableStateOf(false) }
                    val nmasOptions = listOf("12.5 mm (1/2 in.)", "19.0 mm (3/4 in.)", "25.0 mm (1 in.)", "37.5 mm (1 1/2 in.)")
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = state.data.nmas,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.uw_nmas_label)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            nmasOptions.forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = { viewModel.onNmasChange(option); expanded = false })
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(stringResource(R.string.astm_execution_guide), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                    Text(
                        text = if (state.testType == AggregateSgTestType.COARSE)
                            stringResource(R.string.agg_sg_min_sample_mass_req, AggregateSgData.getMinimumSampleMass(state.data.nmas))
                        else stringResource(R.string.agg_sg_fine_req_note),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun AggregateSgDataTab(state: AggregateSgUiState, viewModel: AggregateSgViewModel) {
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
                        Text(stringResource(R.string.agg_sg_example_desc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(onClick = { viewModel.loadExampleData() }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.randomize))
                    }
                }
            }
        }

        itemsIndexed(state.data.trials) { index, trial ->
            TrialCard(
                index = index,
                trial = trial,
                testType = state.testType,
                onUpdate = { viewModel.updateTrial(it) },
                onRemove = { viewModel.removeTrial(trial.id) }
            )
        }

        item {
            OutlinedButton(onClick = { viewModel.addTrial() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.gs_add_trial))
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun TrialCard(index: Int, trial: AggregateSgTrial, testType: AggregateSgTestType, onUpdate: (AggregateSgTrial) -> Unit, onRemove: () -> Unit) {
    SectionCard(
        title = "${stringResource(R.string.gs_trial_no)} ${index + 1}",
        icon = Icons.Outlined.Science,
        action = { IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(
                value = trial.dryMass,
                onValueChange = { onUpdate(trial.copy(dryMass = it)) },
                label = stringResource(R.string.agg_dry_mass_a)
            )
            NeuralInput(
                value = trial.ssdMass,
                onValueChange = { onUpdate(trial.copy(ssdMass = it)) },
                label = stringResource(if (testType == AggregateSgTestType.COARSE) R.string.agg_ssd_mass_b else R.string.agg_ssd_mass_s)
            )
            
            if (testType == AggregateSgTestType.COARSE) {
                NeuralInput(
                    value = trial.submergedMass,
                    onValueChange = { onUpdate(trial.copy(submergedMass = it)) },
                    label = stringResource(R.string.agg_submerged_mass_c)
                )
            } else {
                NeuralInput(
                    value = trial.pycWaterMass,
                    onValueChange = { onUpdate(trial.copy(pycWaterMass = it)) },
                    label = stringResource(R.string.agg_pyc_water_b)
                )
                NeuralInput(
                    value = trial.pycSampleWaterMass,
                    onValueChange = { onUpdate(trial.copy(pycSampleWaterMass = it)) },
                    label = stringResource(R.string.agg_pyc_sample_water_c)
                )
            }
        }
    }
}

@Composable
fun AggregateSgResultsTab(state: AggregateSgUiState) {
    if (state.result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QueryStats, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                Text(stringResource(R.string.no_results_yet), color = MaterialTheme.colorScheme.outline)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            UnifiedAggregateSgResultDashboard(state.result!!)
        }
    }
}

@Composable
fun UnifiedAggregateSgResultDashboard(result: AggregateSgResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric(stringResource(R.string.agg_bulk_dry_sg), String.format(Locale.US, "%.3f", result.avgBulkDryGs))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric(stringResource(R.string.agg_absorption), String.format(Locale.US, "%.2f%%", result.avgAbsorption))
            }
        }

        SectionCard(title = stringResource(R.string.analysis_details), icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay(stringResource(R.string.agg_bulk_ssd_sg), String.format(Locale.US, "%.3f", result.avgBulkSsdGs))
                ResultDisplay(stringResource(R.string.agg_apparent_sg), String.format(Locale.US, "%.3f", result.avgApparentGs))
                HorizontalDivider()
                val qualityText = if (result.avgAbsorption < 2.0) stringResource(R.string.agg_sg_quality_check_low) else stringResource(R.string.agg_sg_quality_check_high)
                Text(stringResource(R.string.agg_sg_quality_check_label, qualityText), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
