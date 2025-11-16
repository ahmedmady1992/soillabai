package com.example.soillab.resilientmodulus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.ModulusTestPoint
import com.example.soillab.data.ModulusTestType // 🟢 استيراد النوع الصحيح
import com.example.soillab.data.ResilientModulusResult
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

// 🟢 (تعديل) الدالة (Signature)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientModulusScreen(
    viewModel: ResilientViewModel, // 🟢 استخدام ViewModel المصحح
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,
    // ❌ (حذف) boreholeId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // 🟢 (إضافة) حالة لعرض نافذة اختيار الجسّة
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 🟢 (إضافة) الاستماع لطلب الـ ViewModel لفتح النافذة
    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
        }
    }

    // 🟢 (إضافة) عرض النافذة المنبثقة عند الحاجة
    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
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
        viewModel.loadReportForEditing(reportIdToLoad) // 🟢 (تعديل)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 🟢 (إضافة) قسم ربط الجسّة الجديد
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            // 1. معلومات العينة والمشروع
            // 🟢 (تعديل) تمرير `isEnabled`
            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null // تعطيل إذا تم الربط
            )

            // 2. إعدادات العينة والاختبار
            SampleParametersPanel(
                uiState = uiState,
                onSampleHeightChange = viewModel::onSampleHeightChange,
                onSampleDiameterChange = viewModel::onSampleDiameterChange,
                onTestTypeChange = viewModel::onTestTypeChange
            )

            // 3. إدخال بيانات تسلسلات الاختبار
            SequenceDataPanel(
                sequences = uiState.sequences,
                onDeformationChange = viewModel::onDeformationChange
            )

            // 4. أزرار الإجراءات
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
            )

            // 5. رسالة إرشادية
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                // 🟢 استخدام النصوص الجديدة
                InfoPanel(text = stringResource(R.string.mr_info_awaiting_data))
            }

            // 6. قسم النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    ResultsPanel(result = result)
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        // مؤشر التحميل
        AnimatedVisibility(
            visible = uiState.isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- قسم إعدادات العينة والاختبار ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SampleParametersPanel(
    uiState: ResilientModulusUiState,
    onSampleHeightChange: (String) -> Unit,
    onSampleDiameterChange: (String) -> Unit,
    onTestTypeChange: (ModulusTestType) -> Unit
) {
    var testTypeExpanded by remember { mutableStateOf(false) }

    // 🟢 استخدام النصوص الجديدة
    DataPanel(title = stringResource(R.string.mr_setup_title)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                value = uiState.sampleHeight,
                onValueChange = onSampleHeightChange,
                label = stringResource(R.string.mr_sample_height),
                modifier = Modifier.weight(1f)
            )
            NeuralInput(
                value = uiState.sampleDiameter,
                onValueChange = onSampleDiameterChange,
                label = stringResource(R.string.mr_sample_diameter),
                modifier = Modifier.weight(1f)
            )
        }

        // القائمة المنسدلة لاختيار نوع الاختبار (يحدد التسلسلات)
        ExposedDropdownMenuBox(
            expanded = testTypeExpanded,
            onExpandedChange = { testTypeExpanded = !testTypeExpanded },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            OutlinedTextField(
                // 🟢 استخدام النصوص الجديدة
                value = if (uiState.testType == ModulusTestType.SUBGRADE) stringResource(R.string.mr_type_subgrade) else stringResource(R.string.mr_type_base),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.mr_test_type_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = testTypeExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = testTypeExpanded,
                onDismissRequest = { testTypeExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.mr_type_subgrade)) },
                    onClick = {
                        onTestTypeChange(ModulusTestType.SUBGRADE)
                        testTypeExpanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.mr_type_base)) },
                    onClick = {
                        onTestTypeChange(ModulusTestType.BASE_AGGREGATE)
                        testTypeExpanded = false
                    }
                )
            }
        }
    }
}

// --- قسم إدخال بيانات تسلسلات الاختبار ---
@Composable
fun SequenceDataPanel(
    sequences: List<ModulusTestPoint>,
    onDeformationChange: (Int, String) -> Unit
) {
    // 🟢 استخدام النصوص الجديدة
    DataPanel(title = stringResource(R.string.mr_sequence_title)) {

        // استخدام LazyColumn لأنه لدينا 15+ تسلسل
        LazyColumn(
            modifier = Modifier.heightIn(max = 400.dp), // تحديد ارتفاع أقصى للقائمة
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(sequences, key = { _, seq -> seq.sequenceNo }) { index, sequence ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background, shape = MaterialTheme.shapes.small) // 🟢 (تصحيح)
                        .padding(8.dp)
                ) {
                    Text(
                        // 🟢 استخدام النصوص الجديدة
                        text = stringResource(R.string.mr_sequence_label, sequence.sequenceNo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // عرض قيم الإجهاد للقراءة فقط
                        ResultDisplay(
                            // 🟢 استخدام النصوص الجديدة
                            title = stringResource(R.string.mr_confining_stress),
                            value = "${sequence.confiningStress} kPa",
                            modifier = Modifier.weight(1f)
                        )
                        ResultDisplay(
                            // 🟢 استخدام النصوص الجديدة
                            title = stringResource(R.string.mr_cyclic_stress),
                            value = "${sequence.cyclicStress} kPa",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // حقل الإدخال الرئيسي
                    NeuralInput(
                        value = sequence.resilientDeformation_mm,
                        onValueChange = { onDeformationChange(index, it) },
                        // 🟢 استخدام النصوص الجديدة
                        label = stringResource(R.string.mr_resilient_deformation),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

// --- قسم عرض النتائج ---
@Composable
fun ResultsPanel(result: ResilientModulusResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 🟢 استخدام النصوص الجديدة
        DataPanel(title = stringResource(R.string.mr_results_title)) {
            ResultDisplay(
                title = stringResource(R.string.mr_k1),
                value = String.format(Locale.US, "%.0f", result.k1),
                isPrimary = true
            )
            ResultDisplay(
                title = stringResource(R.string.mr_k2),
                value = String.format(Locale.US, "%.3f", result.k2),
                isPrimary = true
            )
            ResultDisplay(
                title = stringResource(R.string.mr_r_squared),
                value = String.format(Locale.US, "%.3f", result.rSquared)
            )
            ResultDisplay(
                title = stringResource(R.string.mr_equation),
                value = "Mr = ${String.format(Locale.US, "%.0f", result.k1)} * (θ)^${String.format(Locale.US, "%.3f", result.k2)}"
            )
        }

        // المخطط البياني (Log-Log)
        MrChart(result = result)
    }
}

// --- المخطط البياني (Log-Log) لـ Mr vs Theta ---
@Composable
fun MrChart(result: ResilientModulusResult, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    AndroidView(
        factory = {
            LineChart(context).apply {
                // 🟢 استخدام النصوص الجديدة
                description.text = context.getString(R.string.mr_chart_title)
                description.textColor = onSurfaceVariant.toArgb()
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for chart.")
                setNoDataTextColor(onSurfaceVariant.toArgb())

                xAxis.apply {
                    textColor = onSurfaceVariant.toArgb()
                    position = XAxis.XAxisPosition.BOTTOM
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.US, "%.0f", 10f.pow(value))
                        }
                    }
                }
                axisLeft.apply {
                    textColor = onSurfaceVariant.toArgb()
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            return String.format(Locale.US, "%.0f", 10f.pow(value))
                        }
                    }
                }
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariant.toArgb()
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            }
        },
        update = { chart ->
            // 1. تحويل نقاط البيانات إلى لوغاريتم
            val pointEntries = result.calculatedPoints.mapNotNull {
                if(it.bulkStress_kPa > 0 && it.mr_MPa > 0) { // اللوغاريتم يتطلب قيم > 0
                    Entry(log10(it.bulkStress_kPa.toFloat()), log10(it.mr_MPa.toFloat()))
                } else null
            }

            val pointDataSet = LineDataSet(pointEntries, context.getString(R.string.mr_chart_points)).apply {
                color = primaryColor.toArgb()
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                lineWidth = 0f // نقاط فقط
            }

            // 2. رسم خط الانحدار (K-Theta)
            val minLogTheta = pointEntries.minOfOrNull { it.x } ?: 0f
            val maxLogTheta = pointEntries.maxOfOrNull { it.x } ?: 1f

            val logK1 = log10(result.k1.toFloat())
            val k2 = result.k2.toFloat()

            val lineEntries = listOf(
                Entry(minLogTheta, logK1 + k2 * minLogTheta),
                Entry(maxLogTheta, logK1 + k2 * maxLogTheta)
            )

            val lineDataSet = LineDataSet(lineEntries, context.getString(R.string.mr_chart_fit_line)).apply {
                color = primaryColor.toArgb()
                lineWidth = 2f
                enableDashedLine(10f, 5f, 0f)
                setDrawCircles(false)
                setDrawValues(false)
            }

            val dataSets = mutableListOf<ILineDataSet>(pointDataSet, lineDataSet)
            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}