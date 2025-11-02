package com.example.soillab.aggquality

// --- (تصحيح) إزالة استيراد Application و AndroidViewModel ---
// import android.app.Application
// import androidx.lifecycle.AndroidViewModel
import android.content.Context // قد نحتاجه مؤقتًا لرسالة الخطأ المعقدة
import android.util.Log // لإظهار الأخطاء في Logcat
import androidx.lifecycle.ViewModel // العودة إلى ViewModel العادي
// --- نهاية التصحيح ---
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.* // استيراد نماذج البيانات الجديدة
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

// --- حالة الواجهة (UI State) لشاشة شكل الحبيبات ---
data class ParticleShapeUiState(
    val testInfo: TestInfo = TestInfo(), // معلومات العينة والمشروع
    val particleShapeData: ParticleShapeData = ParticleShapeData(), // بيانات إدخال الاختبار
    val particleShapeResult: ParticleShapeResult? = null, // نتائج الحسابات
    val isLoading: Boolean = false, // حالة التحميل
    val currentParticleShapeReportId: String? = null // معرف التقرير الحالي (للتعديل)
)

// --- ViewModel لشاشة شكل الحبيبات ---
// --- (تصحيح) العودة للوراثة من ViewModel وتمرير Repository فقط ---
class ParticleShapeViewModel(private val repository: IReportRepository) : ViewModel() {
// --- نهاية التصحيح ---

    // حالة الواجهة الخاصة
    private val _uiState = MutableStateFlow(ParticleShapeUiState())
    // حالة الواجهة العامة للقراءة فقط
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لرسائل المستخدم ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    // تحديث معلومات العينة والمشروع
    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }

    // تحديث بيانات إدخال شكل الحبيبات
    fun onParticleShapeDataChange(newData: ParticleShapeData) = _uiState.update { it.copy(particleShapeData = newData) }

    // حساب نتائج شكل الحبيبات (النسبة المئوية التي تتجاوز النسبة)
    fun calculateParticleShape() {
        viewModelScope.launch {
            // --- (تصحيح) استخدام AggregateQualityCalculator مباشرة ---
            val result = AggregateQualityCalculator.calculateParticleShape(_uiState.value.particleShapeData)
            // --- نهاية التصحيح ---

            if (result == null) {
                // --- (تصحيح) إرسال معرف المورد للخطأ ---
                _userMessage.emit(R.string.error_invalid_particle_shape_weights)
                _uiState.update { it.copy(particleShapeResult = null) } // مسح النتيجة عند الخطأ
                // --- نهاية التصحيح ---
            } else {
                // تحديث النتيجة في الحالة
                _uiState.update { it.copy(particleShapeResult = result) }
            }
        }
    }

    // تحميل بيانات مثال
    // --- (تصحيح) إزالة معامل context ---
    fun loadExampleData() {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            // --- (تصحيح جذري) تعريف متغير وسيط وتحديد نوعه ---
            val example: ExampleParticleShapeData = ParticleShapeExampleDataGenerator.generate()
            // --- نهاية التصحيح ---

            // تحديث بيانات الإدخال ببيانات المثال ومسح النتائج السابقة
            // استدعاء example.data الآن يجب أن يعمل
            _uiState.update { it.copy(particleShapeData = example.data, particleShapeResult = null) }
            // --- (تصحيح) إرسال معرف المورد للرسالة ---
            _userMessage.emit(R.string.example_data_loaded_no_compute)
            // --- نهاية التصحيح ---
        }
    }

    // حفظ التقرير
    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val state = _uiState.value
        // التحقق من وجود معلومات أساسية ونتائج محسوبة
        if (state.testInfo.boreholeNo.isBlank() || state.particleShapeResult == null) {
            // --- (تصحيح) إرسال معرف المورد ---
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            // --- نهاية التصحيح ---
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) } // تفعيل مؤشر التحميل
            try {
                // إنشاء وحفظ التقرير في خيط منفصل
                val reportId = withContext(Dispatchers.IO) {
                    val report = ParticleShapeReport( // استخدام نموذج التقرير الجديد
                        id = state.currentParticleShapeReportId ?: UUID.randomUUID().toString(), // استخدام المعرف الحالي أو إنشاء جديد
                        testInfo = state.testInfo,
                        data = state.particleShapeData, // حفظ بيانات الإدخال (بما في ذلك النسبة المستخدمة)
                        result = state.particleShapeResult // حفظ النتيجة المحسوبة
                    )
                    repository.saveParticleShapeReport(report) // استدعاء دالة الحفظ الجديدة
                    report.id // إرجاع المعرف
                }
                // تحديث المعرف الحالي في الحالة
                _uiState.update { it.copy(currentParticleShapeReportId = reportId) }
                // --- (تصحيح) إرسال معرف المورد ---
                _userMessage.emit(R.string.success_report_saved) // رسالة نجاح
                // --- نهاية التصحيح ---
            } catch (e: Exception) {
                // --- (تصحيح) إرسال معرف المورد للخطأ العام ---
                Log.e("ParticleShapeViewModel", "Error saving report", e) // تسجيل الخطأ الفعلي للمطور
                _userMessage.emit(R.string.error_saving_report) // رسالة خطأ عامة
                // --- نهاية التصحيح ---
            } finally {
                _uiState.update { it.copy(isLoading = false) } // إيقاف مؤشر التحميل
            }
        }
    }

    // تحميل تقرير موجود للتعديل
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // مسح الحالة عند إنشاء تقرير جديد
            _uiState.value = ParticleShapeUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) } // تفعيل التحميل
            val report = repository.getParticleShapeReportById(reportId) // استدعاء دالة الجلب الجديدة
            report?.let { loadedReport ->
                // تحديث الحالة ببيانات التقرير المحمل
                _uiState.update {
                    it.copy(
                        testInfo = loadedReport.testInfo,
                        particleShapeData = loadedReport.data,
                        particleShapeResult = loadedReport.result,
                        currentParticleShapeReportId = loadedReport.id,
                        isLoading = false // إيقاف التحميل
                    )
                }
            } ?: run {
                // --- (تصحيح) إرسال معرف المورد ---
                _userMessage.emit(R.string.error_loading_report) // رسالة خطأ التحميل
                // --- نهاية التصحيح ---
                _uiState.update { it.copy(isLoading = false) } // إيقاف التحميل
            }
        }
    }

    // --- تم حذف متغير context لأنه لم يعد مطلوبًا هنا ---
}

