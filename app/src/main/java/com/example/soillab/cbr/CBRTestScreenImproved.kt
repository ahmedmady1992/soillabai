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

// --- شاشة اختبار CBR الرئيسية (تصميم مدمج) ---
@Composable
fun CBRTestScreenImproved(
    viewModel: CBRViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit // تمت الإزالة
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    // --- تم إزالة selectedTabIndex و tabs ---

    // تحميل التقرير عند فتح الشاشة
    LaunchedEffect(reportIdToLoad) { viewModel.loadReportForEditing(reportIdToLoad) }

    // عرض القيمة المميزة من الرسم البياني في Snackbar (يتم التعامل معه مركزيًا الآن)
    // LaunchedEffect(uiState.highlightedValue) {
    //     uiState.highlightedValue?.let { message ->
    //         //snackbarHostState.showSnackbar(message)
    //         // viewModel.clearHighlightedValue() // Add function in VM to clear after showing
    //     }
    // }

    // بناء الواجهة
    Box(modifier = Modifier.fillMaxSize()) { // استخدام Box لوضع مؤشر التحميل
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
        ) {
            // --- تم إزالة TabRow ---

            // 1. قسم معلومات العينة والمشروع
            TestInfoSection(uiState.parameters.testInfo) { newInfo ->
                viewModel.onParamsChange(uiState.parameters.copy(testInfo = newInfo))
            }

            // 2. قسم إعدادات الاختبار وإدخال النقاط
            InputAndParametersSection(viewModel, uiState)

            // 3. قائمة نقاط البيانات المضافة
            DataPointsList(uiState.points, viewModel::removePoint)

            // 4. أزرار الإجراءات (حساب، تحميل مثال)
            ActionButtons(onCompute = viewModel::computeCBR, onLoadExample = { viewModel.loadExampleData(context) })

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_cbr))
            }

            // 6. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    // تنظيم النتائج عمودياً
                    Column {
                        // أ. الرسم البياني (يمكن وضعه هنا أو بعد النتائج الرقمية)
                        CbrChart(
                            points = uiState.points,
                            correctedPoints = uiState.correctedPoints,
                            onValueSelected = viewModel::onChartValueSelected, // تمرير الدالة لمعالجة التحديد
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .padding(vertical = 16.dp) // إضافة هوامش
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

            Spacer(Modifier.height(32.dp)) // مسافة إضافية في الأسفل
        }

        // مؤشر التحميل (يظهر فوق المحتوى)
        AnimatedVisibility(
            visible = uiState.isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center) // توسيط
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}


// --- قسم إعدادات الاختبار وإدخال النقاط ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputAndParametersSection(viewModel: CBRViewModel, uiState: CBRUiState) {
    var purposeMenuExpanded by remember { mutableStateOf(false) } // حالة قائمة غرض الاختبار

    // حاوية لتنظيم المدخلات
    DataPanel(stringResource(R.string.cbr_input_parameters)) {
        // --- حقول إعدادات الاختبار ---
        // القائمة المنسدلة لاختيار غرض الاختبار
        ExposedDropdownMenuBox(
            expanded = purposeMenuExpanded,
            onExpandedChange = { purposeMenuExpanded = !purposeMenuExpanded },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = stringResource(id = uiState.parameters.testPurpose.displayNameResId), // عرض اسم الغرض الحالي
                onValueChange = {}, // للقراءة فقط
                readOnly = true,
                label = { Text(stringResource(R.string.test_purpose_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purposeMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(), // ربط القائمة بالحقل
                colors = OutlinedTextFieldDefaults.colors( // ألوان الحقل
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            // القائمة المنسدلة نفسها
            ExposedDropdownMenu(
                expanded = purposeMenuExpanded,
                onDismissRequest = { purposeMenuExpanded = false } // إغلاق القائمة عند الضغط خارجها
            ) {
                // عرض خيارات غرض الاختبار
                TestPurpose.values().forEach { purpose ->
                    DropdownMenuItem(
                        text = { Text(stringResource(purpose.displayNameResId)) },
                        onClick = {
                            viewModel.onTestPurposeChange(purpose) // استدعاء ViewModel لتحديث الغرض
                            purposeMenuExpanded = false // إغلاق القائمة
                        }
                    )
                }
            }
        }

        // حقل إدخال معامل حلقة التحميل
        NeuralInput(
            value = uiState.parameters.provingRingFactor,
            onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(provingRingFactor = it)) },
            label = stringResource(R.string.proving_ring_factor),
            modifier = Modifier.fillMaxWidth()
        )
        // صف لحقول الرطوبة والكثافة
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(uiState.parameters.moistureContent, { viewModel.onParamsChange(uiState.parameters.copy(moistureContent = it)) }, stringResource(R.string.moisture_percent), Modifier.weight(1f))
            NeuralInput(uiState.parameters.dryDensity, { viewModel.onParamsChange(uiState.parameters.copy(dryDensity = it)) }, stringResource(R.string.dry_density), Modifier.weight(1f))
        }
        // صف لحقول الحمل الإضافي ومدة الغمر
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(uiState.parameters.surchargeWeight, { viewModel.onParamsChange(uiState.parameters.copy(surchargeWeight = it)) }, stringResource(R.string.surcharge_kg), Modifier.weight(1f))
            NeuralInput(uiState.parameters.soakingTime, { viewModel.onParamsChange(uiState.parameters.copy(soakingTime = it)) }, stringResource(R.string.soaking_days), Modifier.weight(1f))
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp)) // فاصل قبل إدخال النقاط

        // --- حقول إدخال نقاط البيانات ---
        // صف لإدخال الاختراق والقراءة وزر الإضافة
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeuralInput(uiState.penetrationInput, viewModel::onPenetrationChange, stringResource(R.string.penetration_mm), Modifier.weight(1f))
            NeuralInput(uiState.dialReadingInput, viewModel::onDialReadingChange, stringResource(R.string.dial_reading), Modifier.weight(1f))
            // زر إضافة النقطة الحالية للقائمة
            Button(onClick = viewModel::addPoint, modifier = Modifier.padding(top = 20.dp)) {
                Icon(Icons.Default.Add, stringResource(R.string.add_point))
            }
        }
    }
}


// --- قائمة نقاط البيانات المضافة ---
@Composable
fun DataPointsList(points: List<CBRDataPoint>, onRemove: (CBRDataPoint) -> Unit) {
    // عرض القائمة فقط إذا لم تكن فارغة
    AnimatedVisibility(visible = points.isNotEmpty()) {
        DataPanel(stringResource(R.string.data_points)) {
            Column {
                // عرض كل نقطة في صف مع زر حذف
                points.forEach { point ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // عرض قيمة الاختراق والحمل المنسقة
                        Text(
                            text = stringResource(R.string.data_point_display, point.penetration, point.load),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        // زر حذف النقطة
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
    val requiredCbrValue = requiredCbr.toDoubleOrNull() // تحويل CBR المطلوب إلى رقم
    // تحديد حالة النجاح/الرسوب بناءً على CBR المطلوب
    val isPass = requiredCbrValue != null && result.finalCbrValue >= requiredCbrValue
    val passText = stringResource(R.string.pass) // نص "ناجح"
    val failText = stringResource(R.string.fail) // نص "راسب"
    val passColor = Green500 // اللون الأخضر للنجاح
    val failColor = MaterialTheme.colorScheme.error // اللون الأحمر للرسوب

    // حاوية لعرض النتائج
    DataPanel(stringResource(R.string.cbr_analysis_results)) {
        // صف لإدخال CBR المطلوب وعرض حالة النجاح/الرسوب
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // حقل إدخال CBR المطلوب
            NeuralInput(
                value = requiredCbr,
                onValueChange = onRequiredCbrChange,
                label = stringResource(R.string.required_cbr),
                modifier = Modifier.weight(1f)
            )
            // عرض "ناجح" أو "راسب" إذا تم إدخال CBR المطلوب
            if (requiredCbrValue != null) {
                val (text, color) = if (isPass) {
                    passText to passColor
                } else {
                    failText to failColor
                }
                Text(
                    text = text,
                    color = Color.White, // لون النص أبيض
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(color, MaterialTheme.shapes.medium) // خلفية ملونة
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp)) // مسافة

        // عرض قيمة CBR النهائية (معلومات إضافية عند الضغط)
        ResultDisplayWithInfo(
            title = stringResource(R.string.final_cbr_value),
            value = "${String.format(Locale.US, "%.1f", result.finalCbrValue)} %%", // تنسيق القيمة
            infoTitleResId = R.string.info_final_cbr_title, // عنوان المعلومات الإضافية
            infoContentResId = R.string.info_final_cbr_content, // نص المعلومات الإضافية
            isPrimary = true, // تمييز النتيجة
            valueColor = MaterialTheme.colorScheme.primary // لون القيمة
        )

        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp)) // فاصل

        // عرض رسالة الحساب (نجاح أو تحذير 5 مم)
        Text(
            text = stringResource(result.messageResId),
            // تلوين التحذير باللون الأصفر
            color = if (result.messageResId == R.string.cbr_calc_warning_5mm) Yellow500 else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp)) // مسافة

        // عرض تفاصيل الحسابات
        ResultDisplay(stringResource(R.string.cbr_at_2_5), "${String.format(Locale.US, "%.1f", result.cbrAt2_5)} %%")
        ResultDisplay(stringResource(R.string.cbr_at_5_0), "${String.format(Locale.US, "%.1f", result.cbrAt5_0)} %%")
        ResultDisplay(stringResource(R.string.load_at_2_5), "${String.format(Locale.US, "%.3f", result.loadAt2_5)} kN")
        ResultDisplay(stringResource(R.string.load_at_5_0), "${String.format(Locale.US, "%.3f", result.loadAt5_0)} kN")
        // عرض حالة تصحيح المنحنى (معلومات إضافية)
        ResultDisplayWithInfo(
            title = stringResource(R.string.curve_corrected),
            value = if (result.isCorrected) stringResource(R.string.yes) else stringResource(R.string.no),
            infoTitleResId = R.string.info_corrected_title,
            infoContentResId = R.string.info_corrected_content,
            // تلوين "نعم" باللون الأصفر للفت الانتباه
            valueColor = if(result.isCorrected) Yellow500 else MaterialTheme.colorScheme.onBackground
        )
    }
}

// --- قسم عرض الخصائص الهندسية المقدرة والرؤى التحليلية ---
@Composable
fun EngineeringPropertiesPanel(insights: CBRInsights, result: CBRCalculationResult) {
    // حاوية لعرض الرؤى
    DataPanel(stringResource(R.string.cbr_engineering_properties)) {
        // تحديد لون تقييم الجودة
        val ratingColor = try { Color(android.graphics.Color.parseColor(insights.ratingColorHex)) } catch (e: Exception) { MaterialTheme.colorScheme.primary }

        // صف لعرض تقييم الجودة كنص ملون
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.soil_quality_rating), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.weight(1f)) // لدفع النص الملون لليمين
            Text(
                text = stringResource(insights.qualityRatingResId), // نص التقييم (ممتاز، جيد، إلخ)
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black, // نص أسود على خلفية ملونة
                modifier = Modifier
                    .background(ratingColor, MaterialTheme.shapes.medium) // خلفية ملونة
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp)) // فاصل

        // عرض معامل المرونة المقدر (معلومات إضافية)
        ResultDisplayWithInfo(
            title = stringResource(R.string.est_resilient_modulus),
            value = insights.estimatedResilientModulus, // قيمة Mr كنص (نطاق)
            infoTitleResId = R.string.info_mr_title,
            infoContentResId = R.string.info_mr_content
        )
        // عرض مقاومة القص المقدرة (إذا كانت قابلة للتطبيق)
        if (insights.estimatedShearStrength != "0 - 0 kPa") { // تحقق مما إذا كانت القيمة غير صفرية
            ResultDisplayWithInfo(
                title = stringResource(R.string.est_shear_strength),
                value = insights.estimatedShearStrength, // قيمة Su كنص (نطاق)
                infoTitleResId = R.string.info_su_title,
                infoContentResId = R.string.info_su_content
            )
        }
        // عرض معامل رد فعل التربة المقدر (إذا تم حسابه)
        result.predictedKValue?.let { kValue ->
            ResultDisplayWithInfo(
                title = stringResource(R.string.est_subgrade_modulus),
                value = "${String.format(Locale.US, "%.0f", kValue)} MN/m³", // قيمة k منسقة
                infoTitleResId = R.string.info_k_title,
                infoContentResId = R.string.info_k_content
            )
        }

        Divider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp)) // فاصل

        // عرض تفسير شكل المنحنى والتوصية الأولية باستخدام بطاقات الرؤى
        InsightCard(icon = Icons.Default.Analytics, title = stringResource(R.string.curve_interpretation), content = stringResource(insights.curveInterpretationResId))
        InsightCard(icon = Icons.Default.Checklist, title = stringResource(R.string.primary_recommendation), content = stringResource(insights.primaryRecommendationResId))
    }
}


// --- الرسم البياني لاختبار CBR ---
@Composable
fun CbrChart(
    points: List<CBRDataPoint>, // النقاط الأصلية
    correctedPoints: List<CBRDataPoint>?, // النقاط المصححة (إن وجدت)
    onValueSelected: (Entry?) -> Unit, // دالة لمعالجة تحديد نقطة على الرسم
    modifier: Modifier = Modifier // للسماح بتمرير معدّلات خارجية (مثل الارتفاع والعرض)
) {
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val context = LocalContext.current // للوصول إلى النصوص

    // استخدام AndroidView لتضمين الرسم البياني
    AndroidView(
        factory = { context ->
            // إعداد الرسم البياني عند إنشائه لأول مرة
            LineChart(context).apply {
                description.text = context.getString(R.string.cbr_chart_title) // عنوان الرسم البياني
                description.textColor = onSurfaceVariantColor.toArgb()
                axisRight.isEnabled = false // تعطيل المحور الأيمن
                legend.textColor = onSurfaceVariantColor.toArgb() // لون مفتاح الرسم
                setBackgroundColor(Color.Transparent.toArgb()) // خلفية شفافة
                setNoDataText(context.getString(R.string.no_data_cbr_chart)) // نص عند عدم وجود بيانات
                setNoDataTextColor(onSurfaceVariantColor.toArgb())

                // تعيين مستمع لتحديد النقاط
                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry?, h: Highlight?) { onValueSelected(e) } // استدعاء دالة ViewModel عند التحديد
                    override fun onNothingSelected() { onValueSelected(null) } // استدعاء دالة ViewModel عند إلغاء التحديد
                })

                // إعداد المحور الصادي الأيسر (الحمل)
                axisLeft.apply {
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb() // لون خطوط الشبكة
                    axisLineColor = onSurfaceVariantColor.toArgb() // لون خط المحور
                    axisMinimum = 0f // يبدأ المحور من الصفر
                }
                // إعداد المحور السيني (الاختراق)
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM // المحور في الأسفل
                    textColor = onSurfaceVariantColor.toArgb()
                    gridColor = onSurfaceVariantColor.copy(alpha = 0.2f).toArgb()
                    axisLineColor = onSurfaceVariantColor.toArgb()
                    granularity = 1f // خطوة المحور (اختياري)
                    axisMinimum = 0f // يبدأ المحور من الصفر
                    // إضافة خطوط حدود رأسية عند 2.5 مم و 5.0 مم
                    val ll25 = LimitLine(2.5f, "2.5 مم").apply {
                        lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f) // خط متقطع أصفر
                        textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP // تسمية الخط
                    }
                    val ll50 = LimitLine(5.0f, "5.0 مم").apply {
                        lineColor = Yellow500.toArgb(); lineWidth = 1.5f; enableDashedLine(10f, 10f, 0f)
                        textColor = Yellow500.toArgb(); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                    }
                    removeAllLimitLines() // مسح الخطوط القديمة أولاً
                    addLimitLine(ll25); addLimitLine(ll50) // إضافة الخطوط الجديدة
                }
            }
        },
        update = { chart -> // تحديث بيانات الرسم البياني
            // تحويل النقاط الأصلية إلى كائنات Entry
            val originalEntries = points.map { Entry(it.penetration.toFloat(), it.load.toFloat()) }
            // إعداد مجموعة بيانات المنحنى الأصلي
            val originalDataSet = LineDataSet(originalEntries, context.getString(R.string.cbr_original_curve)).apply {
                lineWidth = 2f; circleRadius = 4f; setDrawValues(false) // إعدادات المظهر
                color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb()) // الألوان
            }

            // قائمة مجموعات البيانات (تبدأ بالمنحنى الأصلي)
            val dataSets = mutableListOf<ILineDataSet>(originalDataSet)

            // إضافة المنحنى المصحح إذا كان متاحًا
            correctedPoints?.let { corrected ->
                // تحويل النقاط المصححة إلى كائنات Entry
                val correctedEntries = corrected.map { p -> Entry(p.penetration.toFloat(), p.load.toFloat()) }
                // إعداد مجموعة بيانات المنحنى المصحح
                val correctedDataSet = LineDataSet(correctedEntries, context.getString(R.string.cbr_corrected_curve)).apply {
                    lineWidth = 2.0f; circleRadius = 3f; setDrawValues(false)
                    color = primaryColor.toArgb(); setCircleColor(primaryColor.toArgb()) // نفس اللون الأساسي
                    enableDashedLine(10f, 5f, 0f) // خط متقطع للتمييز
                }
                dataSets.add(correctedDataSet) // إضافة المنحنى المصحح للقائمة
            }

            // تعيين البيانات للرسم البياني وتحديثه
            chart.data = LineData(dataSets)
            chart.invalidate() // إعادة رسم الرسم البياني
        },
        modifier = modifier // تطبيق المعدّلات الخارجية (مثل الارتفاع والعرض)
    )
}

// --- إضافة موارد نصية جديدة ---
// strings.xml
/*
<string name="cbr_chart_title">CBR Load-Penetration Curve</string>
<string name="no_data_cbr_chart">Enter data points to see the curve.</string>
<string name="cbr_original_curve">Original Curve</string>
<string name="cbr_corrected_curve">Corrected Curve</string>
<string name="info_awaiting_data_general">Enter data and compute to see results, or load an example.</string>
*/

// strings-ar.xml
/*
<string name="cbr_chart_title">منحنى الحمل-الاختراق لاختبار CBR</string>
<string name="no_data_cbr_chart">أدخل نقاط البيانات لرؤية المنحنى.</string>
<string name="cbr_original_curve">المنحنى الأصلي</string>
<string name="cbr_corrected_curve">المنحنى المصحح</string>
<string name="info_awaiting_data_general">أدخل البيانات واضغط حساب لرؤية النتائج، أو قم بتحميل مثال.</string>
*/
