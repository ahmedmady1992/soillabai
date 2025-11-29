package com.example.soillab.liquidlimittest

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.key
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.* // Ensure all custom components are imported
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtterbergLimitsScreenImproved(
    viewModel: AtterbergCoreViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let {
                Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val openReportString = stringResource(R.string.open_report)
    val noPdfViewerFoundString = stringResource(R.string.no_pdf_viewer_found)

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AtterbergDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.atterberg_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(AppScreen.ATTERBERG_LIMITS_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1EclCXI8r4oB3yHk-oAuhLV630bLHzsO_?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, url.toUri()) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D4318")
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
                                    if (!isExporting) {
                                        isExporting = true
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                isExporting = false
                                                val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                try {
                                                    context.startActivity(Intent.createChooser(pdfIntent, openReportString))
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, noPdfViewerFoundString, Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onError = { error ->
                                                isExporting = false
                                                Toast.makeText(context, "Export Failed: $error", Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = uiState.calculationResult != null && uiState.boreholeId != null
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                            }
                        }

                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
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
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                onAction = { showBoreholeSelector = true },
                                actionIcon = if (uiState.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                            )
                            NeuralInput(
                                value = uiState.testInfo.sampleNo,
                                onValueChange = { viewModel.onTestInfoChange(uiState.testInfo.copy(sampleNo = it)) },
                                label = stringResource(R.string.sample_no),
                                modifier = Modifier.fillMaxWidth()
                            )
                            NeuralInput(
                                value = uiState.testInfo.sampleDescription,
                                onValueChange = { viewModel.onTestInfoChange(uiState.testInfo.copy(sampleDescription = it)) },
                                label = stringResource(R.string.sample_description),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item {
                    LiquidLimitInput(
                        modifier = Modifier.fillMaxWidth(),
                        sampleInput = uiState.llSampleInput,
                        samples = uiState.llSamples,
                        onBlowsChange = viewModel::onLLBlowsChange,
                        onWaterContentChange = viewModel::onLLWaterContentChange,
                        onAddSample = viewModel::addLLSample,
                        onRemoveSample = viewModel::removeLLSample
                    )
                }
                item {
                    PlasticLimitInput(
                        modifier = Modifier.fillMaxWidth(),
                        sampleInput = uiState.plSampleInput,
                        samples = uiState.plSamples,
                        onWaterContentChange = viewModel::onPLWaterContentChange,
                        onAddSample = viewModel::addPLSample,
                        onRemoveSample = viewModel::removePLSample
                    )
                }
                item {
                    ActionButtons(
                        onCompute = viewModel::computeResults,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                item {
                    AnimatedContent(
                        targetState = uiState.calculationResult,
                        transitionSpec = { fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300)) },
                        label = "ResultPanelAnimation"
                    ) { result ->
                        if (result == null) {
                            if (!uiState.isLoading) {
                                InfoPanel(stringResource(R.string.info_awaiting_data_atterberg))
                            }
                        } else {
                            ResultDashboard(result)
                        }
                    }
                }

            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtterbergDrawerContent(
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
                Text(
                    stringResource(R.string.report_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()

            Spacer(modifier = Modifier.height(8.dp))

            Text("Project Identification", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(value = testInfo.projectName, onValueChange = { onTestInfoChange(testInfo.copy(projectName = it)) }, label = { Text("Project Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.clientName, onValueChange = { onTestInfoChange(testInfo.copy(clientName = it)) }, label = { Text("Client Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.location, onValueChange = { onTestInfoChange(testInfo.copy(location = it)) }, label = { Text("Location") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.boreholeNo, onValueChange = { onTestInfoChange(testInfo.copy(boreholeNo = it)) }, label = { Text("Borehole No") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Sample Info", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = testInfo.sampleNo,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) },
                label = { Text(stringResource(R.string.sample_no)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.depth,
                onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.sampleDescription,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) },
                label = { Text(stringResource(R.string.sample_description)) },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Stakeholders", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(value = testInfo.consultant, onValueChange = { onTestInfoChange(testInfo.copy(consultant = it)) }, label = { Text("Consultant") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.contractor, onValueChange = { onTestInfoChange(testInfo.copy(contractor = it)) }, label = { Text("Contractor") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Administrative", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = testInfo.testDate,
                onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) },
                label = { Text(stringResource(R.string.test_date)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) },
                label = { Text(stringResource(R.string.tested_by)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.checkedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) },
                label = { Text(stringResource(R.string.checked_by)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Composable
fun LiquidLimitInput(
    modifier: Modifier = Modifier,
    sampleInput: LiquidLimitSample,
    samples: List<LiquidLimitSample>,
    onBlowsChange: (String) -> Unit,
    onWaterContentChange: (String) -> Unit,
    onAddSample: () -> Unit,
    onRemoveSample: (LiquidLimitSample) -> Unit
) {
    var showMoistureCalculator by remember { mutableStateOf(false) }

    if (showMoistureCalculator) {
        MoistureContentCalculatorDialog(
            onDismiss = { showMoistureCalculator = false },
            onCalculate = { moisture ->
                onWaterContentChange(moisture)
                showMoistureCalculator = false
            }
        )
    }

    DataPanel(title = stringResource(R.string.liquid_limit_input), modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(
                value = sampleInput.blows,
                onValueChange = onBlowsChange,
                label = stringResource(R.string.blows),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
            Row(modifier = Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(
                    value = sampleInput.waterContent,
                    onValueChange = onWaterContentChange,
                    label = stringResource(R.string.water_content_percent),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                IconButton(onClick = { showMoistureCalculator = true }) {
                    Icon(Icons.Default.Calculate, contentDescription = "Calculate Moisture Content")
                }
            }
        }

        Button(
            onClick = onAddSample,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = sampleInput.blows.isNotBlank() && sampleInput.waterContent.isNotBlank()
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.add_ll_sample))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.add_ll_sample))
        }

        Spacer(Modifier.height(8.dp))

        Column(modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
            samples.forEach { sample ->
                key(sample.id) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("N=${sample.blows}, w=${sample.waterContent}%", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveSample(sample) }) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlasticLimitInput(
    modifier: Modifier = Modifier,
    sampleInput: PlasticLimitSample,
    samples: List<PlasticLimitSample>,
    onWaterContentChange: (String) -> Unit,
    onAddSample: () -> Unit,
    onRemoveSample: (PlasticLimitSample) -> Unit
) {
    var showMoistureCalculator by remember { mutableStateOf(false) }

    if (showMoistureCalculator) {
        MoistureContentCalculatorDialog(
            onDismiss = { showMoistureCalculator = false },
            onCalculate = { moisture ->
                onWaterContentChange(moisture)
                showMoistureCalculator = false
            }
        )
    }

    DataPanel(title = stringResource(R.string.plastic_limit_input), modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(
                value = sampleInput.waterContent,
                onValueChange = onWaterContentChange,
                label = stringResource(R.string.water_content_percent),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal
            )
            IconButton(onClick = { showMoistureCalculator = true }) {
                Icon(Icons.Default.Calculate, contentDescription = "Calculate Moisture Content")
            }
        }

        Button(
            onClick = onAddSample,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = sampleInput.waterContent.isNotBlank()
        ) {
            Icon(Icons.Default.Add, stringResource(R.string.add_pl_sample))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.add_pl_sample))
        }

        Spacer(Modifier.height(8.dp))

        Column(modifier = Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
            samples.forEach { sample ->
                key(sample.id) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("w=${sample.waterContent}%", color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveSample(sample) }) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultDashboard(result: AtterbergResult) { // Updated to use AtterbergResult Entity
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.flow_curve_analysis),
        stringResource(R.string.plasticity_chart_analysis)
    )

    Column {
        DataPanel(title = stringResource(R.string.analysis_results)) {
            ResultDisplay(stringResource(R.string.liquid_limit), result.liquidLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            ResultDisplay(stringResource(R.string.plastic_limit), result.plasticLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            ResultDisplay(stringResource(R.string.plasticity_index), result.plasticityIndex?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            ResultDisplay(stringResource(R.string.calculation_method), result.calculationMethod)
            result.correlationCoefficient?.let {
                ResultDisplay(stringResource(R.string.correlation_r2), String.format(Locale.US, "%.3f", it))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        DataPanel(title = stringResource(R.string.graphical_analysis)) {
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            when (selectedTabIndex) {
                0 -> FlowCurveChart(points = result.points, bestFitLine = result.bestFitLine)
                1 -> PlasticityChart(result.liquidLimit, result.plasticityIndex)
            }
        }
    }
}

@Composable
fun FlowCurveChart(points: List<AtterbergDataPoint>, bestFitLine: List<AtterbergDataPoint>) {
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantArgb = onSurfaceVariant.toArgb()
    val primaryColorArgb = primaryColor.toArgb()
    val context = LocalContext.current

    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = context.getString(R.string.flow_curve_analysis)
                description.textColor = onSurfaceVariantArgb
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for flow curve.")
                setNoDataTextColor(onSurfaceVariantArgb)

                xAxis.apply {
                    textColor = onSurfaceVariantArgb
                    position = XAxis.XAxisPosition.BOTTOM
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return "%.0f".format(value)
                        }
                    }
                    setLabelCount(4, true)
                    axisMinimum = 5f
                    axisMaximum = 45f
                }
                axisLeft.textColor = onSurfaceVariantArgb
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariantArgb
            }
        },
        update = { chart ->
            val entries = points.map { Entry(it.blows, it.waterContent) }.sortedBy { it.x }
            val pointDataSet = LineDataSet(entries, "Data Points").apply {
                color = primaryColorArgb
                setCircleColor(primaryColorArgb)
                circleRadius = 4f
                setDrawValues(false)
                lineWidth = 0f
            }

            val dataSets = mutableListOf<ILineDataSet>(pointDataSet)

            if (bestFitLine.isNotEmpty()) {
                val lineEntries = bestFitLine.map { Entry(it.blows, it.waterContent) }
                val lineDataSet = LineDataSet(lineEntries, "Flow Curve (Fit)").apply {
                    color = primaryColorArgb
                    lineWidth = 2f
                    setDrawCircles(false)
                    setDrawValues(false)
                    enableDashedLine(10f, 5f, 0f)
                }
                dataSets.add(lineDataSet)
            }

            val llLine = LimitLine(25f, "LL (25 blows)").apply {
                lineColor = onSurfaceVariant.copy(alpha = 0.5f).toArgb()
                lineWidth = 1.5f
                enableDashedLine(10f, 10f, 0f)
                textColor = onSurfaceVariantArgb
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            }
            chart.xAxis.removeAllLimitLines()
            chart.xAxis.addLimitLine(llLine)

            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}

@Composable
fun PlasticityChart(ll: Float?, pi: Float?) {
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurfaceVariantArgb = onSurfaceVariant.toArgb()
    val primaryColorArgb = primaryColor.toArgb()
    val context = LocalContext.current

    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = context.getString(R.string.plasticity_chart_analysis)
                description.textColor = onSurfaceVariantArgb
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for plasticity chart.")
                setNoDataTextColor(onSurfaceVariantArgb)

                xAxis.apply { 
                    textColor = onSurfaceVariantArgb
                    position = XAxis.XAxisPosition.BOTTOM
                    axisMinimum = 0f
                    axisMaximum = 100f 
                    addLimitLine(LimitLine(50f, "LL=50").apply {
                        lineColor = onSurfaceVariant.copy(alpha = 0.5f).toArgb()
                        lineWidth = 1f
                        enableDashedLine(10f, 5f, 0f)
                        labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                        textColor = onSurfaceVariantArgb
                    })
                }

                axisLeft.apply { 
                    textColor = onSurfaceVariantArgb
                    axisMinimum = 0f
                    axisMaximum = 60f 
                }

                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariantArgb
            }
        },
        update = { chart ->
            val aLineEntries = (20..100).map {
                val llVal = it.toFloat()
                val piVal = 0.73f * (llVal - 20)
                Entry(llVal, piVal.coerceAtLeast(0f))
            }
            val aLineDataSet = LineDataSet(aLineEntries, "A-Line").apply {
                color = onSurfaceVariantArgb
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
            }

            val uLineEntries = (8..100).map {
                val llVal = it.toFloat()
                val piVal = 0.9f * (llVal - 8)
                Entry(llVal, piVal.coerceAtLeast(0f))
            }
            val uLineDataSet = LineDataSet(uLineEntries, "U-Line").apply {
                color = onSurfaceVariant.copy(alpha = 0.5f).toArgb()
                lineWidth = 1f
                enableDashedLine(10f, 5f, 0f)
                setDrawCircles(false)
                setDrawValues(false)
            }

            val dataSets = mutableListOf<ILineDataSet>(aLineDataSet, uLineDataSet)

            if (ll != null && pi != null) {
                val pointEntry = listOf(Entry(ll, pi))
                val pointDataSet = LineDataSet(pointEntry, "Your Soil").apply {
                    color = primaryColorArgb
                    setCircleColor(primaryColorArgb)
                    circleRadius = 6f
                    circleHoleRadius = 3f
                    setDrawValues(true)
                    valueTextColor = primaryColorArgb
                    valueTextSize = 10f
                    lineWidth = 0f 
                }
                dataSets.add(pointDataSet)
            }

            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}
