package com.example.soillab.liquidlimittest

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
// ❌ (حذف) تم حذف استيراد KeyboardOptions
// import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.* // Import all filled icons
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.key
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.*
// 🟢 (إضافة) استيراد المكونات الجديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.data.displayString
import com.github.mikephil.charting.charts.LineChart
// ... (imports) ...
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class) // 🟢 (إضافة) للسماح بـ ModalBottomSheet
@Composable
fun AtterbergLimitsScreenImproved(
    viewModel: AtterbergCoreViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,
    // ❌ (حذف) boreholeId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)


    // 🟢 (إضافة) حالة لعرض نافذة اختيار الجسّة
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Removed LaunchedEffect for viewModel.onRequestBoreholeLink

    // 🟢 (إضافة) عرض النافذة المنبثقة عند الحاجة
    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole -> // 🟢 (تعديل) استقبال الكائن
                viewModel.onBoreholeSelected(borehole) // 🟢 إرسال الكائن للـ ViewModel
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole -> // 🟢 (تعديل) استقبال الكائن
                viewModel.onBoreholeSelected(borehole) // 🟢 إرسال الكائن للـ ViewModel
                showBoreholeSelector = false
            }
        )
    }

    // Load report when reportIdToLoad changes (passed from navigation)
    LaunchedEffect(reportIdToLoad) {
        // ❌ (حذف) لم نعد بحاجة لتمرير boreholeId
        viewModel.loadReportForEditing(reportIdToLoad)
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
                    title = { Text(stringResource(R.string.atterberg_title), fontWeight = FontWeight.Bold) }, // Corrected string resource
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header)) // Corrected icon
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
                        // Add export button later if needed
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
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) { // Corrected icon
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                                onAction = { showBoreholeSelector = true }, // Direct control
                                actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                            )
                        }
                    }
                }
                item {
                    LiquidLimitInput(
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

    DataPanel(title = stringResource(R.string.liquid_limit_input)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // 🟢 (تصحيح) استبدال OutlinedTextField بـ NeuralInput
            NeuralInput(
                value = sampleInput.blows,
                onValueChange = onBlowsChange,
                label = stringResource(R.string.blows),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
            Row(modifier = Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
                // 🟢 (تصحيح) استبدال OutlinedTextField بـ NeuralInput
                NeuralInput(
                    value = sampleInput.waterContent,
                    onValueChange = onWaterContentChange,
                    label = stringResource(R.string.water_content_percent),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                IconButton(onClick = { showMoistureCalculator = true }, modifier = Modifier.padding(top = 0.dp)) {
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

    DataPanel(title = stringResource(R.string.plastic_limit_input)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // 🟢 (تصحيح) استبدال OutlinedTextField بـ NeuralInput
            NeuralInput(
                value = sampleInput.waterContent,
                onValueChange = onWaterContentChange,
                label = stringResource(R.string.water_content_percent),
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Decimal
            )
            IconButton(onClick = { showMoistureCalculator = true }, modifier = Modifier.padding(top = 0.dp)) {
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
fun ResultDashboard(result: CalculationResult) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.flow_curve_analysis),
        stringResource(R.string.plasticity_chart_analysis)
    )

    Column {
        DataPanel(title = stringResource(R.string.analysis_results)) {
            ResultDisplay(stringResource(R.string.liquid_limit), result.liquidLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            ResultDisplay(stringResource(R.string.plastic_limit), result.plasticLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            ResultDisplay(stringResource(R.string.plasticity_index), result.plasticityIndex?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", isPrimary = true)
            ResultDisplay(stringResource(R.string.soil_classification), result.soilClassification, isPrimary = true)
            Divider(modifier = Modifier.padding(vertical = 8.dp))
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
                // 🟢 (تصحيح) تمرير List<DataPoint>
                0 -> FlowCurveChart(points = result.points, bestFitLine = result.bestFitLine)
                1 -> PlasticityChart(result.liquidLimit, result.plasticityIndex)
            }
        }

        result.advancedAnalysis?.let {
            Spacer(modifier = Modifier.height(16.dp))
            AdvancedInsightsPanel(it)
        }
    }
}

@Composable
fun AdvancedInsightsPanel(analysis: AdvancedClassificationResult) {
    DataPanel(title = stringResource(R.string.advanced_geo_insights)) {
        // --- قسم تحليل السلوك ---
        Text(
            text = stringResource(R.string.behavior_analysis),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.swell_potential_label) + ": ", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(analysis.behaviorAnalysis.swellPotential.displayString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.compressibility_label) + ": ", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(analysis.behaviorAnalysis.compressibility.displayString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Divider(Modifier.padding(vertical = 12.dp))

        // --- قسم التوصيات ---
        Text(
            text = stringResource(R.string.recommendations),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        analysis.constructionRecommendations.forEachIndexed { index, recommendation ->
            key(recommendation.categoryResId, recommendation.recommendationResId, index) {
                InsightCard(
                    icon = Icons.Default.Checklist,
                    title = stringResource(recommendation.categoryResId),
                    content = stringResource(recommendation.recommendationResId)
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
// 🟢 (تصحيح) تغيير نوع bestFitLine هنا ليتوافق مع البيانات
fun FlowCurveChart(points: List<DataPoint>, bestFitLine: List<DataPoint>) {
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
                            return "%.0f".format(value) // عرض أرقام صحيحة للضربات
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
            // البيانات تُرسم بقيم X خطية (10, 20, 30...)
            val entries = points.map { Entry(it.blows, it.waterContent) }.sortedBy { it.x }
            val pointDataSet = LineDataSet(entries, "Data Points").apply {
                color = primaryColorArgb
                setCircleColor(primaryColorArgb)
                circleRadius = 4f
                setDrawValues(false)
                lineWidth = 0f // إظهار النقاط فقط
            }

            val dataSets = mutableListOf<ILineDataSet>(pointDataSet)

            if (bestFitLine.isNotEmpty()) {
                // 🟢 (تصحيح) تحويل DataPoint إلى Entry هنا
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
                lineColor = onSurfaceVariantArgb
                lineWidth = 1.5f
                enableDashedLine(10f, 10f, 0f)
                textColor = onSurfaceVariantArgb
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            }
            chart.xAxis.removeAllLimitLines()
            chart.xAxis.addLimitLine(llLine)

            chart.data = LineData(dataSets)
            chart.invalidate() // تحديث الرسم البياني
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

                xAxis.apply {   // Liquid Limit Axis
                    textColor = onSurfaceVariantArgb
                    position = XAxis.XAxisPosition.BOTTOM
                    axisMinimum = 0f
                    axisMaximum = 100f // Typical range for LL
                    addLimitLine(LimitLine(50f, "LL=50").apply {
                        lineColor = onSurfaceVariant.copy(alpha = 0.5f).toArgb()
                        lineWidth = 1f
                        enableDashedLine(10f, 5f, 0f)
                        labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                        textColor = onSurfaceVariantArgb
                    })
                }

                axisLeft.apply {   // Plasticity Index Axis
                    textColor = onSurfaceVariantArgb
                    axisMinimum = 0f
                    axisMaximum = 60f // Typical range for PI
                }

                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariantArgb
            }
        },
        update = { chart ->
            // --- A-Line Calculation ---
            val aLineEntries = (20..100).map {
                val ll_val = it.toFloat()
                val pi_val = 0.73f * (ll_val - 20)
                Entry(ll_val, pi_val.coerceAtLeast(0f))
            }
            val aLineDataSet = LineDataSet(aLineEntries, "A-Line").apply {
                color = onSurfaceVariantArgb
                lineWidth = 2f
                setDrawCircles(false)
                setDrawValues(false)
            }

            // --- U-Line Calculation (Optional Upper Bound) ---
            val uLineEntries = (8..100).map {
                val ll_val = it.toFloat()
                val pi_val = 0.9f * (ll_val - 8)
                Entry(ll_val, pi_val.coerceAtLeast(0f))
            }
            val uLineDataSet = LineDataSet(uLineEntries, "U-Line").apply {
                color = onSurfaceVariant.copy(alpha = 0.5f).toArgb()
                lineWidth = 1f
                enableDashedLine(10f, 5f, 0f)
                setDrawCircles(false)
                setDrawValues(false)
            }

            val dataSets = mutableListOf<ILineDataSet>(aLineDataSet, uLineDataSet)

            // --- Plot the Soil Sample Point ---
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
                    lineWidth = 0f // Hide the line, show only point
                }
                dataSets.add(pointDataSet)
            }

            chart.data = LineData(dataSets)
            chart.invalidate() // Refresh chart
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}