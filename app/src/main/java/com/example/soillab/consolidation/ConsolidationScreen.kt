package com.example.soillab.consolidation

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.core.net.toUri
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidationScreen(
    viewModel: ConsolidationViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val report = uiState.report
    val test = report.test

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collectLatest { msgId ->
            snackbarHostState.showSnackbar(context.getString(msgId))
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConsolidationDrawerContent(
                testInfo = test.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.consolidation_test), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("ASTM D2435", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1pTnEIa0S0hiRoQTvjWcZ-JJHkGUi3hFJ?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, url.toUri()) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("ASTM D2435 Specification") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { context.startActivity(intent) }) {
                                Icon(Icons.AutoMirrored.Filled.LibraryBooks, "Open Specification")
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Outlined.EditNote, "Edit Header") }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Filled.Save, "Save") }
                        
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
                                        try {
                                            context.startActivity(Intent.createChooser(pdfIntent, "Open Report"))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "No PDF viewer found", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { msg ->
                                        isExporting = false
                                        Toast.makeText(context, "Export failed: $msg", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = report.result != null && !isExporting) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, "Export PDF")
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
                        val boreholeNo = test.testInfo.boreholeNo
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (test.boreholeId.isNotEmpty()) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    ConsolidationInputCard(
                        test = test,
                        onDataChange = viewModel::onDataChange
                    )
                }
                item {
                    ConsolidationReadingsCard(
                        readings = report.readings,
                        onReadingChanged = { index, pressure, dial -> viewModel.updateReading(index, pressure, dial) },
                        onRemoveReading = { index -> viewModel.removeReading(index) }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculate() },
                        onLoadExample = { viewModel.loadExampleData() },
                        computeEnabled = !uiState.isLoading && report.readings.isNotEmpty()
                    )
                }

                item {
                    AnimatedVisibility(visible = report.result != null) {
                        report.result?.let { ConsolidationResultCard(result = it) }
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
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
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}


@Composable
fun ConsolidationInputCard(
    test: ConsolidationTest,
    onDataChange: (String, String, String, String, String) -> Unit
) {
    SectionCard(title = stringResource(R.string.sample_parameters), icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = test.data.sampleDiameter,
                    onValueChange = { onDataChange(test.data.sampleHeight, it, test.data.specificGravity, test.data.initialMoisture, test.data.finalMoisture) },
                    label = stringResource(R.string.mr_sample_diameter),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = test.data.sampleHeight,
                    onValueChange = { onDataChange(it, test.data.sampleDiameter, test.data.specificGravity, test.data.initialMoisture, test.data.finalMoisture) },
                    label = stringResource(R.string.mr_sample_height),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = test.data.specificGravity,
                    onValueChange = { onDataChange(test.data.sampleHeight, test.data.sampleDiameter, it, test.data.initialMoisture, test.data.finalMoisture) },
                    label = stringResource(R.string.specific_gravity_gs),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = test.data.initialMoisture,
                    onValueChange = { onDataChange(test.data.sampleHeight, test.data.sampleDiameter, test.data.specificGravity, it, test.data.finalMoisture) },
                    label = stringResource(R.string.initial_moisture_percent),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
            NeuralInput(
                value = test.data.finalMoisture,
                onValueChange = { onDataChange(test.data.sampleHeight, test.data.sampleDiameter, test.data.specificGravity, test.data.initialMoisture, it) },
                label = stringResource(R.string.final_moisture_percent),
                keyboardType = KeyboardType.Decimal
            )
        }
    }
}

@Composable
fun ConsolidationReadingsCard(
    readings: List<ConsolidationReadingEntity>,
    onReadingChanged: (Int, String, String) -> Unit,
    onRemoveReading: (Int) -> Unit
) {
    SectionCard(title = stringResource(R.string.consolidation_readings), icon = Icons.AutoMirrored.Outlined.ListAlt) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            readings.forEachIndexed { index, reading ->
                ConsolidationReadingInputRow(
                    reading = reading,
                    onReadingChanged = { p, d -> onReadingChanged(index, p, d) },
                    onRemoveReading = { onRemoveReading(index) },
                    canRemove = readings.size > 1
                )
                if (index < readings.size - 1) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
fun ConsolidationReadingInputRow(
    reading: ConsolidationReadingEntity,
    onReadingChanged: (String, String) -> Unit,
    onRemoveReading: () -> Unit,
    canRemove: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        NeuralInput(reading.pressure, { onReadingChanged(it, reading.finalDialReading) }, stringResource(R.string.pressure_kpa), Modifier.weight(1f), KeyboardType.Decimal)
        NeuralInput(reading.finalDialReading, { onReadingChanged(reading.pressure, it) }, stringResource(R.string.final_dial_reading_mm), Modifier.weight(1f), KeyboardType.Decimal)
        if (canRemove) {
            IconButton(onClick = onRemoveReading) {
                Icon(Icons.Default.Delete, "Remove Reading", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}


@Composable
fun ConsolidationResultCard(result: ConsolidationResult) {
    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Main parameters row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultMetricCard(
                    label = stringResource(R.string.compression_index_cc),
                    value = String.format(Locale.US, "%.3f", result.compressionIndex),
                    modifier = Modifier.weight(1f)
                )
                ResultMetricCard(
                    label = stringResource(R.string.recompression_index_cr),
                    value = String.format(Locale.US, "%.3f", result.recompressionIndex),
                    modifier = Modifier.weight(1f)
                )
                ResultMetricCard(
                    label = stringResource(R.string.initial_void_ratio_e0),
                    value = String.format(Locale.US, "%.3f", result.initialVoidRatio),
                    modifier = Modifier.weight(1f),
                    highlight = false // Optional style differentiation
                )
            }
            
            HorizontalDivider()
            
            // Secondary parameters
            ResultParamInfo(
                label = stringResource(R.string.preconsolidation_pressure_pc_kpa),
                value = String.format(Locale.US, "%.1f kPa", result.preconsolidationPressure),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ResultMetricCard(
    label: String, 
    value: String, 
    modifier: Modifier = Modifier,
    highlight: Boolean = true
) {
    val containerColor = if (highlight) 
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) 
    else 
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
        
    val borderColor = if (highlight) 
        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    else 
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label, 
                style = MaterialTheme.typography.labelSmall, 
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value, 
                style = MaterialTheme.typography.titleMedium, 
                fontWeight = FontWeight.Bold, 
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun ResultParamInfo(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
