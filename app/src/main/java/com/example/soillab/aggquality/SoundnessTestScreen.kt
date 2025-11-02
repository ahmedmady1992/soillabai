package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions // <-- إضافة استيراد
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight // <-- إضافة استيراد
import androidx.compose.ui.text.input.KeyboardType // <-- إضافة استيراد
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.SoundnessData // <-- تحديث
import com.example.soillab.data.SoundnessSolutionType // <-- تحديث
import com.example.soillab.data.SoundnessTestResult // <-- تحديث
import com.example.soillab.data.TestInfo
import com.example.soillab.ui.components.ActionButtons
import com.example.soillab.ui.components.DataPanel
import com.example.soillab.ui.components.InfoPanel
import com.example.soillab.ui.components.ResultDisplay
import com.example.soillab.ui.components.TestInfoSection
import com.example.soillab.ui.theme.Green500
import java.util.Locale

// --- شاشة اختبار أصالة الركام الرئيسية ---
@Composable
fun SoundnessTestScreen(
    viewModel: SoundnessViewModel, // <-- تحديث: استخدام ViewModel الصحيح
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // تحميل التقرير عند فتح الشاشة
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
        ) {

            // 1. قسم إدخال البيانات والمعلومات
            SoundnessDataSection(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                data = uiState.data, // <-- تحديث: استخدام 'data' من UiState
                onDataChange = viewModel::onSolutionChange, // <-- تحديث: تمرير الدالة الصحيحة
                onFractionDataChange = viewModel::onFractionDataChange, // <-- إضافة: تمرير دالة تحديث الأجزاء
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
                // <-- (إصلاح) تم حذف onSave = viewModel::saveReport
            )

            // 2. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 3. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    SoundnessResultSection(
                        result = result,
                        data = uiState.data, // <-- تحديث: استخدام 'data'
                        onSpecLimitChange = viewModel::onSpecLimitChange // <-- تحديث: تمرير الدالة الصحيحة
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

// --- قسم إدخال البيانات والمعلومات ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessDataSection(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    data: SoundnessData, // <-- تحديث: استخدام SoundnessData
    onDataChange: (SoundnessSolutionType) -> Unit, // <-- تحديث: الدالة الآن لتغيير المحلول
    onFractionDataChange: (Int, String, String) -> Unit, // <-- إضافة: دالة لتحديث بيانات الأجزاء
    onCompute: () -> Unit,
    onLoadExample: () -> Unit
    // <-- (إصلاح) تم حذف onSave: () -> Unit
) {
    var solutionMenuExpanded by remember { mutableStateOf(false) }

    Column {
        // قسم معلومات العينة والمشروع
        TestInfoSection(testInfo, onTestInfoChange)

        // قسم إعدادات وبيانات اختبار الأصالة
        DataPanel(title = stringResource(R.string.soundness_data_title)) { // <-- استخدام R.string

            // القائمة المنسدلة لاختيار نوع المحلول
            ExposedDropdownMenuBox(
                expanded = solutionMenuExpanded,
                onExpandedChange = { solutionMenuExpanded = !solutionMenuExpanded },
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = stringResource(id = data.solutionType.displayResId),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.soundness_solution_type)) }, // <-- استخدام R.string
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = solutionMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                )
                ExposedDropdownMenu(
                    expanded = solutionMenuExpanded,
                    onDismissRequest = { solutionMenuExpanded = false }
                ) {
                    // --- تحديث: استخدام SoundnessSolutionType.entries ---
                    SoundnessSolutionType.entries.forEach { type ->
                        val displayText = stringResource(id = type.displayResId)
                        DropdownMenuItem(
                            text = { Text(displayText) },
                            onClick = {
                                onDataChange(type) // <-- تحديث: استدعاء الدالة الجديدة
                                solutionMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // --- تحديث: عرض حقول الإدخال لكل جزء (Fraction) ---
            data.fractions.forEachIndexed { index, fraction ->
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = stringResource(R.string.soundness_fraction_label, fraction.sieveSize), // "الجزء (المنخل): ${fraction.sieveSize}"
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fraction.initialWeight,
                            onValueChange = { newValue ->
                                onFractionDataChange(index, newValue, fraction.finalWeight)
                            },
                            label = { Text(stringResource(R.string.agg_initial_weight_g)) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal) // <-- إضافة
                        )
                        OutlinedTextField(
                            value = fraction.finalWeight,
                            onValueChange = { newValue ->
                                onFractionDataChange(index, fraction.initialWeight, newValue)
                            },
                            label = { Text(stringResource(R.string.agg_final_weight_g)) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal) // <-- إضافة
                        )
                    }
                }
            }
        }

        // أزرار الإجراءات (حساب وتحميل مثال)
        ActionButtons(
            onCompute = onCompute,
            onLoadExample = onLoadExample
            // <-- (إصلاح) تم حذف onSave = onSave
        )
    }
}

// --- قسم عرض النتائج ---
@Composable
fun SoundnessResultSection(
    result: SoundnessTestResult?, // <-- تحديث: استخدام SoundnessTestResult
    data: SoundnessData, // <-- تحديث: استخدام SoundnessData
    onSpecLimitChange: (String) -> Unit
) {
    result?.let {
        DataPanel(title = stringResource(R.string.analysis_results)) {
            val specLimitValue = data.specLimit.toDoubleOrNull()
            // --- تحديث: استخدام weightedAverageLoss ---
            val isPass = specLimitValue != null && result.weightedAverageLoss <= specLimitValue

            // صف لعرض/إدخال حد المواصفات ومؤشر النجاح/الرسوب
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // حقل إدخال حد المواصفات
                OutlinedTextField(
                    value = data.specLimit,
                    onValueChange = onSpecLimitChange,
                    label = { Text(stringResource(R.string.soundness_spec_limit_percent)) }, // <-- استخدام R.string
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal) // <-- إضافة
                )
                // عرض مؤشر النجاح/الرسوب إذا كان حد المواصفات مدخلاً
                if (specLimitValue != null) {
                    val (text, color) = if (isPass) {
                        Pair(stringResource(R.string.pass), Green500)
                    } else {
                        Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
                    }
                    Text(
                        text = text,
                        color = MaterialTheme.colorScheme.onError,
                        fontWeight = FontWeight.Bold, // <-- إضافة
                        modifier = Modifier
                            .background(color, MaterialTheme.shapes.medium)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // عرض النتيجة الرئيسية (نسبة الفاقد الوزني المتوسط)
            ResultDisplay(
                title = stringResource(R.string.soundness_percent_loss), // <-- استخدام R.string
                // --- تحديث: استخدام weightedAverageLoss ---
                value = "${String.format(Locale.US, "%.1f", result.weightedAverageLoss)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error
            )

            // (اختياري) يمكنك إضافة عرض للفاقد في كل جزء (result.individualLosses) إذا أردت
        }
    }
}

