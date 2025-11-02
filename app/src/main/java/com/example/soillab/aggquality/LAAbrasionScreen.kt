package com.example.soillab.aggquality // تم تغيير اسم الحزمة ليعكس المحتوى

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext // <-- استيراد LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

// --- شاشة اختبار لوس أنجلوس الرئيسية (تصميم مدمج) ---
@Composable
fun LAAbrasionScreen(
    viewModel: LAAbrasionViewModel, // ViewModel الخاص بهذه الشاشة
    reportIdToLoad: String?,        // معرف التقرير لتحميله (إن وجد)
    onNavigateBack: () -> Unit     // دالة الرجوع (لم تعد مستخدمة هنا)
) {
    val uiState by viewModel.uiState.collectAsState() // مراقبة حالة الواجهة
    // --- (تصحيح) إزالة context غير المستخدم من هنا ---
    // val context = LocalContext.current
    // --- نهاية التصحيح ---

    // تحميل التقرير عند فتح الشاشة
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    // بناء الواجهة
    Box(modifier = Modifier.fillMaxSize()) { // Box للسماح بوضع مؤشر التحميل
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
        ) {
            // --- تم حذف TabRow ومنطق التبويبات ---

            // 1. قسم إدخال البيانات والمعلومات
            LAAbrasionDataSection(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                data = uiState.laAbrasionData,
                onDataChange = viewModel::onLaDataChange,
                onCompute = viewModel::calculateLAAbrasion, // زر الحساب الآن هنا
                // --- (تصحيح جذري) إزالة context من الاستدعاء ---
                onLoadExample = viewModel::loadExampleData // تمرير مرجع الدالة مباشرة
                // --- نهاية التصحيح ---
            )

            // 2. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.laAbrasionResult == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general)) // نص إرشادي عام
            }

            // 3. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.laAbrasionResult != null) {
                uiState.laAbrasionResult?.let { result -> // التحقق من وجود نتيجة
                    LAAbrasionResultSection( // عرض قسم النتائج
                        result = result,
                        data = uiState.laAbrasionData, // تمرير بيانات الإدخال لعرض حد المواصفات
                        onSpecLimitChange = { viewModel.onLaDataChange(uiState.laAbrasionData.copy(specLimit = it)) } // دالة تحديث حد المواصفات
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp)) // مسافة إضافية في الأسفل
        }

        // عرض مؤشر التحميل فوق المحتوى
        AnimatedVisibility(
            visible = uiState.isLoading,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center) // وضعه في المنتصف
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- قسم إدخال البيانات والمعلومات (مدمج) ---
@Composable
fun LAAbrasionDataSection( // تم تغيير الاسم من Tab إلى Section
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    data: LAAbrasionData,
    onDataChange: (LAAbrasionData) -> Unit,
    onCompute: () -> Unit,
    onLoadExample: () -> Unit // <-- تم تعديل الدالة لعدم استقبال context
) {
    // --- (تصحيح) إزالة context غير المستخدم ---
    // val context = LocalContext.current
    // --- نهاية التصحيح ---

    Column {
        // قسم معلومات العينة والمشروع
        TestInfoSection(testInfo, onTestInfoChange)

        // قسم إعدادات وبيانات اختبار لوس أنجلوس
        DataPanel(title = stringResource(R.string.agg_la_abrasion_title)) { // استخدام العنوان الرئيسي للاختبار
            // حقل إدخال التدرج المستخدم
            NeuralInput(
                value = data.grading,
                onValueChange = { onDataChange(data.copy(grading = it)) },
                label = stringResource(R.string.agg_la_grading_label),
                keyboardType = KeyboardType.Text // لوحة مفاتيح نصية للتدرج (A, B, C, D)
            )
            // حقل إدخال الوزن الأولي للعينة
            NeuralInput(
                value = data.initialWeight,
                onValueChange = { onDataChange(data.copy(initialWeight = it)) },
                label = stringResource(R.string.agg_initial_weight_g)
            )
            // حقل إدخال الوزن النهائي للعينة (بعد الاختبار)
            NeuralInput(
                value = data.finalWeight,
                onValueChange = { onDataChange(data.copy(finalWeight = it)) },
                label = stringResource(R.string.agg_final_weight_g)
            )
        }
        // أزرار الإجراءات (حساب وتحميل مثال)
        // --- (تصحيح) استدعاء onLoadExample بدون تمرير context ---
        ActionButtons(onCompute = onCompute, onLoadExample = onLoadExample)
        // --- نهاية التصحيح ---
    }
}

// --- قسم عرض النتائج ---
@Composable
fun LAAbrasionResultSection( // تم تغيير الاسم من Tab إلى Section
    result: LAAbrasionResult?, // النتيجة المحسوبة (nullable للتعامل مع AnimatedVisibility)
    data: LAAbrasionData,      // بيانات الإدخال (لعرض حد المواصفات والتدرج)
    onSpecLimitChange: (String) -> Unit // دالة تحديث حد المواصفات
) {
    // التأكد مرة أخرى من أن النتيجة ليست فارغة
    result?.let {
        // قسم عرض النتائج
        DataPanel(title = stringResource(R.string.analysis_results)) {
            // حساب حالة النجاح/الرسوب
            val specLimitValue = data.specLimit.toDoubleOrNull()
            val isPass = specLimitValue != null && result.percentLoss <= specLimitValue

            // صف لعرض/إدخال حد المواصفات ومؤشر النجاح/الرسوب
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // حقل إدخال حد المواصفات
                NeuralInput(
                    value = data.specLimit,
                    onValueChange = onSpecLimitChange,
                    label = stringResource(R.string.agg_la_spec_limit_percent),
                    modifier = Modifier.weight(1f) // يأخذ جزءًا من المساحة
                )
                // عرض مؤشر النجاح/الرسوب إذا كان حد المواصفات مدخلاً
                if (specLimitValue != null) {
                    val (text, color) = if (isPass) { // تحديد النص واللون
                        Pair(stringResource(R.string.pass), Green500)
                    } else {
                        Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
                    }
                    // عرض النص (PASS/FAIL) بخلفية ملونة
                    Text(
                        text = text,
                        color = Color.White, // نص أبيض
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(color, MaterialTheme.shapes.medium) // خلفية ملونة بزوايا دائرية
                            .padding(horizontal = 16.dp, vertical = 8.dp) // هوامش داخلية
                    )
                }
            }

            // فاصل
            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // عرض تفاصيل الأوزان المحسوبة
            ResultDisplay(
                title = stringResource(R.string.agg_initial_weight_g), // الوزن الأولي
                value = data.initialWeight + " g" // القيمة + الوحدة
            )
            ResultDisplay(
                title = stringResource(R.string.agg_final_weight_g), // الوزن النهائي
                value = data.finalWeight + " g"
            )
            ResultDisplay(
                title = stringResource(R.string.agg_loss_weight_g), // الوزن المفقود
                value = String.format(Locale.US, "%.1f", result.lossWeight) + " g" // تنسيق القيمة
            )

            Spacer(modifier = Modifier.height(8.dp)) // مسافة

            // عرض النتيجة الرئيسية (نسبة الفاقد) بشكل مميز وملون
            ResultDisplay(
                title = stringResource(R.string.agg_la_abrasion_loss), // عنوان النتيجة
                value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%", // تنسيق النسبة
                isPrimary = true, // تمييز النتيجة
                // تلوين النتيجة بناءً على النجاح/الرسوب أو اللون الأولي إذا لم يتم إدخال حد
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}

