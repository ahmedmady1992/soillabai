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
fun ParticleShapeScreen(
    viewModel: ParticleShapeViewModel,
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

    // بناء الواجهة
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
            ParticleShapeDataSection(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                data = uiState.particleShapeData,
                onDataChange = viewModel::onParticleShapeDataChange,
                onCompute = viewModel::calculateParticleShape,
                onLoadExample = viewModel::loadExampleData,
                isEnabled = uiState.selectedBorehole == null // 🟢 (إضافة)
            )

            // 2. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.particleShapeResult == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 3. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.particleShapeResult != null) {
                uiState.particleShapeResult?.let { result ->
                    ParticleShapeResultSection(
                        result = result,
                        data = uiState.particleShapeData,
                        onSpecLimitChange = { viewModel.onParticleShapeDataChange(uiState.particleShapeData.copy(specLimit = it)) }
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

// --- قسم إدخال بيانات شكل الحبيبات والمعلومات ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleShapeDataSection(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    data: ParticleShapeData,
    onDataChange: (ParticleShapeData) -> Unit,
    onCompute: () -> Unit,
    onLoadExample: () -> Unit,
    isEnabled: Boolean // 🟢 (إضافة)
) {
    val ratioOptions = listOf("2:1", "3:1", "5:1")
    val particleTypeOptions = ParticleShapeType.values()
    var ratioMenuExpanded by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    Column {
        // قسم معلومات العينة والمشروع
        TestInfoSection(
            info = testInfo,
            onInfoChange = onTestInfoChange,
            isEnabled = isEnabled // 🟢 (تعديل)
        )

        // قسم إدخال بيانات اختبار شكل الحبيبات
        DataPanel(title = stringResource(R.string.particle_shape_title)) {
            // --- حقول الإدخال ---
            NeuralInput(
                value = data.initialWeight,
                onValueChange = { onDataChange(data.copy(initialWeight = it)) },
                label = stringResource(R.string.agg_initial_weight_g)
            )

            // القائمة المنسدلة لاختيار نسبة الأبعاد
            ExposedDropdownMenuBox(
                expanded = ratioMenuExpanded,
                onExpandedChange = { ratioMenuExpanded = !ratioMenuExpanded },
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = data.ratio,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.particle_shape_ratio_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ratioMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors( focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                )
                ExposedDropdownMenu(
                    expanded = ratioMenuExpanded,
                    onDismissRequest = { ratioMenuExpanded = false }
                ) {
                    ratioOptions.forEach { ratio ->
                        DropdownMenuItem(
                            text = { Text(ratio) },
                            onClick = {
                                onDataChange(data.copy(ratio = ratio))
                                ratioMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // القائمة المنسدلة لاختيار نوع الحبيبات
            ExposedDropdownMenuBox(
                expanded = typeMenuExpanded,
                onExpandedChange = { typeMenuExpanded = !typeMenuExpanded },
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                val currentTypeText = stringResource(id = data.particleType.displayResId)
                OutlinedTextField(
                    value = currentTypeText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.particle_shape_type_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors( focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                )
                ExposedDropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false }
                ) {
                    particleTypeOptions.forEach { type ->
                        val displayText = stringResource(id = type.displayResId)
                        DropdownMenuItem(
                            text = { Text(displayText) },
                            onClick = {
                                onDataChange(data.copy(particleType = type))
                                typeMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // وزن الحبيبات التي تتجاوز النسبة
            NeuralInput(
                value = data.weightExceedingRatio,
                onValueChange = { onDataChange(data.copy(weightExceedingRatio = it)) },
                label = stringResource(R.string.particle_shape_weight_exceeding_g)
            )
        }

        // أزرار الإجراءات (حساب وتحميل مثال)
        ActionButtons(onCompute = onCompute, onLoadExample = onLoadExample)
    }
}

// --- قسم عرض نتائج شكل الحبيبات ---
@Composable
fun ParticleShapeResultSection(
    result: ParticleShapeResult?,
    data: ParticleShapeData,
    onSpecLimitChange: (String) -> Unit
) {
    result?.let { res ->
        val specLimitValue = data.specLimit.toDoubleOrNull()
        val isPass = specLimitValue != null && res.percentExceedingRatio <= specLimitValue
        val particleTypeText = stringResource(id = data.particleType.displayResId)

        DataPanel(title = stringResource(R.string.analysis_results)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeuralInput(
                    value = data.specLimit,
                    onValueChange = onSpecLimitChange,
                    label = stringResource(R.string.particle_shape_spec_limit_percent),
                    modifier = Modifier.weight(1f)
                )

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

            Divider(modifier = Modifier.padding(vertical = 12.dp))

            ResultDisplay(
                title = stringResource(
                    R.string.particle_shape_percent_exceeding_ratio,
                    particleTypeText,
                    data.ratio
                ),
                value = "${String.format(Locale.US, "%.1f", res.percentExceedingRatio)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}