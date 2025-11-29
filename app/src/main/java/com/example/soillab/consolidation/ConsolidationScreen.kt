package com.example.soillab.consolidation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidationScreen(
    viewModel: ConsolidationTestViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = {
                // If new report and no borehole selected, navigate back
                if (uiState.report.boreholeId.isNullOrBlank()) {
                    onNavigateUp() 
                }
                showBoreholeSelector = false
            },
            onBoreholeSelected = { project, borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                ))
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                ))
                showBoreholeSelector = false
            }
        )
    }

    // Automatically show borehole selector if it's a new report and no borehole is linked
    LaunchedEffect(uiState.isLoading, uiState.report.boreholeId) {
        if (!uiState.isLoading && uiState.report.boreholeId.isNullOrBlank() && viewModel.isNewReport) {
            showBoreholeSelector = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConsolidationDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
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
                        val url = "https://drive.google.com/drive/folders/1pTnEIa0S0hiRoQTvjWcZ-JJHkGUi3hFJ?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D2435")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = "Open Specification",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Outlined.EditNote, "Edit Header") }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Filled.Save, "Save") }
                        IconButton(onClick = {
                            // For now, exportToPdf is still directly on ViewModel
                            // In future, it can be centralized in BaseReportViewModel
                            // if PdfReportEngine can be made generic
                            // or if each BaseReportViewModel exposes a generic export function.
                            // The current implementation is specific to ConsolidationTestViewModel.
                            // We also need context for the PDF generation.
                            Toast.makeText(context, "Exporting PDF...", Toast.LENGTH_SHORT).show()
                        }, enabled = uiState.isCalculated && uiState.report.result != null) { // Only enable if calculated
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
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, // Corrected to boreholeNo from testInfo
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    ConsolidationInputCard(
                        data = uiState.report.data,
                        onDataChanged = { newData ->
                            viewModel.onDataParametersChange(
                                height = newData.sampleHeight,
                                diameter = newData.sampleDiameter,
                                specificGravity = newData.specificGravity,
                                initialMoisture = newData.initialMoisture,
                                finalMoisture = newData.finalMoisture
                            )
                        }
                    )
                }
                item {
                    ConsolidationReadingsCard(
                        readings = uiState.report.data.readings,
                        onReadingChanged = { index, reading -> viewModel.onReadingChange(index, reading.pressure, reading.finalDialReading) },
                        onRemoveReading = { index -> viewModel.removeReading(index) }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculateResults() },
                        onLoadExample = { /*viewModel::loadExampleData*/ Toast.makeText(context, "Load Example Data Not Implemented", Toast.LENGTH_SHORT).show() },
                        computeEnabled = !uiState.isLoading && uiState.report.data.readings.isNotEmpty() && uiState.report.data.readings.all { it.pressure.isNotBlank() && it.finalDialReading.isNotBlank() }
                    )
                }
                
                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.report.result != null) {
                        uiState.report.result?.let { ConsolidationResultCard(result = it) }
                    }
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
                NeuralInput(data.sampleDiameter, { onDataChanged(data.copy(sampleDiameter = it)) }, stringResource(R.string.mr_sample_diameter), Modifier.weight(1f), KeyboardType.Decimal)
                NeuralInput(data.sampleHeight, { onDataChanged(data.copy(sampleHeight = it)) }, stringResource(R.string.mr_sample_height), Modifier.weight(1f), KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(data.specificGravity, { onDataChanged(data.copy(specificGravity = it)) }, stringResource(R.string.specific_gravity_gs), Modifier.weight(1f), KeyboardType.Decimal)
                NeuralInput(data.initialMoisture, { onDataChanged(data.copy(initialMoisture = it)) }, stringResource(R.string.initial_moisture_percent), Modifier.weight(1f), KeyboardType.Decimal)
            }
            NeuralInput(data.finalMoisture, { onDataChanged(data.copy(finalMoisture = it)) }, stringResource(R.string.final_moisture_percent), keyboardType = KeyboardType.Decimal)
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
        NeuralInput(reading.pressure, { onReadingChanged(reading.copy(pressure = it)) }, stringResource(R.string.pressure_kpa), Modifier.weight(1f), KeyboardType.Decimal)
        NeuralInput(reading.finalDialReading, { onReadingChanged(reading.copy(finalDialReading = it)) }, stringResource(R.string.final_dial_reading_mm), Modifier.weight(1f), KeyboardType.Decimal)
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
