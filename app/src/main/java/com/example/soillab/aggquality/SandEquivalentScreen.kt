package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.SandEquivalentReading
import com.example.soillab.data.SandEquivalentResult
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

// --- 🟢 (تعديل) الدالة (Signature) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandEquivalentScreen(
    viewModel: SandEquivalentViewModel,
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

            // 2. إدخال حد المواصفات
            DataPanel(title = stringResource(R.string.sand_eq_setup_title)) {
                OutlinedTextField(
                    value = uiState.data.specLimit,
                    onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
                    label = { Text(stringResource(R.string.sand_eq_spec_limit)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. إدخال القراءات
            SandEquivalentReadingsPanel(
                readings = uiState.data.readings,
                onAddReading = viewModel::addReading,
                onRemoveReading = viewModel::removeReading, // تمرير الدالة التي تتوقع Int
                onReadingChange = viewModel::onReadingChange // تمرير الدالة التي تتوقع Int
            )

            // 4. أزرار الإجراءات
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData // 🟢 (تصحيح)
            )

            // 5. رسالة إرشادية
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 6. قسم عرض النتائج
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    SandEquivalentResultPanel(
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
fun SandEquivalentReadingsPanel(
    readings: List<SandEquivalentReading>,
    onAddReading: () -> Unit,
    onRemoveReading: (Int) -> Unit,
    onReadingChange: (Int, String, String) -> Unit
) {
    DataPanel(title = stringResource(R.string.sand_eq_readings_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            readings.forEach { reading ->
                key(reading.id) { // reading.id هو Int
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = reading.clayReading,
                            onValueChange = { onReadingChange(reading.id, it, reading.sandReading) },
                            label = { Text(stringResource(R.string.sand_eq_clay_reading)) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reading.sandReading,
                            onValueChange = { onReadingChange(reading.id, reading.clayReading, it) },
                            label = { Text(stringResource(R.string.sand_eq_sand_reading)) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveReading(reading.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Remove Reading",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onAddReading,
            modifier = Modifier.fillMaxWidth(),
            enabled = readings.size < 3 // الحد الأقصى 3 قراءات
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.sand_eq_add_reading))
        }
    }
}

@Composable
fun SandEquivalentResultPanel(
    result: SandEquivalentResult,
    specLimit: Double?
) {
    val isPass = specLimit != null && result.averageResult >= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error

    DataPanel(title = stringResource(R.string.analysis_results)) {
        // النتيجة الرئيسية
        ResultDisplay(
            title = stringResource(R.string.sand_eq_average_result),
            value = "${String.format(Locale.US, "%.0f", result.averageResult)}%",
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

        // تفاصيل القراءات الفردية
        Text(
            text = stringResource(R.string.sand_eq_individual_results),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        result.individualResults.forEachIndexed { index, individualResult ->
            ResultDisplay(
                title = "Reading ${index + 1}",
                value = "${String.format(Locale.US, "%.0f", individualResult)}%",
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}