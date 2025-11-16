package com.example.soillab.fielddensity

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.proctor.ProctorReport
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

// --- شاشة المخروط الرملي الرئيسية (تصميم مدمج) ---
// 🟢 (تعديل) الدالة (Signature)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeScreen(
    viewModel: SandConeViewModel, // ViewModel الخاص بالشاشة
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,      // معرف التقرير المراد تحميله (إن وجد)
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

    // تحميل التقرير عند فتح الشاشة لأول مرة أو عند تغيير معرف التقرير
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad) // 🟢 (تعديل)
    }

    // بناء الواجهة
    Box(modifier = Modifier.fillMaxSize()) {  // استخدام Box لوضع مؤشر التحميل في المنتصف
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background) // لون الخلفية
                .padding(horizontal = 16.dp) // هوامش أفقية
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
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
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null // تعطيل إذا تم الربط
            )

            // 2. قسم بيانات معايرة الرمل والمخروط
            SandConeCalibrationPanel(
                data = uiState.calibrationData,
                onDataChange = viewModel::onCalibrationDataChange // تمرير دالة التحديث
            )

            // 3. قسم بيانات الاختبار الميداني واختيار بروكتور المرجعي
            SandConeFieldTestPanel(
                data = uiState.fieldTestData,
                onDataChange = viewModel::onFieldDataChange, // تمرير دالة التحديث
                proctorReports = uiState.availableProctorReports, // قائمة تقارير بروكتور
                selectedReport = uiState.selectedProctorReport, // التقرير المحدد
                onReportSelected = viewModel::onProctorReportSelected, // دالة عند اختيار تقرير
                manualMdd = uiState.manualMdd,
                onManualMddChange = viewModel::onManualMddChange,
                requiredCompaction = uiState.fieldTestData.requiredCompaction,
                onRequiredCompactionChange = { newValue ->
                    viewModel.onFieldDataChange(uiState.fieldTestData.copy(requiredCompaction = newValue))
                }
            )

            // 4. أزرار الإجراءات (حساب / تحميل مثال)
            ActionButtons(
                onCompute = viewModel::calculate, // استدعاء دالة الحساب
                onLoadExample = viewModel::loadExampleData // 🟢 (تصحيح) إزالة context
            )

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 6. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result ->
                    SandConeResultsPanel(result = result)
                }
            }

            Spacer(Modifier.height(32.dp)) // مسافة إضافية في الأسفل
        }

        // مؤشر التحميل (يظهر فوق المحتوى)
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

// --- قسم بيانات معايرة الرمل والمخروط ---
@Composable
fun SandConeCalibrationPanel(
    data: SandConeCalibrationData, // بيانات المعايرة الحالية
    onDataChange: (SandConeCalibrationData) -> Unit // دالة لتحديث البيانات
) {
    DataPanel(title = stringResource(R.string.sandcone_calibration_title)) {
        NeuralInput(
            value = data.sandDensity,
            onValueChange = { onDataChange(data.copy(sandDensity = it)) },
            label = stringResource(R.string.sandcone_sand_density_g_cm3)
        )
        NeuralInput(
            value = data.coneWeight,
            onValueChange = { onDataChange(data.copy(coneWeight = it)) },
            label = stringResource(R.string.sandcone_cone_weight_g)
        )
    }
}

// --- قسم بيانات الاختبار الميداني واختيار بروكتور المرجعي ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeFieldTestPanel(
    data: SandConeFieldData,
    onDataChange: (SandConeFieldData) -> Unit,
    proctorReports: List<ProctorReport>,
    selectedReport: ProctorReport?,
    onReportSelected: (ProctorReport?) -> Unit,
    manualMdd: String,
    onManualMddChange: (String) -> Unit,
    requiredCompaction: String,
    onRequiredCompactionChange: (String) -> Unit
) {
    var proctorMenuExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.sandcone_field_test_title)) {
        NeuralInput(
            value = data.initialWeight,
            onValueChange = { onDataChange(data.copy(initialWeight = it)) },
            label = stringResource(R.string.sandcone_initial_weight_g)
        )
        NeuralInput(
            value = data.finalWeight,
            onValueChange = { onDataChange(data.copy(finalWeight = it)) },
            label = stringResource(R.string.sandcone_final_weight_g)
        )
        NeuralInput(
            value = data.wetSoilWeight,
            onValueChange = { onDataChange(data.copy(wetSoilWeight = it)) },
            label = stringResource(R.string.sandcone_wet_soil_weight_g)
        )
        NeuralInput(
            value = data.moistureContent,
            onValueChange = { onDataChange(data.copy(moistureContent = it)) },
            label = stringResource(R.string.proctor_moisture_content_percent)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(stringResource(R.string.sandcone_proctor_link_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

        ExposedDropdownMenuBox(
            expanded = proctorMenuExpanded,
            onExpandedChange = { proctorMenuExpanded = !proctorMenuExpanded },
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = selectedReport?.parameters?.testInfo?.let { "${it.boreholeNo} / ${it.sampleNo}" } ?: stringResource(R.string.sandcone_select_proctor),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.sandcone_select_proctor_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proctorMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )

            ExposedDropdownMenu(
                expanded = proctorMenuExpanded,
                onDismissRequest = { proctorMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sandcone_no_proctor)) },
                    onClick = {
                        onReportSelected(null)
                        proctorMenuExpanded = false
                    }
                )

                proctorReports.forEach { report ->
                    DropdownMenuItem(
                        text = { Text("${report.parameters.testInfo.boreholeNo} / ${report.parameters.testInfo.sampleNo} (MDD: ${String.format(Locale.US, "%.3f", report.result?.maxDryDensity ?: 0.0)})") },
                        onClick = {
                            onReportSelected(report)
                            proctorMenuExpanded = false
                        }
                    )
                }
            }
        }

        AnimatedVisibility(visible = selectedReport == null) {
            NeuralInput(
                value = manualMdd,
                onValueChange = onManualMddChange,
                label = stringResource(R.string.sandcone_manual_mdd_g_cm3),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        NeuralInput(
            value = requiredCompaction,
            onValueChange = onRequiredCompactionChange,
            label = stringResource(R.string.proctor_required_compaction)
        )
    }
}

// --- قسم عرض نتائج اختبار المخروط الرملي ---
@Composable
fun SandConeResultsPanel(
    result: SandConeResult
) {
    DataPanel(title = stringResource(R.string.sandcone_results_title)) {
        ResultDisplay(stringResource(R.string.sandcone_sand_in_hole_g), String.format(Locale.US, "%.1f", result.sandInHoleWeight))
        ResultDisplay(stringResource(R.string.sandcone_hole_volume_cm3), String.format(Locale.US, "%.1f", result.holeVolume))
        ResultDisplay(stringResource(R.string.sandcone_wet_density_g_cm3), String.format(Locale.US, "%.3f", result.wetDensity), isPrimary = true)
        ResultDisplay(stringResource(R.string.sandcone_dry_density_g_cm3), String.format(Locale.US, "%.3f", result.dryDensity), isPrimary = true)

        result.proctorMDD?.let { mdd ->
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

            ResultDisplay(stringResource(R.string.sandcone_mdd_g_cm3), String.format(Locale.US, "%.3f", mdd))

            result.compactionPercentage?.let { compaction ->
                val isPass = compaction >= result.requiredCompaction
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error

                ResultDisplay(
                    title = stringResource(R.string.sandcone_compaction_percent),
                    value = "${String.format(Locale.US, "%.1f", compaction)}%",
                    isPrimary = true,
                    valueColor = color
                )

                Text(
                    text = if(isPass) "(${stringResource(R.string.pass)})" else "(${stringResource(R.string.fail)})",
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.End)
                )

                Text(
                    text = stringResource(R.string.required_compaction_display, String.format(Locale.US, "%.1f", result.requiredCompaction)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                )
            }
        }
    }
}