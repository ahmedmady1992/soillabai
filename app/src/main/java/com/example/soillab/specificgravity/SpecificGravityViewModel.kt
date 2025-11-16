package com.example.soillab.specificgravity

import android.content.Context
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
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel للوزن النوعي ---
class SpecificGravityViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // تهيئة الشاشة بنوع الاختبار (يُستدعى من MainActivity)
    fun initializeWithTestType(testType: GsTestType) {
        _uiState.update {
            it.copy(
                selectedTestType = testType,
                fineSoilData = GsFineSoilData(),
                coarseSoilData = GsCoarseSoilData(),
                result = null,
                testInfo = TestInfo(),
                selectedBorehole = null, // 🟢 (إضافة)
                currentReportId = null // 🟢 (إضافة)
            )
        }
    }

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // هذا يعني إنشاء تقرير جديد
            _uiState.value = SpecificGravityUiState() // إعادة تعيين للحالة الافتراضية
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getSpecificGravityReportById(reportId)
            if (report != null) {
                var linkedBorehole: Borehole? = null
                // إذا كان التقرير مربوطاً، اجلب بيانات الجسّة
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        selectedTestType = report.testType,
                        fineSoilData = report.fineSoilData ?: GsFineSoilData(),
                        coarseSoilData = report.coarseSoilData ?: GsCoarseSoilData(),
                        result = report.result,
                        currentReportId = report.id,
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

    // --- دوال تحديث الحالة ---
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

    fun onTestTypeChange(type: GsTestType) { _uiState.update { it.copy(selectedTestType = type, result = null) } } // مسح النتيجة عند تغيير النوع
    fun onFineDataChange(data: GsFineSoilData) { _uiState.update { it.copy(fineSoilData = data) } }
    fun onCoarseDataChange(data: GsCoarseSoilData) { _uiState.update { it.copy(coarseSoilData = data) } }

    // --- الحساب الرئيسي ---
    fun calculate() {
        val state = _uiState.value
        val gsResult = when (state.selectedTestType) {
            GsTestType.FINE_SOIL -> SoilLogic.SpecificGravityCalculator.calculateFineSoil(state.fineSoilData)
            GsTestType.COARSE_AGG -> SoilLogic.SpecificGravityCalculator.calculateCoarseSoil(state.coarseSoilData)
        }

        if (gsResult == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null) }
        } else {
            _uiState.update { it.copy(result = gsResult) }
        }
    }

    // --- تحميل بيانات مثال ---
    // 🟢 (تحديث) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val state = _uiState.value
            when (state.selectedTestType) {
                GsTestType.FINE_SOIL -> {
                    val example = SoilLogic.GsExampleDataGenerator.generateFine()
                    _uiState.update {
                        it.copy(
                            fineSoilData = example.data,
                            // 🟢 (تحديث) استخدام نص عام
                            testInfo = it.testInfo.copy(sampleDescription = "Example: Fine Soil (Silt)"),
                            result = null
                        )
                    }
                }
                GsTestType.COARSE_AGG -> {
                    val example = SoilLogic.GsExampleDataGenerator.generateCoarse()
                    _uiState.update {
                        it.copy(
                            coarseSoilData = example.data,
                            // 🟢 (تحديث) استخدام نص عام
                            testInfo = it.testInfo.copy(sampleDescription = "Example: Coarse Aggregate (Gravel)"),
                            result = null
                        )
                    }
                }
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     * ستستخدم الـ boreholeId من الحالة (State) إذا كان موجوداً.
     */
    fun saveReport() {
        val state = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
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
                val reportId = withContext(Dispatchers.IO) {
                    val report = SpecificGravityReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        testType = state.selectedTestType,
                        fineSoilData = if (state.selectedTestType == GsTestType.FINE_SOIL) state.fineSoilData else null,
                        coarseSoilData = if (state.selectedTestType == GsTestType.COARSE_AGG) state.coarseSoilData else null,
                        result = state.result
                    )
                    repository.saveSpecificGravityReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("GsViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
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