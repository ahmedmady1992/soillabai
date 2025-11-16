package com.example.soillab.sieveanalysis

import android.content.Context
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.example.soillab.R
import com.example.soillab.data.*
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import com.example.soillab.ui.theme.Yellow500
import java.util.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow


// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?, // 🟢 (إضافة)
    // ❌ (حذف) boreholeId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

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

    // (ملاحظة: منطق التحميل الخاص بـ Sieve (مع SampleType) موجود في MainActivity.kt)

    // عرض نافذة المواصفة المخصصة
    if (uiState.showingCustomSpecDialog) {
        CustomSpecDialog(
            sieves = uiState.sieves.filter { it.opening > 0 },
            onDismiss = { viewModel.showCustomSpecDialog(false) },
            onSave = { name, limits -> viewModel.saveCustomSpec(name, limits) }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()) // تمكين التمرير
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

            // 2. إعدادات الاختبار (نوع العينة، حدود أتربرج)
            SieveSetupSection(viewModel, uiState)

            // 3. إدخال بيانات المناخل
            SieveDataSection(viewModel, uiState)

            // 4. أزرار الإجراءات
            ActionButtons(
                onCompute = { viewModel.calculate() },
                onLoadExample = { viewModel.loadExampleData() } // 🟢 (تصحيح)
            )

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_sieve_automatic))
            }

            // 6. قسم النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let {
                    SieveResultsSection(viewModel, uiState)
                }
            }

            Spacer(Modifier.height(32.dp)) // مسافة إضافية في الأسفل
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

// --- قسم إعدادات الاختبار ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveSetupSection(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    var sampleTypeExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.sieve_classification_params)) {
        // القائمة المنسدلة لاختيار نوع العينة (تربة أو ركام)
        ExposedDropdownMenuBox(
            expanded = sampleTypeExpanded,
            onExpandedChange = { sampleTypeExpanded = !sampleTypeExpanded },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = stringResource(id = uiState.sampleType.displayNameResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.sample_type_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sampleTypeExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = sampleTypeExpanded,
                onDismissRequest = { sampleTypeExpanded = false }
            ) {
                SampleType.values().forEach { type ->
                    DropdownMenuItem(
                        text = { Text(stringResource(type.displayNameResId)) },
                        onClick = {
                            viewModel.onSampleTypeChange(type)
                            sampleTypeExpanded = false
                        }
                    )
                }
            }
        }

        // حقل إدخال الوزن الأولي
        NeuralInput(
            value = uiState.parameters.initialWeight,
            onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(initialWeight = it)) },
            label = stringResource(R.string.sieve_initial_weight_g)
        )
        // إظهار حقول حدود أتربرج فقط إذا كان نوع العينة "تربة"
        AnimatedVisibility(visible = uiState.sampleType == SampleType.SOIL) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                NeuralInput(
                    value = uiState.parameters.liquidLimit,
                    onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(liquidLimit = it)) },
                    label = stringResource(R.string.liquid_limit)
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeuralInput(
                    value = uiState.parameters.plasticLimit,
                    onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(plasticLimit = it)) },
                    label = stringResource(R.string.plastic_limit)
                )
            }
        }
    }
}

// --- قسم إدخال بيانات المناخل ---
@Composable
fun SieveDataSection(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    DataPanel(title = stringResource(R.string.sieve_retained_weights)) {
        // استخدام LazyColumn لعرض قائمة المناخل بكفاءة (مهم للقوائم الطويلة)
        LazyColumn(
            modifier = Modifier.heightIn(max = 400.dp), // تحديد ارتفاع أقصى للقائمة
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(uiState.sieves, key = { _, sieve -> sieve.name }) { index, sieve ->
                if (sieve.opening > 0) { // عدم عرض حقل إدخال لـ "Pan"
                    NeuralInput(
                        value = sieve.retainedWeight,
                        onValueChange = { weight -> viewModel.onSieveWeightChange(index, weight) },
                        // تسمية واضحة تدمج اسم المنخل
                        label = "${stringResource(R.string.sieve_retained_weight_g)} on ${sieve.name}"
                    )
                }
            }
        }
    }
}

// --- قسم عرض النتائج ---
@Composable
fun SieveResultsSection(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    // التأكد من وجود النتائج (على الرغم من التحقق في AnimatedVisibility)
    uiState.result?.let { result ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // 1. لوحة المواصفات
            SpecificationPanel(viewModel, uiState)
            // 2. المخطط البياني للتدرج (نسخة MPAndroidChart)
            GradationChart(result.sieves, uiState.selectedSpec)
            // 3. جدول بيانات التدرج
            SieveTable(result.sieves)
            // 4. لوحة ملخص الخصائص (Cu, Cc, Fines...)
            ResultsDashboard(result)
            // 5. لوحة التصنيف (AASHTO, USCS)
            result.classification?.let { ClassificationPanel(it) }
            // 6. لوحة التنبؤات (MDD, OMC, CBR)
            result.predictedProperties?.let { PredictionPanel(it) }
        }
    }
}

// --- جدول بيانات التدرج ---
@Composable
fun SieveTable(sieves: List<Sieve>) {
    DataPanel(title = "Gradation Data") { // النص يحتاج إضافة لـ strings.xml
        Column {
            // صف الرأس
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .padding(vertical = 8.dp)
            ) {
                Text(stringResource(R.string.sieve_header_name), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(stringResource(R.string.sieve_header_retained), modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(stringResource(R.string.sieve_header_passing), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            // صفوف البيانات
            sieves.forEach { sieve ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(sieve.name, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text(String.format(Locale.US, "%.1f", sieve.cumulativeRetained), modifier = Modifier.weight(1.5f), textAlign = TextAlign.Center)
                    Text(String.format(Locale.US, "%.1f", sieve.percentPassing), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// --- (تحديث جذري) المخطط البياني للتدرج باستخدام MPAndroidChart ---
@Composable
fun GradationChart(sieves: List<Sieve>, spec: Specification?) {
    val context = LocalContext.current
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    AndroidView(
        factory = {
            LineChart(context).apply {
                description.text = context.getString(R.string.sieve_gradation_curve)
                description.textColor = onSurfaceVariantColor.toArgb()
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText("No data for chart.")
                setNoDataTextColor(onSurfaceVariantColor.toArgb())

                xAxis.apply {
                    textColor = onSurfaceVariantColor.toArgb()
                    position = XAxis.XAxisPosition.BOTTOM
                    isGranularityEnabled = true
                    valueFormatter = object : ValueFormatter() {
                        override fun getAxisLabel(value: Float, axis: com.github.mikephil.charting.components.AxisBase?): String {
                            // تحويل القيمة اللوغاريتمية مرة أخرى إلى القيمة الأصلية لعرضها
                            val originalValue = 10f.pow(value)
                            return when {
                                originalValue > 10 -> "%.0f".format(originalValue)
                                originalValue > 1 -> "%.1f".format(originalValue)
                                else -> "%.2f".format(originalValue)
                            }
                        }
                    }
                    // --- (تصحيح جذري) استخدام الخاصية الصحيحة ---
                    axisLeft.isInverted = true
                    // --- نهاية التصحيح ---
                }
                axisLeft.apply {
                    textColor = onSurfaceVariantColor.toArgb()
                    axisMinimum = 0f
                    axisMaximum = 100f
                    setLabelCount(6, true) // 0, 20, 40, 60, 80, 100
                }
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariantColor.toArgb()
            }
        },
        update = { chart ->
            // تحويل بيانات المناخل إلى نقاط لوغاريتمية
            val entries = sieves
                .filter { it.opening > 0.01 } // تجاهل الصينية والفتحات الصغيرة جدًا
                .map { Entry(log10(it.opening.toFloat()), it.percentPassing.toFloat()) }
                .sortedBy { it.x } // الفرز حسب القيمة اللوغاريتمية

            val dataSet = LineDataSet(entries, "Gradation Curve").apply {
                color = primaryColor.toArgb()
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                lineWidth = 2f
            }

            val dataSets = mutableListOf<ILineDataSet>(dataSet)

            // رسم حدود المواصفات (إذا تم تحديدها)
            spec?.limits?.let { limits ->
                val minEntries = limits
                    .filter { it.sieveOpening > 0.01 }
                    .map { Entry(log10(it.sieveOpening.toFloat()), it.minPassing) }
                    .sortedBy { it.x }

                val maxEntries = limits
                    .filter { it.sieveOpening > 0.01 }
                    .map { Entry(log10(it.sieveOpening.toFloat()), it.maxPassing) }
                    .sortedBy { it.x }

                val minDataSet = LineDataSet(minEntries, "Spec. Min").apply {
                    color = errorColor.toArgb()
                    lineWidth = 1.5f
                    setDrawCircles(false)
                    enableDashedLine(10f, 5f, 0f)
                }
                val maxDataSet = LineDataSet(maxEntries, "Spec. Max").apply {
                    color = errorColor.toArgb()
                    lineWidth = 1.5f
                    setDrawCircles(false)
                    enableDashedLine(10f, 5f, 0f)
                }
                dataSets.add(minDataSet)
                dataSets.add(maxDataSet)
            }

            chart.data = LineData(dataSets)
            chart.invalidate() // تحديث الرسم البياني
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .padding(vertical = 16.dp)
    )
}
// --- نهاية التحديث الجذري ---

// --- لوحة ملخص الخصائص ---
@Composable
fun ResultsDashboard(result: SieveAnalysisResult) {
    DataPanel(title = stringResource(R.string.sieve_summary_properties)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            DataChip(stringResource(R.string.sieve_percent_gravel), String.format(Locale.US, "%.1f", result.percentGravel) + "%")
            DataChip(stringResource(R.string.sieve_percent_sand), String.format(Locale.US, "%.1f", result.percentSand) + "%")
            DataChip(stringResource(R.string.sieve_percent_fines), String.format(Locale.US, "%.1f", result.percentFines) + "%")
        }
        Divider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

        ResultDisplayWithInfo(stringResource(R.string.sieve_cu), result.cu?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A", R.string.info_cu_title, R.string.info_cu_content)
        ResultDisplayWithInfo(stringResource(R.string.sieve_cc), result.cc?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A", R.string.info_cc_title, R.string.info_cc_content)
        ResultDisplayWithInfo(stringResource(R.string.sieve_fineness_modulus), String.format(Locale.US, "%.2f", result.finenessModulus), R.string.info_fm_title, R.string.info_fm_content)

        result.estimatedPermeability?.let {
            ResultDisplay(stringResource(R.string.est_permeability), "${String.format(Locale.US, "%.2E", it)} cm/s")
        }
        result.frostSusceptibility?.let {
            ResultDisplay(stringResource(R.string.frost_susceptibility), stringResource(it.resId), valueColor = Color(android.graphics.Color.parseColor(it.colorHex)))
        }
        result.materialLossPercentage?.let {
            val isError = it > 2.0
            ResultDisplay(stringResource(R.string.sieve_material_loss), String.format(Locale.US, "%.2f", it) + "%", valueColor = if(isError) MaterialTheme.colorScheme.error else Green500)
        }
    }
}

// --- لوحة التصنيف ---
@Composable
fun ClassificationPanel(classification: SoilClassificationResult) {
    DataPanel(title = stringResource(R.string.soil_classification)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            DataChip("AASHTO", classification.aashto.groupName)
            DataChip("USCS", classification.uscs.groupName)
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(classification.uscs.groupDescriptionResId), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.sieve_ai_commentary), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        InsightCard(Icons.Default.Info, "Commentary", stringResource(classification.aiCommentaryResId))
    }
}

// --- لوحة التنبؤات ---
@Composable
fun PredictionPanel(predictions: PredictedProperties) {
    DataPanel(title = stringResource(R.string.prediction_panel_title)) {
        predictions.predictedMdd?.let {
            ResultDisplayWithInfo(stringResource(R.string.predicted_mdd), "${String.format(Locale.US, "%.2f", it)} g/cm³", R.string.info_prediction_title, R.string.info_prediction_content)
        }
        predictions.predictedOmc?.let {
            ResultDisplayWithInfo(stringResource(R.string.predicted_omc), "${String.format(Locale.US, "%.1f", it)}%", R.string.info_prediction_title, R.string.info_prediction_content)
        }
        predictions.predictedCbr?.let {
            ResultDisplayWithInfo(stringResource(R.string.predicted_cbr), "~ ${String.format(Locale.US, "%.0f", it)}%", R.string.info_prediction_title, R.string.info_prediction_content)
        }
    }
}

// --- لوحة اختيار المواصفات ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationPanel(viewModel: SieveAnalysisViewModel, uiState: SieveUiState) {
    var specMenuExpanded by remember { mutableStateOf(false) }
    val predefinedSpecs = SpecificationRepository.getPredefinedSpecs()
    val allSpecs = predefinedSpecs + uiState.customSpecs
    val context = LocalContext.current

    DataPanel(title = stringResource(R.string.spec_compare_title)) {
        ExposedDropdownMenuBox(
            expanded = specMenuExpanded,
            onExpandedChange = { specMenuExpanded = !specMenuExpanded }
        ) {
            OutlinedTextField(
                value = uiState.selectedSpec?.name ?: (uiState.selectedSpec?.nameResId?.let { if (it != 0) stringResource(it) else "" } ?: stringResource(R.string.spec_select)),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.spec_select)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = specMenuExpanded,
                onDismissRequest = { specMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.spec_none)) },
                    onClick = { viewModel.updateSpec(null); specMenuExpanded = false }
                )
                allSpecs.forEach { spec ->
                    DropdownMenuItem(
                        text = { Text(spec.name.ifEmpty { if(spec.nameResId != 0) stringResource(spec.nameResId) else "Unnamed Spec" }) },
                        onClick = { viewModel.updateSpec(spec); specMenuExpanded = false }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.spec_custom), fontWeight = FontWeight.Bold) },
                    onClick = { viewModel.showCustomSpecDialog(true); specMenuExpanded = false }
                )
            }
        }
    }
}

// --- نافذة إنشاء مواصفة مخصصة ---
@Composable
fun CustomSpecDialog(
    sieves: List<Sieve>,
    onDismiss: () -> Unit,
    onSave: (String, List<SpecificationLimit>) -> Unit
) {
    var specName by remember { mutableStateOf("") }
    // استخدام mutableStateMap لضمان إعادة تركيب الواجهة عند تغيير القيم
    val limits = remember { mutableStateMapOf<Double, Pair<String, String>>() }

    // تهيئة الخريطة بالقيم الافتراضية
    LaunchedEffect(sieves) {
        sieves.forEach { sieve ->
            if (sieve.opening > 0 && !limits.containsKey(sieve.opening)) {
                limits[sieve.opening] = "0" to "100"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(stringResource(R.string.custom_spec_panel_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                NeuralInput(
                    value = specName,
                    onValueChange = { specName = it },
                    label = stringResource(R.string.spec_name_label),
                    keyboardType = KeyboardType.Text
                )
                Spacer(Modifier.height(16.dp))
                // عرض حقول الإدخال للمناخل (باستثناء الصينية)
                sieves.filter { it.opening > 0 }.forEach { sieve ->
                    val currentLimits = limits[sieve.opening] ?: ("0" to "100")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sieve.name, modifier = Modifier.width(60.dp))
                        NeuralInput(
                            value = currentLimits.first,
                            onValueChange = { limits[sieve.opening] = it to currentLimits.second },
                            label = stringResource(R.string.min_passing),
                            modifier = Modifier.weight(1f)
                        )
                        NeuralInput(
                            value = currentLimits.second,
                            onValueChange = { limits[sieve.opening] = currentLimits.first to it },
                            label = stringResource(R.string.max_passing),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                // تحويل الخريطة إلى قائمة SpecificationLimit
                val specLimits = limits.map { (opening, pair) ->
                    SpecificationLimit(
                        sieveOpening = opening,
                        minPassing = pair.first.toFloatOrNull() ?: 0f,
                        maxPassing = pair.second.toFloatOrNull() ?: 100f
                    )
                }
                onSave(specName, specLimits)
            }) {
                Text(stringResource(R.string.save_spec))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun DataChip(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Surface(
        color = color,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.wrapContentSize()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.8f))
            Text(text = value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = textColor)
        }
    }
}