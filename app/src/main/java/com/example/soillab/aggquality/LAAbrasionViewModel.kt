package com.example.soillab.aggquality

import android.content.Context
import android.util.Log // استيراد Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

// --- حالة واجهة اختبار لوس أنجلوس ---
data class LAAbrasionUiState(
    val testInfo: TestInfo = TestInfo(), // معلومات العينة والمشروع
    val laAbrasionData: LAAbrasionData = LAAbrasionData(), // بيانات إدخال الاختبار
    val laAbrasionResult: LAAbrasionResult? = null, // نتيجة الاختبار المحسوبة
    val isLoading: Boolean = false, // حالة التحميل
    val currentLaReportId: String? = null // معرف التقرير الحالي (إذا تم تحميله)
)

// --- ViewModel لاختبار لوس أنجلوس ---
class LAAbrasionViewModel(private val repository: IReportRepository) : ViewModel() {
    // حالة الواجهة الخاصة القابلة للتعديل
    private val _uiState = MutableStateFlow(LAAbrasionUiState())
    // حالة الواجهة العامة للقراءة فقط
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لمعرفات الموارد ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    // دالة لتحديث معلومات العينة والمشروع
    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }

    // دالة لتحديث بيانات إدخال اختبار لوس أنجلوس
    fun onLaDataChange(newData: LAAbrasionData) = _uiState.update { it.copy(laAbrasionData = newData) }

    // دالة لحساب نتيجة اختبار لوس أنجلوس
    fun calculateLAAbrasion() {
        viewModelScope.launch {
            // استدعاء دالة الحساب من SoilLogic.kt
            val result = AggregateQualityCalculator.calculateLAAbrasion(_uiState.value.laAbrasionData)
            if (result == null) {
                // --- (تصحيح) إرسال معرف المورد للخطأ ---
                _userMessage.emit(R.string.error_invalid_numbers) // معرف نص عام للبيانات غير الصالحة
                // --- نهاية التصحيح ---
            } else {
                // تحديث حالة الواجهة بالنتيجة المحسوبة
                _uiState.update { it.copy(laAbrasionResult = result) }
            }
        }
    }

    // دالة لتحميل بيانات مثال
    // --- (تصحيح) إزالة معامل context ---
    fun loadExampleData() {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            // تحديث بيانات الإدخال ببيانات المثال ومسح النتيجة السابقة
            _uiState.update { it.copy(laAbrasionData = LAAbrasionExampleDataGenerator.generate(), laAbrasionResult = null) }
            // --- (تصحيح) إرسال معرف المورد للرسالة ---
            _userMessage.emit(R.string.example_data_loaded_no_compute)
            // --- نهاية التصحيح ---
        }
    }

    // دالة لحفظ التقرير
    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val state = _uiState.value
        // التحقق من إدخال معلومات العينة وحساب النتيجة قبل الحفظ
        if (state.laAbrasionResult == null || state.testInfo.boreholeNo.isBlank()) {
            // --- (تصحيح) إرسال معرف المورد ---
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            // --- نهاية التصحيح ---
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) } // بدء التحميل
            try {
                // حفظ التقرير في thread منفصل (IO)
                val reportId = withContext(Dispatchers.IO) {
                    val report = LAAbrasionReport(
                        id = state.currentLaReportId ?: UUID.randomUUID().toString(), // استخدام المعرف الحالي أو إنشاء جديد
                        testInfo = state.testInfo,
                        data = state.laAbrasionData,
                        result = state.laAbrasionResult // تأكدنا أنه ليس null
                    )
                    repository.saveLAAbrasionReport(report) // استدعاء دالة الحفظ في Repository
                    report.id // إرجاع معرف التقرير المحفوظ
                }
                // تحديث حالة الواجهة بمعرف التقرير المحفوظ
                _uiState.update { it.copy(currentLaReportId = reportId) }
                // --- (تصحيح) إرسال معرف المورد ---
                _userMessage.emit(R.string.success_report_saved)
                // --- نهاية التصحيح ---
            } catch (e: Exception) {
                // --- (تصحيح) إرسال معرف المورد للخطأ العام ---
                Log.e("LAAbrasionViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                // --- نهاية التصحيح ---
            } finally {
                _uiState.update { it.copy(isLoading = false) } // إيقاف التحميل
            }
        }
    }

    // دالة لتحميل تقرير موجود للتعديل
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // إذا كان المعرف فارغًا، إعادة تعيين الحالة إلى الافتراضية
            _uiState.value = LAAbrasionUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) } // بدء التحميل
            // جلب التقرير من Repository
            repository.getLAAbrasionReportById(reportId)?.let { report ->
                // تحديث حالة الواجهة ببيانات التقرير المحمل
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        laAbrasionData = report.data,
                        laAbrasionResult = report.result,
                        currentLaReportId = report.id,
                        isLoading = false // إيقاف التحميل
                    )
                }
            } ?: run {
                // --- (تصحيح) إرسال معرف المورد ---
                _userMessage.emit(R.string.error_loading_report)
                // --- نهاية التصحيح ---
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}

