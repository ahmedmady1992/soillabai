
package com.example.soillab.aggregate

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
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
import com.example.soillab.reports.AggregateSgReportRenderer
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    viewModel: AggregateSgViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
     LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }


    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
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
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.agg_sg_abs_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                        }
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                             if (report != null) {
                                AggregateSgReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                             } else {
                                 Toast.makeText(context, "Please calculate and save the report first.", Toast.LENGTH_SHORT).show()
                             }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.test_method), icon = Icons.Outlined.Tune) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FilterChip(
                                selected = uiState.testType == AggregateSgTestType.COARSE,
                                onClick = { viewModel.onTestTypeChange(AggregateSgTestType.COARSE) },
                                label = { Text(stringResource(R.string.agg_coarse_c127)) }
                            )
                            FilterChip(
                                selected = uiState.testType == AggregateSgTestType.FINE,
                                onClick = { viewModel.onTestTypeChange(AggregateSgTestType.FINE) },
                                label = { Text(stringResource(R.string.agg_fine_c128)) }
                            )
                        }
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.measurements), icon = Icons.Outlined.Science) {
                        AnimatedVisibility(visible = uiState.testType == AggregateSgTestType.COARSE) {
                            CoarseAggDataInputs(
                                dryMass = uiState.coarseDryMass,
                                ssdMass = uiState.coarseSsdMass,
                                submergedMass = uiState.coarseSubmergedMass,
                                onDataChange = viewModel::onCoarseInputChanged
                            )
                        }
                        AnimatedVisibility(visible = uiState.testType == AggregateSgTestType.FINE) {
                            FineAggDataInputs(
                                dryMass = uiState.fineDryMass,
                                pycWater = uiState.pycnometerWaterMass,
                                pycSampleWater = uiState.pycnometerSampleWaterMass,
                                ssdMass = uiState.fineSsdMass,
                                onDataChange = viewModel::onFineInputChanged
                            )
                        }
                    }
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculateSg,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.isCalculated) {
                    item {
                        AggregateSgResultPanel(
                            bulkDry = uiState.bulkDryGs,
                            bulkSsd = uiState.bulkSsdGs,
                            apparent = uiState.apparentGs,
                            absorption = uiState.absorption
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun CoarseAggDataInputs(
    dryMass: String,
    ssdMass: String,
    submergedMass: String,
    onDataChange: (String, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, ssdMass, submergedMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)"
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, it, submergedMass) },
            label = stringResource(R.string.agg_ssd_mass_b) + " (g)"
        )
        NeuralInput(
            value = submergedMass,
            onValueChange = { onDataChange(dryMass, ssdMass, it) },
            label = stringResource(R.string.agg_submerged_mass_c) + " (g)"
        )
    }
}

@Composable
fun FineAggDataInputs(
    dryMass: String,
    pycWater: String,
    pycSampleWater: String,
    ssdMass: String,
    onDataChange: (String, String, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, pycWater, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)"
        )
        NeuralInput(
            value = pycWater,
            onValueChange = { onDataChange(dryMass, it, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_pyc_water_b) + " (g)"
        )
        NeuralInput(
            value = pycSampleWater,
            onValueChange = { onDataChange(dryMass, pycWater, it, ssdMass) },
            label = stringResource(R.string.agg_pyc_sample_water_c) + " (g)"
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, pycWater, pycSampleWater, it) },
            label = stringResource(R.string.agg_ssd_mass_s) + " (g)"
        )
    }
}

@Composable
fun AggregateSgResultPanel(
    bulkDry: Double?,
    bulkSsd: Double?,
    apparent: Double?,
    absorption: Double?
) {
    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_dry_sg),
            value = bulkDry?.let { String.format(Locale.US, "%.3f", it) } ?: "-",
            isPrimary = true
        )
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_ssd_sg),
            value = bulkSsd?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        ResultDisplay(
            title = stringResource(R.string.agg_apparent_sg),
            value = apparent?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = stringResource(R.string.agg_absorption),
            value = absorption?.let { String.format(Locale.US, "%.2f %%", it) } ?: "-",
            isPrimary = true
        )
    }
}
