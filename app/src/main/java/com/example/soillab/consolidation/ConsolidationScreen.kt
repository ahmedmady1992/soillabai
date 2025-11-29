package com.example.soillab.consolidation

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack // Corrected import
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.automirrored.outlined.ListAlt // Corrected import
import androidx.compose.material.icons.outlined.Science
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
import com.example.soillab.reports.ConsolidationReportRenderer
import com.example.soillab.ui.components.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidationScreen(
    viewModel: ConsolidationViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String, // Added reportIdToLoad parameter
    onNavigateUp: () -> Unit
) {
    val report by viewModel.reportState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    // Load report if reportIdToLoad is not "new"
    LaunchedEffect(reportIdToLoad) {
        if (reportIdToLoad != "new") {
            viewModel.loadReport(reportIdToLoad)
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)


    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { msgId ->
            snackbarHostState.showSnackbar(context.getString(msgId))
        }
    }

    if (report.selectedBorehole == null) {
        showBoreholeSelector = true
    }


    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = {
                if (report.selectedBorehole == null) {
                    onNavigateUp() // go back if the user dismisses without selection
                }
                showBoreholeSelector = false
            },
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


    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConsolidationDrawerContent(
                testInfo = report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChanged,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.consolidation_test_astm_d2435), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }, // Corrected icon
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Outlined.EditNote, "Edit Header") }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Filled.Save, "Save") }
                        IconButton(onClick = {
                            if (report.result != null) {
                                ConsolidationReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                            } else {
                                Toast.makeText(context, "Please calculate and save the report first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, "Export PDF")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { viewModel.addReading() }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Reading")
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = report.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked), // Corrected to boreholeName
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (report.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item {
                    ConsolidationInputCard(
                        data = report.data,
                        onDataChanged = { viewModel.onDataChanged(it) }
                    )
                }
                item {
                    ConsolidationReadingsCard(
                        readings = report.data.readings,
                        onReadingChanged = { index, reading -> viewModel.onReadingChanged(index, reading) },
                        onRemoveReading = { index -> viewModel.removeReading(index) }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculate() },
                        onLoadExample = viewModel::loadExampleData
                    )
                }
                report.result?.let {
                    item { ConsolidationResultCard(result = it) }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) } // spacer for fab
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidationDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, "Close") }
            }
            HorizontalDivider() // Corrected component
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}


@Composable
fun ConsolidationInputCard(
    data: ConsolidationData,
    onDataChanged: (ConsolidationData) -> Unit
) {
    SectionCard(title = stringResource(R.string.sample_parameters), icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(data.sampleDiameter, { onDataChanged(data.copy(sampleDiameter = it)) }, stringResource(R.string.mr_sample_diameter), Modifier.weight(1f))
                NeuralInput(data.sampleHeight, { onDataChanged(data.copy(sampleHeight = it)) }, stringResource(R.string.mr_sample_height), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(data.specificGravity, { onDataChanged(data.copy(specificGravity = it)) }, stringResource(R.string.specific_gravity_gs), Modifier.weight(1f))
                NeuralInput(data.initialMoisture, { onDataChanged(data.copy(initialMoisture = it)) }, stringResource(R.string.initial_moisture_percent), Modifier.weight(1f))
            }
            NeuralInput(data.finalMoisture, { onDataChanged(data.copy(finalMoisture = it)) }, stringResource(R.string.final_moisture_percent))
        }
    }
}

@Composable
fun ConsolidationReadingsCard(
    readings: List<ConsolidationReading>,
    onReadingChanged: (Int, ConsolidationReading) -> Unit,
    onRemoveReading: (Int) -> Unit
) {
    SectionCard(title = stringResource(R.string.consolidation_readings), icon = Icons.AutoMirrored.Outlined.ListAlt) { // Corrected icon
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            readings.forEachIndexed { index, reading ->
                ConsolidationReadingInputRow(
                    reading = reading,
                    onReadingChanged = { onReadingChanged(index, it) },
                    onRemoveReading = { onRemoveReading(index) },
                    canRemove = readings.size > 1
                )
                if (index < readings.size - 1) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) // Corrected component
                }
            }
        }
    }
}

@Composable
fun ConsolidationReadingInputRow(
    reading: ConsolidationReading,
    onReadingChanged: (ConsolidationReading) -> Unit,
    onRemoveReading: () -> Unit,
    canRemove: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        NeuralInput(reading.pressure, { onReadingChanged(reading.copy(pressure = it)) }, stringResource(R.string.pressure_kpa), Modifier.weight(1f))
        NeuralInput(reading.finalDialReading, { onReadingChanged(reading.copy(finalDialReading = it)) }, stringResource(R.string.final_dial_reading_mm), Modifier.weight(1f))
        if (canRemove) {
            IconButton(onClick = onRemoveReading) {
                Icon(Icons.Default.Delete, "Remove Reading", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}


@Composable
fun ConsolidationResultCard(result: ConsolidationResult) {
    val df = remember { DecimalFormat("#.###") }

    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ResultDisplay(stringResource(R.string.initial_void_ratio_e0), df.format(result.initialVoidRatio))
            ResultDisplay(stringResource(R.string.preconsolidation_pressure_pc_kpa), df.format(result.preconsolidationPressure))
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) // Corrected component
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ResultDisplay(stringResource(R.string.compression_index_cc), df.format(result.compressionIndex), modifier = Modifier.weight(1f))
                ResultDisplay(stringResource(R.string.recompression_index_cr), df.format(result.recompressionIndex), modifier = Modifier.weight(1f))
            }
        }
    }
}