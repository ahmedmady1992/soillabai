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
// --- (تأكد من عمل import لـ ClayLumpsResult من ملف DataModels.kt) ---
import com.example.soillab.data.ClayLumpsResult
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

@Composable
fun ClayLumpsScreen(
    viewModel: ClayLumpsViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. معلومات العينة والمشروع
            TestInfoSection(uiState.testInfo, viewModel::onTestInfoChange)

            // 2. إدخال بيانات الاختبار
            DataPanel(title = stringResource(R.string.clay_lumps_data_title)) {
                OutlinedTextField(
                    value = uiState.data.initialWeight,
                    onValueChange = { viewModel.onDataChange(uiState.data.copy(initialWeight = it)) },
                    label = { Text(stringResource(R.string.clay_lumps_initial_weight)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.data.finalWeight,
                    onValueChange = { viewModel.onDataChange(uiState.data.copy(finalWeight = it)) },
                    label = { Text(stringResource(R.string.clay_lumps_final_weight)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.data.specLimit,
                    onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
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

            // 5. قسم عرض النتائج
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
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error

    DataPanel(title = stringResource(R.string.analysis_results)) {
        // النتيجة الرئيسية
        ResultDisplay(
            title = stringResource(R.string.clay_lumps_percent_loss),
            value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
            isPrimary = true,
            valueColor = resultColor
        )

        // عرض حالة النجاح/الرسوب
        if (specLimit != null) {
            val (text, color) = if (isPass) {
                Pair(stringResource(R.string.pass), Green500)
            } else {
                Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
            }
            Text(
                text = text,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }

        Divider(modifier = Modifier.padding(vertical = 12.dp))

        // تفاصيل الأوزان
        // --- (هذا هو السطر الذي تم تصحيحه) ---
        ResultDisplay(
            title = stringResource(R.string.clay_lumps_weight_loss),
            value = "${String.format(Locale.US, "%.1f", result.weightLoss)} g", // تم تغيير lossWeight إلى weightLoss
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

