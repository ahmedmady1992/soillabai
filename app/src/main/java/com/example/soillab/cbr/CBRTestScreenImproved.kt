package com.example.soillab.cbr

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.R
import com.example.soillab.data.*
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import com.example.soillab.ui.theme.Yellow500
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.util.*

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,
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

    // تحميل التقرير عند فتح الشاشة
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

            // 1. قسم معلومات العينة والمشروع
            // 🟢 (تعديل) تمرير `isEnabled`
            TestInfoSection(
                info = uiState.parameters.testInfo,
                onInfoChange = { newInfo ->
                    viewModel.onParamsChange(uiState.parameters.copy(testInfo = newInfo))
                },
                isEnabled = uiState.selectedBorehole == null // تعطيل إذا تم الربط
            )

            // 2. قسم إعدادات الاختبار وإدخال النقاط
            InputAndParametersSection(viewModel, uiState)

            // 3. قائمة نقاط البيانات المضافة
            DataPointsList(uiState.points, viewModel::removePoint)

            // 4. أزرار الإجراءات (حساب، تحميل مثال)
            // 🟢 (تصحيح) إزالة context
            ActionButtons(onCompute = viewModel::computeCBR, onLoadExample = viewModel::loadExampleData)

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_cbr))
            }

            // 6. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    Column {
                        // أ. الرسم البياني
                        CbrChart(
                            points = uiState.points,
                            correctedPoints = uiState.correctedPoints,
                            onValueSelected = viewModel::onChartValueSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .padding(vertical = 16.dp)
                        )
                        // ب. لوحة النتائج الرقمية الرئيسية
                        ResultSection(result, uiState.requiredCbr, viewModel::onRequiredCbrChange)
                        // ج. لوحة الخصائص الهندسية المقدرة والرؤى
                        result.insights?.let { insights ->
                            EngineeringPropertiesPanel(insights, result)
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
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

// --- قسم إعدادات الاختبار وإدخال النقاط ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputAndParametersSection(viewModel: CBRViewModel, uiState: CBRUiState) {
    var purposeMenuExpanded by remember { mutableStateOf(false) }

    DataPanel(stringResource(R.string.cbr_input_parameters)) {
        // --- حقول إعدادات الاختبار ---
        ExposedDropdownMenuBox(
            expanded = purposeMenuExpanded,
            onExpandedChange = { purposeMenuExpanded = !purposeMenuExpanded },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = stringResource(id = uiState.parameters.testPurpose.displayNameResId),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.test_purpose_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purposeMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = purposeMenuExpanded,
                onDismissRequest = { purposeMenuExpanded = false }
            ) {
                TestPurpose.values().forEach { purpose ->
                    DropdownMenuItem(
                        text = { Text(stringResource(purpose.displayNameResId)) },
                        onClick = {
                            viewModel.onTestPurposeChange(purpose)
                            purposeMenuExpanded = false
                        }
                    )
                }
            }
        }

        NeuralInput(
            value = uiState.parameters.provingRingFactor,
            onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(provingRingFactor = it)) },
            label = stringResource(R.string.proving_ring_factor),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(uiState.parameters.moistureContent, { viewModel.onParamsChange(uiState.parameters.copy(moistureContent = it)) }, stringResource(R.string.moisture_percent), Modifier.weight(1f))
            NeuralInput(uiState.parameters.dryDensity, { viewModel.onParamsChange(uiState.parameters.copy(dryDensity = it)) }, stringResource(R.string.dry_density), Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(uiState.parameters.surchargeWeight, { viewModel.onParamsChange(uiState.parameters.copy(surchargeWeight = it)) }, stringResource(R.string.surcharge_kg), Modifier.weight(1f))
            NeuralInput(uiState.parameters.soakingTime, { viewModel.onParamsChange(uiState.parameters.copy(soakingTime = it)) }, stringResource(R.string.soaking_days), Modifier.weight(1f))
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        // --- حقول إدخال نقاط البيانات ---
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(uiState.penetrationInput, viewModel::onPenetrationChange, stringResource(R.string.penetration_mm), Modifier.weight(1f))
            NeuralInput(uiState.dialReadingInput, viewModel::onDialReadingChange, stringResource(R.string.dial_reading), Modifier.weight(1f))

            Button(onClick = viewModel::addPoint, modifier = Modifier.padding(top = 20.dp)) {
                Icon(Icons.Default.Add, stringResource(R.string.add_point))
            }
        }
    }
}

// --- قائمة نقاط البيانات المضافة ---
@Composable
fun DataPointsList(points: List<CBRDataPoint>, onRemove: (CBRDataPoint) -> Unit) {
    AnimatedVisibility(visible = points.isNotEmpty()) {
        DataPanel(stringResource(R.string.data_points)) {
            Column {
                points.forEach { point ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.data_point_display, point.penetration, point.load),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(onClick = { onRemove(point) }) {
                            Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// --- قسم عرض النتائج الرقمية الرئيسية ---
@Composable
fun ResultSection(result: CBRCalculationResult, requiredCbr: String, onRequiredCbrChange: (String) -> Unit) {
    val requiredCbrValue = requiredCbr.toDoubleOrNull()
    val isPass = requiredCbrValue != null && result.finalCbrValue >= requiredCbrValue
    val passText = stringResource(R.string.pass)
    val failText = stringResource(R.string.fail)
    val passColor = Green500
    val failColor = MaterialTheme.colorScheme.error

    DataPanel(stringResource(R.string.cbr_analysis_results)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NeuralInput(
                value = requiredCbr,
                onValueChange = onRequiredCbrChange,
                label = stringResource(R.string.required_cbr),
                modifier = Modifier.weight(1f)
            )

            if (requiredCbrValue != null) {
                val (text, color) = if (isPass) {
                    passText to passColor
                } else {
                    failText to failColor
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(color, MaterialTheme.shapes.medium)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        ResultDisplayWithInfo(
            title = stringResource(R.string.final_cbr_value),
            value = "${String.format(Locale.US, "%.1f", result.finalCbrValue)} %%",
            infoTitleResId = R.string.info_final_cbr_title,
            infoContentResId = R.string.info_final_cbr_content,
            isPrimary = true,
            valueColor = MaterialTheme.colorScheme.primary
        )
        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

        Text(
            text = stringResource(result.messageResId),
            color = if (result.messageResId == R.string.cbr_calc_warning_5mm) Yellow500 else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        ResultDisplay(stringResource(R.string.cbr_at_2_5), "${String.format(Locale.US, "%.1f", result.cbrAt2_5)} %%")
        ResultDisplay(stringResource(R.string.cbr_at_5_0), "${String.format(Locale.US, "%.1f", result.cbrAt5_0)} %%")
        ResultDisplay(stringResource(R.string.load_at_2_5), "${String.format(Locale.US, "%.3f", result.loadAt2_5)} kN")
        ResultDisplay(stringResource(R.string.load_at_5_0), "${String.format(Locale.US, "%.3f", result.loadAt5_0)} kN")

        ResultDisplayWithInfo(
            title = stringResource(R.string.curve_corrected),
            value = if (result.isCorrected) stringResource(R.string.yes) else stringResource(R.string.no),
            infoTitleResId = R.string.info_corrected_title,
            infoContentResId = R.string.info_corrected_content,
            valueColor = if(result.isCorrected) Yellow500 else MaterialTheme.colorScheme.onBackground
        )
    }
}

// --- قسم عرض الخصائص الهندسية المقدرة والرؤى التحليلية ---
@Composable
fun EngineeringPropertiesPanel(insights: CBRInsights, result: CBRCalculationResult) {
    DataPanel(stringResource(R.string.cbr_engineering_properties)) {
        val ratingColor = try { Color(android.graphics.Color.parseColor(insights.ratingColorHex)) } catch (e: Exception) { MaterialTheme.colorScheme.primary }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.soil_quality_rating), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(insights.qualityRatingResId),
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black,
                modifier = Modifier
                    .background(ratingColor, MaterialTheme.shapes.medium)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

        ResultDisplayWithInfo(
            title = stringResource(R.string.est_resilient_modulus),
            value = insights.estimatedResilientModulus,
            infoTitleResId = R.string.info_mr_title,
            infoContentResId = R.string.info_mr_content
        )

        if (insights.estimatedShearStrength != "0 - 0 kPa") {
            ResultDisplayWithInfo(
                title = stringResource(R.string.est_shear_strength),
                value = insights.estimatedShearStrength,
                infoTitleResId = R.string.info_su_title,
                infoContentResId = R.string.info_su_content
            )
        }

        result.predictedKValue?.let { kValue ->
            ResultDisplayWithInfo(
                title = stringResource(R.string.est_subgrade_modulus),
                value = "${String.format(Locale.US, "%.0f", kValue)} MN/m³",
                infoTitleResId = R.string.info_k_title,
                infoContentResId = R.string.info_k_content
            )
        }

        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))

        InsightCard(icon = Icons.Default.Analytics, title = stringResource(R.string.curve_interpretation), content = stringResource(insights.curveInterpretationResId))
        InsightCard(icon = Icons.Default.Checklist, title = stringResource(R.string.primary_recommendation), content = stringResource(insights.primaryRecommendationResId))
    }
}

// --- الرسم البياني لاختبار CBR ---
@Composable
fun CbrChart(
    points: List<CBRDataPoint>,
    correctedPoints: List<CBRDataPoint>?,
    onValueSelected: (Entry?) -> Unit,
    modifier: Modifier = Modifier
) {
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    AndroidView(
        factory = { context ->
            LineChart(context).apply {
                description.text = context.getString(R.string.cbr_chart_title)
                description.textColor = onSurfaceVariantColor.toArgb()
                axisRight.isEnabled = false
                legend.textColor = onSurfaceVariantColor.toArgb()
                setBackgroundColor(Color.Transparent.toArgb())
                setNoDataText(context.getString(R.string.no_data_cbr_chart))
                setNoDataTextColor(onSurfaceVariantColor.toArgb())

                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) { onValueSelected(e) }
                    override fun onNothingSelected() { onValueSelected(null) }
                })

                axisLeft.apply {
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb()
                    axisLineColor = onSurfaceVariantColor.toArgb()
                    axisMinimum = 0f
                }

                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb()
                    axisLineColor = onSurfaceVariantColor.toArgb()
                    granularity = 1f
                    axisMinimum = 0f

                    val ll25 = LimitLine(2.5f, "2.5 مم").apply {
                        lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f)
                        textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                    }
                    val ll50 = LimitLine(5.0f, "5.0 مم").apply {
                        lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f)
                        textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                    }
                    removeAllLimitLines()
                    addLimitLine(ll25); addLimitLine(ll50)
                }
            }
        },
        update = { chart ->
            val originalEntries = points.map { Entry(it.penetration.toFloat(), it.load.toFloat()) }
            val originalDataSet = LineDataSet(originalEntries, context.getString(R.string.cbr_original_curve)).apply {
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false)
                color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb())
            }

            val dataSets = mutableListOf<ILineDataSet>(originalDataSet)

            correctedPoints?.let { corrected ->
                val correctedEntries = corrected.map { p -> Entry(p.penetration.toFloat(), p.load.toFloat()) }
                val correctedDataSet = LineDataSet(correctedEntries, context.getString(R.string.cbr_corrected_curve)).apply {
                    lineWidth = 2.0f; circleRadius = 3f; setDrawValues(false)
                    color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb())
                    enableDashedLine(10f, 5f, 0f)
                }
                dataSets.add(correctedDataSet)
            }

            chart.data = LineData(dataSets)
            chart.invalidate()
        },
        modifier = modifier
    )
}