package com.example.soillab.specificgravity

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

// --- حالة واجهة الوزن النوعي ---
data class SpecificGravityUiState(
    val testInfo: TestInfo = TestInfo(),
    val selectedTestType: GsTestType = GsTestType.FINE_SOIL, // الافتراضي هو التربة الناعمة
    val fineSoilData: GsFineSoilData = GsFineSoilData(),
    val coarseSoilData: GsCoarseSoilData = GsCoarseSoilData(),
    val result: GsResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null
)

// --- ViewModel للوزن النوعي ---
class SpecificGravityViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لمعرفات الموارد ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    // تهيئة الشاشة بنوع الاختبار (يُستدعى من MainActivity)
    fun initializeWithTestType(testType: GsTestType) {
        _uiState.update {
            it.copy(
                selectedTestType = testType,
                // مسح البيانات عند التغيير المبدئي (اختياري)
                fineSoilData = GsFineSoilData(),
                coarseSoilData = GsCoarseSoilData(),
                result = null,
                testInfo = TestInfo()
            )
        }
    }

    // تحميل تقرير موجود للتعديل
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SpecificGravityUiState() // إعادة تعيين للحالة الافتراضية
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getSpecificGravityReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        selectedTestType = report.testType,
                        fineSoilData = report.fineSoilData ?: GsFineSoilData(),
                        coarseSoilData = report.coarseSoilData ?: GsCoarseSoilData(),
                        result = report.result,
                        currentReportId = report.id,
                        isLoading = false
                    )
                }
            } ?: run {
                _userMessage.emit(R.string.error_loading_report) // إرسال معرف المورد
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- دوال تحديث الحالة ---
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onTestTypeChange(type: GsTestType) { _uiState.update { it.copy(selectedTestType = type, result = null) } } // مسح النتيجة عند تغيير النوع
    fun onFineDataChange(data: GsFineSoilData) { _uiState.update { it.copy(fineSoilData = data) } }
    fun onCoarseDataChange(data: GsCoarseSoilData) { _uiState.update { it.copy(coarseSoilData = data) } }

    // --- الحساب الرئيسي ---
    fun calculate() {
        val state = _uiState.value
        val gsResult = when (state.selectedTestType) {
            GsTestType.FINE_SOIL -> SpecificGravityCalculator.calculateFineSoil(state.fineSoilData)
            GsTestType.COARSE_AGG -> SpecificGravityCalculator.calculateCoarseSoil(state.coarseSoilData)
        }

        if (gsResult == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) } // إرسال معرف المورد
            _uiState.update { it.copy(result = null) } // مسح النتيجة عند الخطأ
        } else {
            _uiState.update { it.copy(result = gsResult) }
        }
    }

    // --- تحميل بيانات مثال ---
    // --- (تصحيح) إزالة معامل context ---
    fun loadExampleData() {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            val state = _uiState.value
            when (state.selectedTestType) {
                GsTestType.FINE_SOIL -> {
                    val example = GsExampleDataGenerator.generateFine()
                    _uiState.update {
                        it.copy(
                            fineSoilData = example.data,
                            testInfo = it.testInfo.copy(sampleDescription = "Example: Fine Soil (Silt)"), // وصف عام
                            result = null
                        )
                    }
                }
                GsTestType.COARSE_AGG -> {
                    val example = GsExampleDataGenerator.generateCoarse()
                    _uiState.update {
                        it.copy(
                            coarseSoilData = example.data,
                            testInfo = it.testInfo.copy(sampleDescription = "Example: Coarse Aggregate (Gravel)"), // وصف عام
                            result = null
                        )
                    }
                }
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute) // إرسال معرف المورد
        }
    }

    // --- حفظ التقرير ---
    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val state = _uiState.value
        if (state.result == null || state.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) } // إرسال معرف المورد
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = SpecificGravityReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = state.testInfo,
                        testType = state.selectedTestType,
                        // حفظ البيانات الصحيحة بناءً على النوع
                        fineSoilData = if (state.selectedTestType == GsTestType.FINE_SOIL) state.fineSoilData else null,
                        coarseSoilData = if (state.selectedTestType == GsTestType.COARSE_AGG) state.coarseSoilData else null,
                        result = state.result
                    )
                    repository.saveSpecificGravityReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved) // إرسال معرف المورد
            } catch (e: Exception) {
                Log.e("GsViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report) // إرسال معرف المورد
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
