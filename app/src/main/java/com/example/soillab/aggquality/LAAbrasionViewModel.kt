package com.example.soillab.aggquality

import android.util.Log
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
    val currentLaReportId: String? = null, // معرف التقرير الحالي (إذا تم تحميله)
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel لاختبار لوس أنجلوس ---
class LAAbrasionViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LAAbrasionUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // 🟢 (تعديل) تحديث معلومات العينة
    fun onTestInfoChange(newInfo: TestInfo) {
        // لا تسمح بالتعديل اليدوي لحقول الجسّة إذا كانت مرتبطة
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update {
                it.copy(
                    testInfo = newInfo.copy(
                        boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo
                    )
                )
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    // دالة لتحديث بيانات إدخال اختبار لوس أنجلوس
    fun onLaDataChange(newData: LAAbrasionData) = _uiState.update { it.copy(laAbrasionData = newData) }

    // دالة لحساب نتيجة اختبار لوس أنجلوس
    fun calculateLAAbrasion() {
        viewModelScope.launch {
            val result = SoilLogic.AggregateQualityCalculator.calculateLAAbrasion(_uiState.value.laAbrasionData)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
            } else {
                _uiState.update { it.copy(laAbrasionResult = result) }
            }
        }
    }

    // دالة لتحميل بيانات مثال
    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val exampleData = SoilLogic.LAAbrasionExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    // 🟢 (تصحيح) استخدام نص عام
                    testInfo = it.testInfo.copy(sampleDescription = "Example: L.A. Abrasion (Grading ${exampleData.data.grading})"),
                    laAbrasionData = exampleData.data, // 🟢 (تصحيح)
                    laAbrasionResult = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     */
    fun saveReport() {
        val state = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (state.laAbrasionResult == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                // 🟢 (جديد) إذا لم يتم إدخال بيانات يدوية ولم يتم الربط، اطلب الربط
                if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        // 🟢 (جديد) تحديد الـ ID للجسّة
        val linkedBoreholeId = state.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // حفظ التقرير في خيط منفصل (IO)
                val reportId = withContext(Dispatchers.IO) {
                    val report = LAAbrasionReport(
                        id = state.currentLaReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        data = state.laAbrasionData,
                        result = state.laAbrasionResult
                    )
                    repository.saveLAAbrasionReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentLaReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("LAAbrasionViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // هذا يعني إنشاء تقرير جديد
            _uiState.value = LAAbrasionUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getLAAbrasionReportById(reportId)
            if (report != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        laAbrasionData = report.data,
                        laAbrasionResult = report.result,
                        currentLaReportId = report.id,
                        selectedBorehole = linkedBorehole, // 🟢 تحديث الحالة
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // 🟢 (إضافة) دوال جديدة لإدارة ربط الجسّة
    fun requestBoreholeLink() {
        viewModelScope.launch {
            _onRequestBoreholeLink.emit(Unit)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.name,
                    sampleNo = "" // يمكن تركه فارغاً أو إضافة منطق لاحقاً
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(
                    boreholeNo = "",
                    sampleNo = ""
                )
            )
        }
    }
}