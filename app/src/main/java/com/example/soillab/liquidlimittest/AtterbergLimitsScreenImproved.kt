package com.example.soillab.liquidlimittest

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtterbergLimitsScreenImproved(
    viewModel: AtterbergCoreViewModel = hiltViewModel(),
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

    var isExporting by remember { mutableStateOf(false) }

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
        AIBotWrapper(
            showButton = uiState.calculationResult != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.calculationResult?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.AtterbergLimits(
                            liquidLimit = res.liquidLimit,
                            plasticLimit = res.plasticLimit,
                            plasticityIndex = res.plasticityIndex,
                            classification = res.advancedAnalysis?.mainClassification ?: "N/A"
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
                                    Text(stringResource(R.string.atterberg_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.ATTERBERG_LIMITS_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_header_desc))
                                }
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        isExporting = true
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                isExporting = false
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(intent, context.getString(R.string.open_report_title)))
                                            },
                                            onError = { isExporting = false }
                                        )
                                    }
                                }, enabled = !isExporting && uiState.calculationResult != null) {
                                    if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    else Icon(Icons.Default.PictureAsPdf, null)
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
                        0 -> AtterbergInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> AtterbergDataTab(uiState, viewModel)
                        2 -> AtterbergResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun AtterbergInfoTab(state: AtterbergUiState, onLinkBorehole: () -> Unit, viewModel: AtterbergCoreViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Standard Identity Header
        Card(
            onClick = onLinkBorehole,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Icon(
                    imageVector = if (state.boreholeId.isNullOrEmpty()) Icons.Default.Link else Icons.Default.LinkOff,
                    contentDescription = "Toggle Link",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        SectionCard(title = stringResource(R.string.sample_description), icon = Icons.Outlined.Description) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(
                    value = state.testInfo.sampleNo,
                    onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleNo = it)) },
                    label = stringResource(R.string.sample_no)
                )
                NeuralInput(
                    value = state.testInfo.sampleDescription,
                    onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleDescription = it)) },
                    label = stringResource(R.string.sample_description)
                )
            }
        }
    }
}

@Composable
fun AtterbergDataTab(state: AtterbergUiState, viewModel: AtterbergCoreViewModel) {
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
                        Text(stringResource(R.string.example_data_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.example_data_desc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    IconButton(
                        onClick = { viewModel.loadExampleData() },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Bolt, stringResource(R.string.randomize_btn), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            LiquidLimitInputPanel(
                sampleInput = state.llSampleInput,
                samples = state.llSamples,
                onBlowsChange = viewModel::onLLBlowsChange,
                onWeightChange = viewModel::onLLSampleInputWeightChange,
                onAddSample = viewModel::addLLSample,
                onRemoveSample = viewModel::removeLLSample
            )
        }

        item {
            PlasticLimitInputPanel(
                sampleInput = state.plSampleInput,
                samples = state.plSamples,
                onWeightChange = viewModel::onPLSampleInputWeightChange,
                onAddSample = viewModel::addPLSample,
                onRemoveSample = viewModel::removePLSample
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp)) // Extra padding for the bottom of the list
        }
    }
}

@Composable
fun AtterbergResultsTab(state: AtterbergUiState) {
    if (state.calculationResult == null) {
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
            AtterbergResultDashboard(state.calculationResult!!)
        }
    }
}

@Composable
fun LiquidLimitInputPanel(
    sampleInput: LiquidLimitSample,
    samples: List<LiquidLimitSample>,
    onBlowsChange: (String) -> Unit,
    onWeightChange: (String, String) -> Unit,
    onAddSample: () -> Unit,
    onRemoveSample: (LiquidLimitSample) -> Unit
) {
    SectionCard(title = stringResource(R.string.liquid_limit_input), icon = Icons.Outlined.WaterDrop) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = sampleInput.blows,
                    onValueChange = onBlowsChange,
                    label = stringResource(R.string.blows),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Number
                )
                NeuralInput(
                    value = sampleInput.containerId,
                    onValueChange = { onWeightChange("container", it) },
                    label = stringResource(R.string.can_no_label),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = sampleInput.massContainer,
                    onValueChange = { onWeightChange("tare", it) },
                    label = stringResource(R.string.tare_label),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = sampleInput.massWetSoil,
                    onValueChange = { onWeightChange("wet", it) },
                    label = stringResource(R.string.wet_label),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = sampleInput.massDrySoil,
                    onValueChange = { onWeightChange("dry", it) },
                    label = stringResource(R.string.dry_label),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
            Button(
                onClick = onAddSample,
                modifier = Modifier.fillMaxWidth(),
                enabled = sampleInput.blows.isNotBlank() && (sampleInput.massDrySoil.isNotBlank() || sampleInput.waterContent.isNotBlank())
            ) {
                Icon(Icons.Default.Add, null)
                Text(stringResource(R.string.add_ll_sample))
            }

            samples.forEach { sample ->
                key(sample.id) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("N = ${sample.blows} | w = ${sample.waterContent}%", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemoveSample(sample) }) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlasticLimitInputPanel(
    sampleInput: PlasticLimitSample,
    samples: List<PlasticLimitSample>,
    onWeightChange: (String, String) -> Unit,
    onAddSample: () -> Unit,
    onRemoveSample: (PlasticLimitSample) -> Unit
) {
    SectionCard(title = stringResource(R.string.plastic_limit_input), icon = Icons.Outlined.Gesture) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = sampleInput.containerId, onValueChange = { onWeightChange("container", it) }, label = stringResource(R.string.can_no_label), modifier = Modifier.weight(1f))
                NeuralInput(value = sampleInput.massContainer, onValueChange = { onWeightChange("tare", it) }, label = stringResource(R.string.tare_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = sampleInput.massWetSoil, onValueChange = { onWeightChange("wet", it) }, label = stringResource(R.string.wet_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = sampleInput.massDrySoil, onValueChange = { onWeightChange("dry", it) }, label = stringResource(R.string.dry_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            Button(
                onClick = onAddSample,
                modifier = Modifier.fillMaxWidth(),
                enabled = (sampleInput.massDrySoil.isNotBlank() || sampleInput.waterContent.isNotBlank())
            ) {
                Icon(Icons.Default.Add, null)
                Text(stringResource(R.string.add_pl_sample))
            }
            samples.forEach { sample ->
                key(sample.id) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("w = ${sample.waterContent}%", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { onRemoveSample(sample) }) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AtterbergResultDashboard(result: AtterbergResult) {
    var graphTabIndex by remember { mutableIntStateOf(0) }
    
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric(stringResource(R.string.ll_title), "${result.liquidLimit}%")
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric(stringResource(R.string.pl_title), "${result.plasticLimit}%")
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric(stringResource(R.string.pi_title), "${result.plasticityIndex}%")
            }
        }

        SectionCard(title = stringResource(R.string.graphical_analysis), icon = Icons.Outlined.ShowChart) {
            Column {
                TabRow(selectedTabIndex = graphTabIndex, containerColor = Color.Transparent) {
                    Tab(selected = graphTabIndex == 0, onClick = { graphTabIndex = 0 }, text = { Text(stringResource(R.string.flow_curve_tab)) })
                    Tab(selected = graphTabIndex == 1, onClick = { graphTabIndex = 1 }, text = { Text(stringResource(R.string.plasticity_chart_tab)) })
                }
                Spacer(Modifier.height(16.dp))
                when (graphTabIndex) {
                    0 -> UnifiedFlowCurve(result.points, result.bestFitLine)
                    1 -> UnifiedPlasticityChart(result.liquidLimit, result.plasticityIndex)
                }
            }
        }
        
        SectionCard(title = stringResource(R.string.soil_classification), icon = Icons.Outlined.FactCheck) {
            Text(result.advancedAnalysis?.mainClassification ?: stringResource(R.string.classification_pending), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(result.calculationMethod, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun UnifiedFlowCurve(points: List<AtterbergDataPoint>, bestFitLine: List<AtterbergDataPoint>) {
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    // Map x to log10(blows) for semi-log plot
    val entries by remember(points) {
        derivedStateOf {
            points.map { Entry(log10(it.blows.toDouble()).toFloat(), it.waterContent) }.sortedBy { it.x }
        }
    }

    val bestFitEntries by remember(bestFitLine) {
        derivedStateOf {
            bestFitLine.map { Entry(log10(it.blows.toDouble()).toFloat(), it.waterContent) }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxWidth().height(280.dp),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                setBackgroundColor(Color.Transparent.toArgb())
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = onSurface
                    // ASTM D4318 usually between 10 and 100
                    axisMinimum = log10(10f)
                    axisMaximum = log10(100f)
                    setLabelCount(5, true)
                    valueFormatter = object : ValueFormatter() {
                        override fun getFormattedValue(value: Float): String {
                            val originalValue = 10.0.pow(value.toDouble()).roundToInt()
                            return originalValue.toString()
                        }
                    }
                }
                axisLeft.textColor = onSurface
                axisRight.isEnabled = false
                legend.textColor = onSurface
            }
        },
        update = { chart ->
            val dataSet = LineDataSet(entries, "Points").apply {
                color = primaryColor
                setCircleColor(primaryColor)
                circleRadius = 5f
                setDrawValues(false)
                lineWidth = 0f
            }
            val dataSets = mutableListOf<ILineDataSet>(dataSet)

            if (bestFitEntries.isNotEmpty()) {
                dataSets.add(LineDataSet(bestFitEntries, chart.context.getString(R.string.flow_curve_label)).apply {
                    color = primaryColor
                    lineWidth = 2.5f
                    setDrawCircles(false)
                    enableDashedLine(12f, 8f, 0f)
                })
            }
            
            chart.xAxis.removeAllLimitLines()
            // LL is at 25 blows
            val x25 = log10(25f)
            chart.xAxis.addLimitLine(LimitLine(x25, chart.context.getString(R.string.ll_title)).apply { 
                lineColor = primaryColor
                lineWidth = 1f
                enableDashedLine(10f, 10f, 0f) 
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            })

            chart.data = LineData(dataSets)
            chart.invalidate()
        }
    )
}

@Composable
fun UnifiedPlasticityChart(ll: Float?, pi: Float?) {
    val onSurface = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primary = MaterialTheme.colorScheme.primary.toArgb()
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f).toArgb()

    AndroidView(
        modifier = Modifier.fillMaxWidth().height(320.dp),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                legend.isEnabled = true
                legend.textColor = onSurface
                setBackgroundColor(Color.Transparent.toArgb())
                
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    axisMinimum = 0f
                    axisMaximum = 100f
                    textColor = onSurface
                    setGridColor(gridColor)
                    setLabelCount(11, true)
                }
                axisLeft.apply {
                    axisMinimum = 0f
                    axisMaximum = 60f
                    textColor = onSurface
                    setGridColor(gridColor)
                    setLabelCount(7, true)
                }
                axisRight.isEnabled = false
            }
        },
        update = { chart ->
            val dataSets = mutableListOf<ILineDataSet>()

            // 1. A-Line: PI = 0.73 * (LL - 20)
            val aLine = (20..100).map { Entry(it.toFloat(), (0.73f * (it - 20)).coerceAtLeast(0f)) }
            dataSets.add(LineDataSet(aLine, "A-Line").apply {
                color = Color.Black.toArgb()
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
            })

            // 2. U-Line: PI = 0.9 * (LL - 8) -> Upper bound of real soils
            val uLine = (8..100).map { Entry(it.toFloat(), (0.9f * (it - 8)).coerceAtLeast(0f)) }
            dataSets.add(LineDataSet(uLine, "U-Line").apply {
                color = Color.Gray.toArgb()
                lineWidth = 1f
                enableDashedLine(10f, 10f, 0f)
                setDrawCircles(false)
                setDrawValues(false)
            })

            // 3. LL = 50 Line (CH/CL Boundary)
            val verticalLine = listOf(Entry(50f, 0f), Entry(50f, 60f))
            dataSets.add(LineDataSet(verticalLine, "LL=50").apply {
                color = Color.LightGray.toArgb()
                lineWidth = 1f
                setDrawCircles(false)
                setDrawValues(false)
            })

            // 4. User Soil Point
            if (ll != null && pi != null) {
                val userPoint = listOf(Entry(ll, pi))
                dataSets.add(LineDataSet(userPoint, "Your Sample").apply {
                    color = primary
                    setCircleColor(primary)
                    circleRadius = 8f
                    setDrawCircles(true)
                    setDrawValues(true)
                    valueTextColor = primary
                    valueTextSize = 10f
                    valueFormatter = object : ValueFormatter() {
                        override fun getPointLabel(entry: Entry?): String = 
                            "(${entry?.x?.toInt()}, ${entry?.y?.toInt()})"
                    }
                })
            }

            chart.data = LineData(dataSets)
            chart.invalidate()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtterbergDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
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
