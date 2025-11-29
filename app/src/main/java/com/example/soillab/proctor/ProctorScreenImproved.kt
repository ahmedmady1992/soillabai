package com.example.soillab.proctor

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.*
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import kotlinx.coroutines.launch
import java.util.*

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorScreenImproved(
    viewModel: ProctorViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,
    // ❌ (حذف) boreholeId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ProctorDrawerContent(
                testInfo = uiState.parameters.testInfo,
                onTestInfoChange = { newInfo ->
                    viewModel.onParamsChange(uiState.parameters.copy(testInfo = newInfo))
                },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.proctor_title), fontWeight = FontWeight.Bold) }, // Corrected string resource
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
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
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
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
                    ProctorSetupPanel(
                        parameters = uiState.parameters,
                        onParamsChange = viewModel::onParamsChange,
                        onTestTypeChange = viewModel::onTestTypeChange
                    )
                }
                item {
                    ProctorDataEntryPanel(
                        uiState = uiState,
                        onWetSoilMoldChange = viewModel::onWetSoilMoldChange,
                        onMoistureChange = viewModel::onMoistureChange,
                        onAddPoint = viewModel::addPoint,
                        onRemovePoint = viewModel::removePoint,
                        onShowCalculator = { viewModel.showMoistureCalculator(true) }
                    )
                }
                item {
                    ActionButtons(
                        onCompute = viewModel::calculateProctor,
                        onLoadExample = viewModel::loadExampleData
                    )
                }
                item {
                    AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general)) // استخدام نص عام
                    }
                }
                item {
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
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctorDrawerContent(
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
            label = stringResource(R.string.proctor_specific_gravity),
            infoTitleResId = R.string.info_gs_title, // 🟢 (تصحيح)
            infoContentResId = R.string.info_gs_content // 🟢 (تصحيح)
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
                // زر لفتح حاسبة الرطوبة
                IconButton(onClick = onShowCalculator, modifier = Modifier.padding(top = 16.dp)) {
                    Icon(Icons.Default.Calculate, contentDescription = stringResource(R.string.proctor_mc_calculator_title))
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

        // 4. (جديد) لوحة التنبؤات
        DataPanel(title = stringResource(R.string.prediction_panel_title)) {
            result.predictedSoakedCBR?.let {
                ResultDisplayWithInfo(
                    title = stringResource(R.string.proctor_predicted_cbr),
                    value = "~ ${String.format(Locale.US, "%.0f", it)}%",
                    infoTitleResId = R.string.info_prediction_title,
                    infoContentResId = R.string.info_prediction_content
                )
            }
            result.swellPotential?.let {
                ResultDisplayWithInfo(
                    title = stringResource(R.string.proctor_swell_potential),
                    value = it.name, // (يمكن تحويلها إلى نص من strings.xml)
                    infoTitleResId = R.string.info_swell_title,
                    infoContentResId = R.string.info_swell_content
                )
            }
        }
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
        // عرض نطاق المحتوى المائي المقبول لتحقيق هذه النسبة
        result.compactionBand?.let { (min, max) ->
            ResultDisplay(
                title = stringResource(R.string.proctor_acceptable_mc_range),
                value = "${String.format(Locale.US, "%.1f", min)}% - ${String.format(Locale.US, "%.1f", max)}%",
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
                description.text = "Compaction Curve"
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
                }

                axisRight.isEnabled = false

                legend.apply {
                    textColor = onSurfaceVariant.toArgb()
                    verticalAlignment = Legend.LegendVerticalAlignment.TOP
                    horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                    orientation = Legend.LegendOrientation.HORIZONTAL
                    setDrawInside(false)
                }
            }
        },
        update = { chart ->
            // 1. منحنى الدمك المُلائم
            // 🟢 (تصحيح) استخدام FloatPair
            val curveEntries = result.fittedCurvePoints.map { Entry(it.mc, it.dd) }
            val curveDataSet = LineDataSet(curveEntries, "Compaction Curve").apply {
                color = primaryColor.toArgb()
                lineWidth = 2.5f
                setDrawCircles(false)
                setDrawValues(false)
            }

            // 2. نقاط البيانات الأصلية
            val pointEntries = result.points.map { Entry(it.moistureContent.toFloat(), it.dryDensity.toFloat()) }
            val pointDataSet = LineDataSet(pointEntries, "Data Points").apply {
                color = primaryColor.toArgb()
                setCircleColor(primaryColor.toArgb())
                circleRadius = 4f
                setDrawValues(false)
                lineWidth = 0f // نقاط فقط
            }

            // 3. منحنى ZAV (نسبة الفراغات الهوائية الصفرية)
            // 🟢 (تصحيح) استخدام FloatPair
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
            // 🟢 (تصحيح) استخدام FloatPair
            val maxY = (result.zavCurvePoints.maxOfOrNull { it.dd } ?: 2.4f) * 1.05f
            chart.axisLeft.axisMinimum = minY
            chart.axisLeft.axisMaximum = maxY

            chart.invalidate() // تحديث الرسم البياني
        },
        modifier = modifier
    )
}