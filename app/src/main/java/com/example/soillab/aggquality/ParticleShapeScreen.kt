package com.example.soillab.aggquality // اسم الحزمة الجديد أو المعدل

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
import com.example.soillab.data.* // استيراد نماذج البيانات الجديدة
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import java.util.*

// --- شاشة اختبار شكل الحبيبات (ASTM D4791) ---
@Composable
fun ParticleShapeScreen(
    viewModel: ParticleShapeViewModel, // ViewModel الخاص بالشاشة
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit // تمت الإزالة
) {
    val uiState by viewModel.uiState.collectAsState() // مراقبة حالة الواجهة
    val context = LocalContext.current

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
                .verticalScroll(rememberScrollState()) // تمكين التمرير
        ) {
            // 1. قسم إدخال البيانات والمعلومات
            ParticleShapeDataSection(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                data = uiState.particleShapeData,
                onDataChange = viewModel::onParticleShapeDataChange,
                onCompute = viewModel::calculateParticleShape, // زر الحساب
                // --- (تصحيح جذري) إزالة context من الاستدعاء ---
                onLoadExample = viewModel::loadExampleData // تمرير مرجع الدالة مباشرة
                // أو: onLoadExample = { viewModel.loadExampleData() }
                // --- نهاية التصحيح ---
            )

            // 2. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.particleShapeResult == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general)) // نص إرشادي عام
            }

            // 3. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.particleShapeResult != null) {
                uiState.particleShapeResult?.let { result -> // التحقق من وجود نتيجة
                    ParticleShapeResultSection( // عرض قسم النتائج
                        result = result,
                        data = uiState.particleShapeData, // تمرير بيانات الإدخال لعرض حد المواصفات
                        onSpecLimitChange = { viewModel.onParticleShapeDataChange(uiState.particleShapeData.copy(specLimit = it)) }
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

// --- قسم إدخال بيانات شكل الحبيبات والمعلومات ---
@OptIn(ExperimentalMaterial3Api::class) // لاستخدام ExposedDropdownMenuBox
@Composable
fun ParticleShapeDataSection(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    data: ParticleShapeData,
    onDataChange: (ParticleShapeData) -> Unit,
    onCompute: () -> Unit,
    onLoadExample: () -> Unit
) {
    // قوائم الخيارات المتاحة لنسبة الأبعاد ونوع الحبيبات
    val ratioOptions = listOf("2:1", "3:1", "5:1") // يمكن إضافة المزيد
    val particleTypeOptions = ParticleShapeType.values() // الحصول على قيم التعداد
    var ratioMenuExpanded by remember { mutableStateOf(false) }
    var typeMenuExpanded by remember { mutableStateOf(false) }
    // val context = LocalContext.current // <-- لم نعد بحاجة إليه هنا

    Column {
        // قسم معلومات العينة والمشروع
        TestInfoSection(testInfo, onTestInfoChange)

        // قسم إدخال بيانات اختبار شكل الحبيبات
        DataPanel(title = stringResource(R.string.particle_shape_title)) {

            // --- حقول الإدخال ---
            // الوزن الأولي
            NeuralInput(
                value = data.initialWeight,
                onValueChange = { onDataChange(data.copy(initialWeight = it)) },
                label = stringResource(R.string.agg_initial_weight_g) // إعادة استخدام نص موجود
            )

            // القائمة المنسدلة لاختيار نسبة الأبعاد
            ExposedDropdownMenuBox(
                expanded = ratioMenuExpanded,
                onExpandedChange = { ratioMenuExpanded = !ratioMenuExpanded },
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = data.ratio, // استخدام data.ratio مباشرة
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
                                onDataChange(data.copy(ratio = ratio)) // تحديث النسبة المختارة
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
                    value = currentTypeText, // عرض النص المترجم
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
                        val displayText = stringResource(id = type.displayResId) // جلب النص المترجم لكل خيار
                        DropdownMenuItem(
                            text = { Text(displayText) },
                            onClick = {
                                onDataChange(data.copy(particleType = type)) // تحديث النوع المختار (حفظ قيمة التعداد)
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
    result: ParticleShapeResult?, // النتيجة المحسوبة
    data: ParticleShapeData,      // بيانات الإدخال (لعرض حد المواصفات والنسبة المستخدمة)
    onSpecLimitChange: (String) -> Unit // دالة تحديث حد المواصفات
) {
    result?.let { res -> // استخدام اسم متغير مختلف لتجنب الحجب
        val specLimitValue = data.specLimit.toDoubleOrNull()
        val isPass = specLimitValue != null && res.percentExceedingRatio <= specLimitValue
        val particleTypeText = stringResource(id = data.particleType.displayResId)

        DataPanel(title = stringResource(R.string.analysis_results)) {
            // صف لإدخال حد المواصفات
            Row(
                verticalAlignment = Alignment.CenterVertically, // محاذاة رأسية
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // حقل إدخال حد المواصفات
                NeuralInput(
                    value = data.specLimit,
                    onValueChange = onSpecLimitChange,
                    label = stringResource(R.string.particle_shape_spec_limit_percent),
                    modifier = Modifier.weight(1f) // يأخذ المساحة المتبقية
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

            // فاصل
            Divider(modifier = Modifier.padding(vertical = 12.dp))

            // عرض النتيجة الرئيسية (النسبة المئوية التي تتجاوز النسبة)
            ResultDisplay(
                title = stringResource(
                    R.string.particle_shape_percent_exceeding_ratio,
                    particleTypeText, // الحصول على نص النوع
                    data.ratio // استخدام النسبة مباشرة
                ),
                value = "${String.format(Locale.US, "%.1f", res.percentExceedingRatio)}%", // تنسيق النسبة
                isPrimary = true, // تمييز النتيجة
                // تلوين النتيجة بناءً على النجاح/الرسوب
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if(isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}

