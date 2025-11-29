package com.example.soillab.aggquality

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.*
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LAAbrasionScreen(
    viewModel: LAAbrasionViewModel,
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

            // 1. قسم إدخال البيانات والمعلومات
            LAAbrasionDataSection(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                data = uiState.laAbrasionData,
                onDataChange = viewModel::onLaDataChange,
                onCompute = viewModel::calculateLAAbrasion,
                onLoadExample = viewModel::loadExampleData,
                isEnabled = uiState.selectedBorehole == null // 🟢 (إضافة)
            )

            // 2. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.laAbrasionResult == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 3. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.laAbrasionResult != null) {
                uiState.laAbrasionResult?.let { result ->
                    LAAbrasionResultSection(
                        result = result,
                        data = uiState.laAbrasionData,
                        onSpecLimitChange = { viewModel.onLaDataChange(uiState.laAbrasionData.copy(specLimit = it)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // عرض مؤشر التحميل فوق المحتوى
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

// --- قسم إدخال البيانات والمعلومات (مدمج) ---
@Composable
fun LAAbrasionDataSection(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    data: LAAbrasionData,
    onDataChange: (LAAbrasionData) -> Unit,
    onCompute: () -> Unit,
    onLoadExample: () -> Unit,
    isEnabled: Boolean // 🟢 (إضافة)
) {
    Column {
        // قسم معلومات العينة والمشروع
        TestInfoSection(
            info = testInfo,
            onInfoChange = onTestInfoChange,
            isEnabled = isEnabled // 🟢 (تعديل)
        )

        // قسم إعدادات وبيانات اختبار لوس أنجلوس
        DataPanel(title = stringResource(R.string.agg_la_abrasion_title)) {
            // حقل إدخال التدرج المستخدم
            NeuralInput(
                value = data.grading,
                onValueChange = { onDataChange(data.copy(grading = it)) },
                label = stringResource(R.string.agg_la_grading_label),
                keyboardType = KeyboardType.Text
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
        ActionButtons(onCompute = onCompute, onLoadExample = onLoadExample)
    }
}

// --- قسم عرض النتائج ---
@Composable
fun LAAbrasionResultSection(
    result: LAAbrasionResult?,
    data: LAAbrasionData,
    onSpecLimitChange: (String) -> Unit
) {
    result?.let { res ->
        val specLimitValue = data.specLimit.toDoubleOrNull()
        val isPass = specLimitValue != null && result.percentLoss <= specLimitValue

        DataPanel(title = stringResource(R.string.analysis_results)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // حقل إدخال حد المواصفات
                NeuralInput(
                    value = data.specLimit,
                    onValueChange = onSpecLimitChange,
                    label = stringResource(R.string.agg_la_spec_limit_percent),
                    modifier = Modifier.weight(1f)
                )

                // عرض مؤشر النجاح/الرسوب
                if (specLimitValue != null) {
                    val (text, color) = if (isPass) {
                        Pair(stringResource(R.string.pass), Green500)
                    } else {
                        Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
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

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // عرض تفاصيل الأوزان المحسوبة
            ResultDisplay(
                title = stringResource(R.string.agg_initial_weight_g),
                value = data.initialWeight + " g"
            )
            ResultDisplay(
                title = stringResource(R.string.agg_final_weight_g),
                value = data.finalWeight + " g"
            )
            ResultDisplay(
                title = stringResource(R.string.agg_loss_weight_g),
                value = String.format(Locale.US, "%.1f", result.lossWeight) + " g"
            )

            Spacer(modifier = Modifier.height(8.dp))

            // عرض النتيجة الرئيسية (نسبة الفاقد)
            ResultDisplay(
                title = stringResource(R.string.agg_la_abrasion_loss),
                value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}