package com.example.soillab.specificgravity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.GsCoarseSoilData
import com.example.soillab.data.GsFineSoilData
import com.example.soillab.data.GsResult
import com.example.soillab.data.GsTestType
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.*

// --- شاشة الوزن النوعي الرئيسية ---
// 🟢 (تعديل) الدالة (Signature)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificGravityScreen(
    viewModel: SpecificGravityViewModel,
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?, // 🟢 (إضافة)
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

    // (ملاحظة: تحميل التقرير أو التهيئة تتم الآن عبر LaunchedEffect في MainActivity)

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

            // 2. شريط اختيار نوع الاختبار (تربة ناعمة / ركام خشن)
            TabRow(selectedTabIndex = uiState.selectedTestType.ordinal) {
                GsTestType.values().forEach { testType ->
                    Tab(
                        selected = uiState.selectedTestType == testType,
                        onClick = { viewModel.onTestTypeChange(testType) },
                        text = {
                            val textId = if (testType == GsTestType.FINE_SOIL) R.string.gs_fine_soil_tab else R.string.gs_coarse_agg_tab
                            Text(stringResource(textId))
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // 3. عرض لوحة الإدخال المناسبة بناءً على النوع المختار
            AnimatedContent(
                targetState = uiState.selectedTestType,
                transitionSpec = { fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200)) },
                label = "TestTypeSwitch"
            ) { targetType ->
                when (targetType) {
                    GsTestType.FINE_SOIL -> FineSoilInputPanel(
                        data = uiState.fineSoilData,
                        onDataChange = viewModel::onFineDataChange
                    )
                    GsTestType.COARSE_AGG -> CoarseAggInputPanel(
                        data = uiState.coarseSoilData,
                        onDataChange = viewModel::onCoarseDataChange
                    )
                }
            }

            // 4. أزرار الإجراءات
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData // 🟢 (تصحيح) استدعاء بدون context
            )

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 6. قسم النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let {
                    ResultsPanel(result = it)
                }
            }

            Spacer(Modifier.height(32.dp))
        }

        // مؤشر التحميل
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

// --- لوحة إدخال بيانات التربة الناعمة (القارورة) ---
@Composable
fun FineSoilInputPanel(
    data: GsFineSoilData,
    onDataChange: (GsFineSoilData) -> Unit
) {
    DataPanel(title = stringResource(R.string.gs_fine_soil_title)) {
        NeuralInput(
            value = data.pycnometerNumber,
            onValueChange = { onDataChange(data.copy(pycnometerNumber = it)) },
            label = stringResource(R.string.gs_pycnometer_number)
        )
        NeuralInput(
            value = data.massPycnometer,
            onValueChange = { onDataChange(data.copy(massPycnometer = it)) },
            label = stringResource(R.string.gs_mass_pycnometer_g)
        )
        NeuralInput(
            value = data.massPycnometerDrySoil,
            onValueChange = { onDataChange(data.copy(massPycnometerDrySoil = it)) },
            label = stringResource(R.string.gs_mass_pycnometer_dry_soil_g)
        )
        NeuralInput(
            value = data.massPycnometerWater,
            onValueChange = { onDataChange(data.copy(massPycnometerWater = it)) },
            label = stringResource(R.string.gs_mass_pycnometer_water_g)
        )
        NeuralInput(
            value = data.massPycnometerSoilWater,
            onValueChange = { onDataChange(data.copy(massPycnometerSoilWater = it)) },
            label = stringResource(R.string.gs_mass_pycnometer_soil_water_g)
        )
        NeuralInput(
            value = data.temperature,
            onValueChange = { onDataChange(data.copy(temperature = it)) },
            label = stringResource(R.string.gs_test_temperature_c)
        )
    }
}

// --- لوحة إدخال بيانات الركام الخشن (السلة) ---
@Composable
fun CoarseAggInputPanel(
    data: GsCoarseSoilData,
    onDataChange: (GsCoarseSoilData) -> Unit
) {
    DataPanel(title = stringResource(R.string.gs_coarse_agg_title)) {
        NeuralInput(
            value = data.massDry,
            onValueChange = { onDataChange(data.copy(massDry = it)) },
            label = stringResource(R.string.gs_mass_dry_g)
        )
        NeuralInput(
            value = data.massSSD,
            onValueChange = { onDataChange(data.copy(massSSD = it)) },
            label = stringResource(R.string.gs_mass_ssd_g)
        )
        NeuralInput(
            value = data.massSubmerged,
            onValueChange = { onDataChange(data.copy(massSubmerged = it)) },
            label = stringResource(R.string.gs_mass_submerged_g)
        )
    }
}

// --- لوحة عرض النتائج ---
@Composable
fun ResultsPanel(result: GsResult) {
    DataPanel(title = stringResource(R.string.gs_results_title)) {
        // Gs (الوزن النوعي الظاهري أو المصحح) - النتيجة الرئيسية
        ResultDisplay(
            title = stringResource(R.string.gs_specific_gravity),
            value = String.format(Locale.US, "%.3f", result.specificGravity),
            isPrimary = true
        )

        // عرض النتائج الإضافية إذا كانت متاحة (لاختبار الركام الخشن)
        result.specificGravitySSD?.let {
            ResultDisplay(
                title = stringResource(R.string.gs_specific_gravity_ssd), // 🟢 (تصحيح) استخدام نص
                value = String.format(Locale.US, "%.3f", it)
            )
        }
        result.absorption?.let {
            ResultDisplay(
                title = stringResource(R.string.gs_water_absorption), // 🟢 (تصحيح) استخدام نص
                value = "${String.format(Locale.US, "%.2f", it)}%"
            )
        }
    }
}