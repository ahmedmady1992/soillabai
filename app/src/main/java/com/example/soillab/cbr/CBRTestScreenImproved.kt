package com.example.soillab.cbr

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                viewModel.onBoreholeCreated(borehole)
                showBoreholeSelector = false
            }
        )
    }

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let {
                Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            CBRDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.cbr_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1_XppFIOG1X7fGOC0l4sSG-wzaLz7RKYg?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D1883")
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

                        IconButton(
                            onClick = {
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
                                            context.startActivity(pdfIntent)
                                        },
                                        onError = { msg ->
                                            isExporting = false
                                            Toast.makeText(context, "Error: $msg", Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            },
                            enabled = !isExporting && uiState.result != null
                        ) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                        }

                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveTest() }) { Icon(Icons.Default.Save, contentDescription = "Save") }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = if (uiState.testInfo.boreholeNo.isNotEmpty()) uiState.testInfo.boreholeNo else stringResource(R.string.not_linked),
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    CBRInputParametersPanel(
                        uiState = uiState,
                        onMoistureContentChange = viewModel::onMoistureContentChange,
                        onDryDensityChange = viewModel::onDryDensityChange,
                        onSurchargeWeightChange = viewModel::onSurchargeWeightChange,
                        onSoakingTimeChange = viewModel::onSoakingTimeChange,
                        onRefLoad25Change = viewModel::onRefLoad25Change,
                        onRefLoad50Change = viewModel::onRefLoad50Change,
                        onProvingRingFactorChange = viewModel::onProvingRingFactorChange,
                        onTestPurposeChange = viewModel::onTestPurposeChange
                    )
                }
                item {
                    CBRDataEntryPanel(
                        uiState = uiState,
                        onPenChange = viewModel::onPenetrationChange,
                        onDialChange = viewModel::onDialReadingChange,
                        onAddPoint = viewModel::addPoint,
                        onRemovePoint = viewModel::removePoint
                    )
                }
                item {
                    ActionButtons(
                        onCompute = viewModel::computeCBR,
                        onLoadExample = viewModel::loadExampleData
                    )
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { result ->
                            CBRResultsSection(
                                result = result,
                                points = uiState.points,
                                correctedPoints = uiState.correctedPoints,
                                onValueSelected = viewModel::onChartValueSelected,
                                highlightedText = uiState.highlightedValue
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRDrawerContent(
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
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRInputParametersPanel(
    uiState: CbrUiState,
    onMoistureContentChange: (String) -> Unit,
    onDryDensityChange: (String) -> Unit,
    onSurchargeWeightChange: (String) -> Unit,
    onSoakingTimeChange: (String) -> Unit,
    onRefLoad25Change: (String) -> Unit,
    onRefLoad50Change: (String) -> Unit,
    onProvingRingFactorChange: (String) -> Unit,
    onTestPurposeChange: (TestPurpose) -> Unit
) {
    DataPanel(title = stringResource(R.string.cbr_input_parameters)) {
        var purposeExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = purposeExpanded, onExpandedChange = { purposeExpanded = !purposeExpanded }) {
            OutlinedTextField(
                value = stringResource(uiState.testPurpose.displayNameResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.test_purpose_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purposeExpanded) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = purposeExpanded, onDismissRequest = { purposeExpanded = false }) {
                TestPurpose.entries.forEach { purpose ->
                    DropdownMenuItem(
                        text = { Text(stringResource(purpose.displayNameResId)) },
                        onClick = { 
                            onTestPurposeChange(purpose)
                            purposeExpanded = false 
                        }
                    )
                }
            }
        }
        NeuralInput(value = uiState.provingRingFactor, onValueChange = onProvingRingFactorChange, label = stringResource(R.string.proving_ring_factor), keyboardType = KeyboardType.Decimal)
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
             NeuralInput(value = uiState.refLoad25, onValueChange = onRefLoad25Change, label = "Ref Load 2.5mm (kN)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
             NeuralInput(value = uiState.refLoad50, onValueChange = onRefLoad50Change, label = "Ref Load 5.0mm (kN)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = uiState.moistureContent, onValueChange = onMoistureContentChange, label = stringResource(R.string.moisture_percent), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.dryDensity, onValueChange = onDryDensityChange, label = stringResource(R.string.dry_density), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = uiState.surchargeWeight, onValueChange = onSurchargeWeightChange, label = stringResource(R.string.surcharge_kg), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.soakingTime, onValueChange = onSoakingTimeChange, label = stringResource(R.string.soaking_days), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun CBRDataEntryPanel(
    uiState: CbrUiState,
    onPenChange: (String) -> Unit,
    onDialChange: (String) -> Unit,
    onAddPoint: () -> Unit,
    onRemovePoint: (CbrUiDataPoint) -> Unit
) {
    DataPanel(title = stringResource(R.string.data_points)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = uiState.penetrationInput, onValueChange = onPenChange, label = stringResource(R.string.penetration_mm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.dialReadingInput, onValueChange = onDialChange, label = stringResource(R.string.dial_reading), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
        Button(onClick = onAddPoint, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), enabled = uiState.penetrationInput.isNotBlank() && uiState.dialReadingInput.isNotBlank()) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_point))
        }
        if (uiState.points.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Column(modifier = Modifier.heightIn(max = 200.dp)) {
                uiState.points.forEach { point ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                         // Note: In UI, 'load' here is still dial reading until saved/computed
                        Text(text = "Pen: ${point.penetration} mm, Dial: ${point.load}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemovePoint(point) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CBRResultsSection(
    result: CbrResult,
    points: List<CbrUiDataPoint>,
    correctedPoints: List<CBRDataPoint>?,
    onValueSelected: (Entry?) -> Unit,
    highlightedText: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DataPanel(title = stringResource(R.string.cbr_analysis_results)) {
            ResultDisplay(title = stringResource(R.string.final_cbr_value), value = "${String.format(Locale.US, "%.1f", result.finalCbrValue)}%", isPrimary = true)
            Row {
                ResultDisplay(title = stringResource(R.string.cbr_at_2_5), value = "${String.format(Locale.US, "%.1f", result.cbrAt2_5)}%", modifier = Modifier.weight(1f))
                ResultDisplay(title = stringResource(R.string.cbr_at_5_0), value = "${String.format(Locale.US, "%.1f", result.cbrAt5_0)}%", modifier = Modifier.weight(1f))
            }
            if (result.isCorrectionApplied) {
                Text(stringResource(R.string.curve_corrected), color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
            }
        }
        
        Card(modifier = Modifier.fillMaxWidth().height(300.dp)) {
            Box(Modifier.fillMaxSize().padding(8.dp)) {
                CBRChart(points, correctedPoints, onValueSelected)
                highlightedText?.let {
                    Surface(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f), shape = RoundedCornerShape(4.dp)) {
                        Text(it, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CBRChart(points: List<CbrUiDataPoint>, corrected: List<CBRDataPoint>?, onValueSelected: (Entry?) -> Unit) {
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val secondaryColor = MaterialTheme.colorScheme.secondary.toArgb()
    
    AndroidView(
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                axisRight.isEnabled = false
                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) { onValueSelected(e) }
                    override fun onNothingSelected() { onValueSelected(null) }
                })
            }
        },
        update = { chart ->
            val dataSets = mutableListOf<ILineDataSet>()
            // Map UI points to Chart Entries. Note: UI load is dial reading, might need conversion for meaningful chart if not computed
            val originalEntries = points.mapNotNull { p -> 
                val x = p.penetration.toFloatOrNull()
                val y = p.load.toFloatOrNull()
                if(x != null && y != null) Entry(x, y) else null
            }
            if(originalEntries.isNotEmpty()){
                dataSets.add(LineDataSet(originalEntries, "Original").apply { color = primaryColor; setCircleColor(primaryColor); lineWidth = 2f })
            }
            
            corrected?.let {
                val correctedEntries = it.map { p -> Entry(p.penetration.toFloat(), p.load.toFloat()) }
                dataSets.add(LineDataSet(correctedEntries, "Corrected").apply { color = secondaryColor; setCircleColor(secondaryColor); lineWidth = 2f; enableDashedLine(10f, 5f, 0f) })
            }
            
            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = Modifier.fillMaxSize()
    )
}
