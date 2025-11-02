package com.example.soillab.proctor

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
// (تصحيح) تغيير الاستيراد إلى .filled
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.*

// --- شاشة بروكتور الرئيسية (تصميم مدمج) ---
@Composable
fun ProctorScreenImproved(
    viewModel: ProctorViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // تحميل التقرير عند فتح الشاشة
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    // عرض حاسبة الرطوبة المنبثقة إذا كانت مفتوحة
    if (uiState.isCalculatorOpen) {
        MoistureContentCalculatorDialog(
            onDismiss = { viewModel.showMoistureCalculator(false) },
            onCalculate = { moisture ->
                viewModel.onMoistureChange(moisture) // تعيين النتيجة في حقل المحتوى المائي
                viewModel.showMoistureCalculator(false) // إغلاق النافذة
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
        ) {

            // 1. معلومات العينة والمشروع
            TestInfoSection(uiState.parameters.testInfo) { newInfo ->
                viewModel.onParamsChange(uiState.parameters.copy(testInfo = newInfo))
            }

            // 2. إعدادات الاختبار (نوع الاختبار، القالب، Gs)
            ProctorSetupPanel(
                parameters = uiState.parameters,
                onParamsChange = viewModel::onParamsChange,
                onTestTypeChange = viewModel::onTestTypeChange
            )

            // 3. إدخال بيانات النقاط
            ProctorDataEntryPanel(
                uiState = uiState,
                onWetSoilMoldChange = viewModel::onWetSoilMoldChange,
                onMoistureChange = viewModel::onMoistureChange,
                onAddPoint = viewModel::addPoint,
                onRemovePoint = viewModel::removePoint,
                onShowCalculator = { viewModel.showMoistureCalculator(true) }
            )

            // 4. أزرار الإجراءات (حساب / تحميل مثال)
            ActionButtons(
                onCompute = viewModel::calculateProctor,
                onLoadExample = viewModel::loadExampleData
            )

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general)) // استخدام نص عام
            }

            // 6. قسم النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    ProctorResultsSection(
                        result = result,
                        fieldMoistureInput = uiState.fieldMoistureInput,
                        onFieldMoistureChange = viewModel::onFieldMoistureChange,
                        requiredCompactionInput = uiState.requiredCompactionInput,
                        onRequiredCompactionChange = viewModel::onRequiredCompactionChange,
                        gsValue = uiState.parameters.specificGravity // تمرير Gs للرسم البياني
                    )
                }
            }

            Spacer(Modifier.height(32.dp)) // مسافة إضافية في الأسفل
        }

        // مؤشر التحميل (يظهر فوق المحتوى)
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

// --- قسم إعدادات اختبار بروكتور ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorSetupPanel(
    parameters: ProctorTestParameters,
    onParamsChange: (ProctorTestParameters) -> Unit,
    onTestTypeChange: (ProctorTestType) -> Unit
) {
    var testTypeExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.proctor_setup_title)) {
        // القائمة المنسدلة لاختيار نوع الاختبار
        ExposedDropdownMenuBox(
            expanded = testTypeExpanded,
            onExpandedChange = { testTypeExpanded = !testTypeExpanded },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = stringResource(id = parameters.testType.displayNameResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.proctor_test_type_label)) },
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
                ProctorTestType.values().forEach { type ->
                    DropdownMenuItem(
                        text = { Text(stringResource(type.displayNameResId)) },
                        onClick = {
                            onTestTypeChange(type)
                            testTypeExpanded = false
                        }
                    )
                }
            }
        }

        // حقول إدخال معلومات القالب والوزن النوعي
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                value = parameters.moldWeight,
                onValueChange = { onParamsChange(parameters.copy(moldWeight = it)) },
                label = stringResource(R.string.proctor_mold_weight_g),
                modifier = Modifier.weight(1f)
            )
            NeuralInput(
                value = parameters.moldVolume,
                onValueChange = { onParamsChange(parameters.copy(moldVolume = it)) },
                label = stringResource(R.string.proctor_mold_volume_cm3),
                modifier = Modifier.weight(1f)
            )
        }
        NeuralInput(
            value = parameters.specificGravity,
            onValueChange = { onParamsChange(parameters.copy(specificGravity = it)) },
            label = stringResource(R.string.proctor_specific_gravity)
            // --- (تصحيح) تم حذف الأسطر المسببة للخطأ ---
            // infoTitleResId = R.string.info_gs_title,
            // infoContentResId = R.string.info_gs_content
            // --- (نهاية التصحيح) ---
        )
    }
}

// --- قسم إدخال بيانات نقاط بروكتور ---
@Composable
fun ProctorDataEntryPanel(
    uiState: ProctorUiState,
    onWetSoilMoldChange: (String) -> Unit,
    onMoistureChange: (String) -> Unit,
    onAddPoint: () -> Unit,
    onRemovePoint: (ProctorDataPoint) -> Unit,
    onShowCalculator: () -> Unit
) {
    DataPanel(title = stringResource(R.string.proctor_data_entry_title)) {
        // حقول الإدخال للنقطة الجديدة
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(
                value = uiState.currentWetSoilMold,
                onValueChange = onWetSoilMoldChange,
                label = stringResource(R.string.proctor_wet_soil_mold_g),
                modifier = Modifier.weight(1f)
            )
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(
                    value = uiState.currentMoisture,
                    onValueChange = onMoistureChange,
                    label = stringResource(R.string.proctor_moisture_content_percent),
                    modifier = Modifier.weight(1f)
                )
                // (تصحيح) استخدام Icons.Filled.Calculate
                IconButton(onClick = onShowCalculator, modifier = Modifier.padding(top = 16.dp)) {
                    Icon(Icons.Filled.Calculate, contentDescription = stringResource(R.string.proctor_mc_calculator_title))
                }
            }
        }

        // زر إضافة النقطة
        Button(
            onClick = onAddPoint,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = uiState.currentWetSoilMold.isNotBlank() && uiState.currentMoisture.isNotBlank()
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.add_point))
        }

        // عرض قائمة النقاط المدخلة
        if (uiState.points.isNotEmpty()) {
            Divider(modifier = Modifier.padding(vertical = 12.dp))
            Text(stringResource(R.string.data_points), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(
                modifier = Modifier.heightIn(max = 200.dp) // تحديد ارتفاع أقصى للقائمة
            ) {
                items(uiState.points) { point ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MC: ${String.format(Locale.US, "%.1f", point.moistureContent)}%, Dry Density: ${String.format(Locale.US, "%.3f", point.dryDensity)} g/cm³",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        IconButton(onClick = { onRemovePoint(point) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// --- قسم عرض النتائج ---
@Composable
fun ProctorResultsSection(
    result: ProctorResult,
    fieldMoistureInput: String,
    onFieldMoistureChange: (String) -> Unit,
    requiredCompactionInput: String,
    onRequiredCompactionChange: (String) -> Unit,
    gsValue: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. لوحة النتائج الرئيسية (MDD و OMC)
        DataPanel(title = stringResource(R.string.proctor_results_title)) {
            ResultDisplay(
                title = stringResource(R.string.proctor_mdd),
                value = "${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³",
                isPrimary = true
            )
            ResultDisplay(
                title = stringResource(R.string.proctor_omc),
                value = "${String.format(Locale.US, "%.1f", result.optimumMoistureContent)}%",
                isPrimary = true
            )
            ResultDisplay(
                title = "95% MDD", // يمكن إضافة نص
                value = "${String.format(Locale.US, "%.3f", result.ninetyFivePercentMDD)} g/cm³"
            )
        }

        // 2. المخطط البياني
        ProctorChart(
            result = result,
            gs = gsValue.toDoubleOrNull() ?: 2.70, // استخدام القيمة من الإعدادات
            modifier = Modifier.fillMaxWidth().height(300.dp)
        )

        // 3. لوحة محاكي الدمك الميداني
        FieldCompactionPanel(
            result = result,
            fieldMoistureInput = fieldMoistureInput,
            onFieldMoistureChange = onFieldMoistureChange,
            requiredCompactionInput = requiredCompactionInput,
            onRequiredCompactionChange = onRequiredCompactionChange
        )
    }
}

// --- لوحة محاكي الدمك الميداني ---
@Composable
fun FieldCompactionPanel(
    result: ProctorResult,
    fieldMoistureInput: String,
    onFieldMoistureChange: (String) -> Unit,
    requiredCompactionInput: String,
    onRequiredCompactionChange: (String) -> Unit
) {
    DataPanel(title = stringResource(R.string.proctor_field_sim_title)) {
        // إدخال المحتوى المائي الميداني
        NeuralInput(
            value = fieldMoistureInput,
            onValueChange = onFieldMoistureChange,
            label = stringResource(R.string.proctor_field_mc_percent)
        )

        // عرض الكثافة الجافة الممكن تحقيقها عند هذا المحتوى المائي
        result.achievableDryDensity?.let {
            ResultDisplay(
                title = stringResource(R.string.proctor_achievable_density),
                value = "${String.format(Locale.US, "%.3f", it)} g/cm³",
                valueColor = MaterialTheme.colorScheme.secondary
            )
        }

        Spacer(Modifier.height(8.dp))

        // إدخال نسبة الدمك المطلوبة
        NeuralInput(
            value = requiredCompactionInput,
            onValueChange = onRequiredCompactionChange,
            label = stringResource(R.string.proctor_required_compaction)
        )

        // (تعديل) استخدام MoistureRange (range.minMc و range.maxMc)
        result.compactionBand?.let { range ->
            ResultDisplay(
                title = stringResource(R.string.proctor_acceptable_mc_range),
                value = "${String.format(Locale.US, "%.1f", range.minMc)}% - ${String.format(Locale.US, "%.1f", range.maxMc)}%",
                valueColor = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

// --- المخطط البياني لبروكتور ---
@Composable
fun ProctorChart(
    result: ProctorResult,
    gs: Double,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = "Compaction Curve" // نص جديد مطلوب
                description.textColor = onSurfaceVariant.toArgb()
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for chart.")
                setNoDataTextColor(onSurfaceVariant.toArgb())

                xAxis.apply {
                    textColor = onSurfaceVariant.toArgb()
                    position = XAxis.XAxisPosition.BOTTOM
                    isGranularityEnabled = true
                }
                axisLeft.apply {
                    textColor = onSurfaceVariant.toArgb()
                    // تحديد الحد الأدنى والأقصى بناءً على البيانات
                }
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariant.toArgb()
                legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                legend.orientation = Legend.LegendOrientation.HORIZONTAL
                legend.setDrawInside(false)
            }
        },
        update = { chart ->
            // (تعديل) استخدام .mc و .dd من FloatPair
            val curveEntries = result.fittedCurvePoints.map { Entry(it.mc, it.dd) }
            val curveDataSet = LineDataSet(curveEntries, "Compaction Curve").apply {
                color = primaryColor.toArgb()
                lineWidth = 2.5f
                setDrawCircles(false)
                setDrawValues(false)
            }

            val pointEntries = result.points.map { Entry(it.moistureContent.toFloat(), it.dryDensity.toFloat()) }
            val pointDataSet = LineDataSet(pointEntries, "Data Points").apply {
                color = primaryColor.toArgb()
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                lineWidth = 0f // نقاط فقط
            }

            // (تعديل) استخدام .mc و .dd من FloatPair
            val zavEntries = result.zavCurvePoints.map { Entry(it.mc, it.dd) }
            val zavDataSet = LineDataSet(zavEntries, "ZAV Curve (Gs=%.2f)".format(gs)).apply {
                color = secondaryColor.toArgb()
                lineWidth = 1.5f
                enableDashedLine(10f, 5f, 0f)
                setDrawCircles(false)
                setDrawValues(false)
            }

            // 4. خطوط MDD و OMC
            chart.axisLeft.removeAllLimitLines()
            val mddLine = LimitLine(result.maxDryDensity, "MDD").apply {
                lineColor = primaryColor.toArgb()
                lineWidth = 1f
                enableDashedLine(10f, 5f, 0f)
                textColor = primaryColor.toArgb()
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            }
            chart.axisLeft.addLimitLine(mddLine)

            chart.xAxis.removeAllLimitLines()
            val omcLine = LimitLine(result.optimumMoistureContent, "OMC").apply {
                lineColor = primaryColor.toArgb()
                lineWidth = 1f
                enableDashedLine(10f, 5f, 0f)
                textColor = primaryColor.toArgb()
                labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
            }
            chart.xAxis.addLimitLine(omcLine)

            // تجميع البيانات وتحديث المخطط
            val dataSets = mutableListOf<ILineDataSet>(curveDataSet, pointDataSet, zavDataSet)
            chart.data = LineData(dataSets)

            // تحديد حدود المحاور تلقائيًا بناءً على البيانات
            val minY = (result.points.minOfOrNull { it.dryDensity } ?: 1.5).toFloat() * 0.95f
            val maxY = (result.zavCurvePoints.maxOfOrNull { it.dd } ?: 2.4f) * 1.05f
            chart.axisLeft.axisMinimum = minY
            chart.axisLeft.axisMaximum = maxY

            chart.invalidate() // تحديث الرسم البياني
        },
        modifier = modifier
    )
}

