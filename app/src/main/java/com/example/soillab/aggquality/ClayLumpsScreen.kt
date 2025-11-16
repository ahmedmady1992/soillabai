package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.ClayLumpsResult
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayLumpsScreen(
    viewModel: ClayLumpsViewModel,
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

    // تحميل التقرير (إن وُجد)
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

            // 2. إدخال بيانات الاختبار
            DataPanel(title = stringResource(R.string.clay_lumps_data_title)) {
                OutlinedTextField(
                    value = uiState.data.initialWeight,
                    onValueChange = {
                        viewModel.onDataChange(uiState.data.copy(initialWeight = it))
                    },
                    label = { Text(stringResource(R.string.clay_lumps_initial_weight)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.data.finalWeight,
                    onValueChange = {
                        viewModel.onDataChange(uiState.data.copy(finalWeight = it))
                    },
                    label = { Text(stringResource(R.string.clay_lumps_final_weight)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.data.specLimit,
                    onValueChange = {
                        viewModel.onDataChange(uiState.data.copy(specLimit = it))
                    },
                    label = { Text(stringResource(R.string.clay_lumps_spec_limit)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. أزرار الإجراءات
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
            )

            // 4. رسالة إرشادية
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 5. عرض النتائج
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    ClayLumpsResultPanel(
                        result = result,
                        specLimit = uiState.data.specLimit.toDoubleOrNull()
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        // مؤشر التحميل
        AnimatedVisibility(
            visible = uiState.isLoading,
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ClayLumpsResultPanel(
    result: ClayLumpsResult,
    specLimit: Double?
) {
    val isPass = specLimit != null && result.percentLoss <= specLimit
    val resultColor = when {
        specLimit == null -> MaterialTheme.colorScheme.primary
        isPass -> Green500
        else -> MaterialTheme.colorScheme.error
    }

    DataPanel(title = stringResource(R.string.analysis_results)) {
        // النتيجة الرئيسية
        ResultDisplay(
            title = stringResource(R.string.clay_lumps_percent_loss),
            value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
            isPrimary = true,
            valueColor = resultColor
        )

        // حالة النجاح/الرسوب
        if (specLimit != null) {
            val (statusText, statusColor) = if (isPass) {
                stringResource(R.string.pass) to Green500
            } else {
                stringResource(R.string.fail) to MaterialTheme.colorScheme.error
            }

            Text(
                text = statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }

        Divider(modifier = Modifier.padding(vertical = 12.dp))

        // تفاصيل الأوزان
        ResultDisplay(
            title = stringResource(R.string.clay_lumps_weight_loss),
            value = "${String.format(Locale.US, "%.1f", result.weightLoss)} g",
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}