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
@Composable
fun SandConeScreen(
    viewModel: SandConeViewModel, // ViewModel الخاص بالشاشة
    reportIdToLoad: String?,      // معرف التقرير المراد تحميله (إن وجد)
    onNavigateBack: () -> Unit   // دالة للعودة (لم تعد مستخدمة هنا، التنقل مركزي)
) {
    val uiState by viewModel.uiState.collectAsState() // مراقبة حالة الواجهة من ViewModel
    val context = LocalContext.current // الوصول إلى السياق الحالي (Context)

    // تحميل التقرير عند فتح الشاشة لأول مرة أو عند تغيير معرف التقرير
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    // بناء الواجهة
    Box(modifier = Modifier.fillMaxSize()) { // استخدام Box لوضع مؤشر التحميل في المنتصف
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background) // لون الخلفية
                .padding(horizontal = 16.dp) // هوامش أفقية
                .verticalScroll(rememberScrollState()) // تمكين التمرير العمودي
        ) {
            // 1. قسم معلومات العينة والمشروع
            TestInfoSection(uiState.testInfo, viewModel::onTestInfoChange)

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
                manualMdd = uiState.manualMdd, // <-- إضافة: تمرير قيمة MDD اليدوية
                onManualMddChange = viewModel::onManualMddChange, // <-- إضافة: تمرير دالة تحديث MDD اليدوية
                requiredCompaction = uiState.fieldTestData.requiredCompaction, // تمرير القيمة الحالية
                onRequiredCompactionChange = { newValue -> // دالة لتحديث نسبة الدمك المطلوبة
                    viewModel.onFieldDataChange(uiState.fieldTestData.copy(requiredCompaction = newValue))
                }
            )


            // 4. أزرار الإجراءات (حساب / تحميل مثال)
            ActionButtons(
                onCompute = viewModel::calculate, // استدعاء دالة الحساب
                onLoadExample = { viewModel.loadExampleData(context) } // استدعاء دالة تحميل المثال
            )

            // 5. رسالة إرشادية عند عدم وجود نتائج
            AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                InfoPanel(stringResource(R.string.info_awaiting_data_general))
            }

            // 6. قسم عرض النتائج (يظهر فقط بعد الحساب)
            AnimatedVisibility(visible = uiState.result != null) {
                uiState.result?.let { result -> // التحقق من أن النتيجة ليست فارغة
                    // <-- تعديل: تمرير نسبة الدمك المطلوبة لعرضها -->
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
    // استخدام DataPanel لتنسيق القسم
    DataPanel(title = stringResource(R.string.sandcone_calibration_title)) {
        // حقل إدخال كثافة الرمل
        NeuralInput(
            value = data.sandDensity,
            onValueChange = { onDataChange(data.copy(sandDensity = it)) }, // تحديث قيمة كثافة الرمل
            label = stringResource(R.string.sandcone_sand_density_g_cm3)
        )
        // حقل إدخال وزن الرمل في المخروط
        NeuralInput(
            value = data.coneWeight,
            onValueChange = { onDataChange(data.copy(coneWeight = it)) }, // تحديث قيمة وزن المخروط
            label = stringResource(R.string.sandcone_cone_weight_g)
        )
    }
}

// --- قسم بيانات الاختبار الميداني واختيار بروكتور المرجعي ---
@OptIn(ExperimentalMaterial3Api::class) // لاستخدام مكونات Material3 التجريبية مثل ExposedDropdownMenuBox
@Composable
fun SandConeFieldTestPanel(
    data: SandConeFieldData, // بيانات الاختبار الميداني الحالية
    onDataChange: (SandConeFieldData) -> Unit, // دالة لتحديث البيانات
    proctorReports: List<ProctorReport>, // قائمة تقارير بروكتور المتاحة
    selectedReport: ProctorReport?, // تقرير بروكتور المحدد حاليًا
    onReportSelected: (ProctorReport?) -> Unit, // دالة يتم استدعاؤها عند اختيار تقرير
    manualMdd: String, // <-- إضافة: قيمة MDD اليدوية
    onManualMddChange: (String) -> Unit, // <-- إضافة: دالة تحديث MDD اليدوية
    requiredCompaction: String, // <-- إضافة: قيمة نسبة الدمك المطلوبة
    onRequiredCompactionChange: (String) -> Unit // <-- إضافة: دالة تحديث نسبة الدمك المطلوبة
) {
    var proctorMenuExpanded by remember { mutableStateOf(false) } // حالة لفتح/إغلاق قائمة بروكتور

    // استخدام DataPanel لتنسيق القسم
    DataPanel(title = stringResource(R.string.sandcone_field_test_title)) {
        // حقل إدخال الوزن الأولي للجهاز + الرمل
        NeuralInput(
            value = data.initialWeight,
            onValueChange = { onDataChange(data.copy(initialWeight = it)) },
            label = stringResource(R.string.sandcone_initial_weight_g)
        )
        // حقل إدخال الوزن النهائي للجهاز + الرمل
        NeuralInput(
            value = data.finalWeight,
            onValueChange = { onDataChange(data.copy(finalWeight = it)) },
            label = stringResource(R.string.sandcone_final_weight_g)
        )
        // حقل إدخال وزن التربة الرطبة المستخرجة
        NeuralInput(
            value = data.wetSoilWeight,
            onValueChange = { onDataChange(data.copy(wetSoilWeight = it)) },
            label = stringResource(R.string.sandcone_wet_soil_weight_g)
        )
        // حقل إدخال المحتوى المائي للتربة
        NeuralInput(
            value = data.moistureContent,
            onValueChange = { onDataChange(data.copy(moistureContent = it)) },
            label = stringResource(R.string.proctor_moisture_content_percent) // استخدام نفس النص من شاشة بروكتور
        )

        Spacer(modifier = Modifier.height(16.dp)) // مسافة
        // عنوان قسم ربط بروكتور
        Text(stringResource(R.string.sandcone_proctor_link_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

        // القائمة المنسدلة لاختيار تقرير بروكتور المرجعي
        ExposedDropdownMenuBox(
            expanded = proctorMenuExpanded,
            onExpandedChange = { proctorMenuExpanded = !proctorMenuExpanded }, // فتح/إغلاق القائمة
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp) // إضافة هامش سفلي
        ) {
            // حقل النص الذي يعرض التقرير المحدد (غير قابل للتعديل)
            OutlinedTextField(
                // عرض رقم الجسة والعينة للتقرير المحدد، أو نص افتراضي
                value = selectedReport?.parameters?.testInfo?.let { "${it.boreholeNo} / ${it.sampleNo}" } ?: stringResource(R.string.sandcone_select_proctor),
                onValueChange = {}, // لا تفعل شيئًا عند التغيير
                readOnly = true, // للقراءة فقط
                label = { Text(stringResource(R.string.sandcone_select_proctor_label)) }, // تسمية الحقل
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proctorMenuExpanded) }, // أيقونة السهم
                modifier = Modifier.menuAnchor().fillMaxWidth(), // لربط القائمة بالحقل
                colors = OutlinedTextFieldDefaults.colors( // ألوان مخصصة للحقل
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            // القائمة المنسدلة الفعلية
            ExposedDropdownMenu(
                expanded = proctorMenuExpanded,
                onDismissRequest = { proctorMenuExpanded = false } // إغلاق القائمة عند الضغط خارجها
            ) {
                // خيار لإلغاء تحديد أي تقرير (للإدخال اليدوي لـ MDD)
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sandcone_no_proctor)) },
                    onClick = {
                        onReportSelected(null) // إرسال null كتقرير محدد
                        proctorMenuExpanded = false // إغلاق القائمة
                    }
                )
                // عرض كل تقرير بروكتور متاح كخيار في القائمة
                proctorReports.forEach { report ->
                    DropdownMenuItem(
                        // عرض رقم الجسة/العينة و MDD لهذا التقرير
                        text = { Text("${report.parameters.testInfo.boreholeNo} / ${report.parameters.testInfo.sampleNo} (MDD: ${String.format(Locale.US,"%.3f", report.result?.maxDryDensity)})") },
                        onClick = {
                            onReportSelected(report) // إرسال التقرير المحدد
                            proctorMenuExpanded = false // إغلاق القائمة
                        }
                    )
                }
            }
        }

        // <-- إضافة: إظهار حقل الإدخال اليدوي لـ MDD فقط إذا لم يتم اختيار تقرير -->
        AnimatedVisibility(visible = selectedReport == null) {
            NeuralInput(
                value = manualMdd,
                onValueChange = onManualMddChange,
                label = stringResource(R.string.sandcone_manual_mdd_g_cm3), // نص جديد مطلوب
                modifier = Modifier.padding(bottom = 8.dp) // إضافة هامش سفلي
            )
        }

        // حقل إدخال نسبة الدمك المطلوبة (تم نقله هنا من data class لتسهيل التعديل)
        NeuralInput(
            value = requiredCompaction, // استخدام القيمة الممررة
            onValueChange = onRequiredCompactionChange, // استخدام دالة التحديث الممررة
            label = stringResource(R.string.proctor_required_compaction) // استخدام نص من شاشة بروكتور
        )
    }
}

// --- قسم عرض نتائج اختبار المخروط الرملي ---
@Composable
fun SandConeResultsPanel(
    result: SandConeResult // يتلقى كائن النتائج المحسوبة
    // لم نعد بحاجة لتمرير requiredCompaction هنا لأنها موجودة داخل result
) {
    // استخدام DataPanel لتنسيق القسم
    DataPanel(title = stringResource(R.string.sandcone_results_title)) {
        // عرض القيم المحسوبة باستخدام ResultDisplay
        ResultDisplay(stringResource(R.string.sandcone_sand_in_hole_g), String.format(Locale.US, "%.1f", result.sandInHoleWeight)) // وزن الرمل في الحفرة
        ResultDisplay(stringResource(R.string.sandcone_hole_volume_cm3), String.format(Locale.US, "%.1f", result.holeVolume)) // حجم الحفرة
        ResultDisplay(stringResource(R.string.sandcone_wet_density_g_cm3), String.format(Locale.US, "%.3f", result.wetDensity), isPrimary = true) // الكثافة الرطبة (تمييزها)
        ResultDisplay(stringResource(R.string.sandcone_dry_density_g_cm3), String.format(Locale.US, "%.3f", result.dryDensity), isPrimary = true) // الكثافة الجافة (تمييزها)

        // عرض نتائج المقارنة مع بروكتور (إذا كانت MDD متوفرة في النتيجة)
        result.proctorMDD?.let { mdd ->
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)) // فاصل
            // عرض MDD المرجعية المستخدمة (سواء من تقرير أو يدوي)
            ResultDisplay(stringResource(R.string.sandcone_mdd_g_cm3), String.format(Locale.US, "%.3f", mdd))

            // عرض نسبة الدمك المحققة وحالة النجاح/الرسوب
            result.compactionPercentage?.let { compaction ->
                // التحقق من النجاح/الرسوب مقارنةً بالمتطلب الموجود في النتيجة
                val isPass = compaction >= result.requiredCompaction // استخدام القيمة من result
                // تحديد اللون بناءً على حالة النجاح/الرسوب
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error

                // عرض نسبة الدمك المحققة (تمييزها وتلوينها)
                ResultDisplay(
                    title = stringResource(R.string.sandcone_compaction_percent),
                    value = "${String.format(Locale.US, "%.1f", compaction)}%", // تنسيق النسبة
                    isPrimary = true, // تمييز النتيجة
                    valueColor = color // استخدام اللون المحدد
                )
                // عرض نص "ناجح" أو "راسب" بجانب النسبة
                Text(
                    text = if(isPass) "(${stringResource(R.string.pass)})" else "(${stringResource(R.string.fail)})",
                    color = color, // استخدام نفس اللون
                    style = MaterialTheme.typography.labelMedium, // نمط نص أصغر
                    modifier = Modifier.align(Alignment.End) // محاذاة النص إلى اليمين
                )
                // عرض نسبة الدمك المطلوبة المستخدمة في المقارنة
                Text(
                    text = stringResource(R.string.required_compaction_display, String.format(Locale.US, "%.1f", result.requiredCompaction)), // نص جديد مطلوب
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                )
            }
        }
    }
}

