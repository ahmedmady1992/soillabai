package com.example.soillab.fielddensity

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.proctor.ProctorReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

// --- حالة واجهة المخروط الرملي ---
data class SandConeUiState(
    val testInfo: TestInfo = TestInfo(),
    val calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    val fieldTestData: SandConeFieldData = SandConeFieldData(),
    val availableProctorReports: List<ProctorReport> = emptyList(),
    val selectedProctorReport: ProctorReport? = null,
    val manualMdd: String = "",
    val result: SandConeResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel للمخروط الرملي ---
class SandConeViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()


    init {
        loadProctorReports()
    }

    private fun loadProctorReports() {
        viewModelScope.launch {
            // 🟢 (ملاحظة: هذا سيجلب جميع التقارير، يمكن فلترته لاحقاً حسب المشروع إذا لزم الأمر)
            repository.proctorReports.collect { reports ->
                _uiState.update { it.copy(availableProctorReports = reports) }
            }
        }
    }

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SandConeUiState(availableProctorReports = _uiState.value.availableProctorReports) // 🟢 الحفاظ على قائمة بروكتور
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getSandConeReportById(reportId)
            if (report != null) {
                // جلب تقرير بروكتور المرتبط (إن وجد)
                val proctorReport = report.selectedProctorId?.let { pId ->
                    repository.getProctorReportById(pId)
                }

                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                val manualMdd = if (proctorReport == null) {
                    report.result?.proctorMDD?.let { mdd ->
                        String.format(Locale.US, "%.3f", mdd)
                    } ?: ""
                } else {
                    ""
                }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        calibrationData = report.calibrationData,
                        fieldTestData = report.fieldTestData,
                        result = report.result,
                        selectedProctorReport = proctorReport,
                        manualMdd = manualMdd,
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

    fun onCalibrationDataChange(newData: SandConeCalibrationData) {
        _uiState.update { it.copy(calibrationData = newData) }
        calculate()
    }
    fun onFieldDataChange(newData: SandConeFieldData) {
        _uiState.update { it.copy(fieldTestData = newData) }
        calculate()
    }
    fun onManualMddChange(mdd: String) {
        _uiState.update { it.copy(manualMdd = mdd) }
        calculate()
    }
    fun onProctorReportSelected(report: ProctorReport?) {
        _uiState.update { it.copy(selectedProctorReport = report, manualMdd = "") }
        calculate()
    }

    fun calculate() {
        val state = _uiState.value
        // تحديد MDD المستخدم: إما من التقرير المحدد، أو المدخل يدويًا
        val mddToUse = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
            ?: state.manualMdd.toDoubleOrNull()

        val result = SandConeCalculator.calculate(
            state.calibrationData,
            state.fieldTestData,
            mddToUse
        )
        _uiState.update { it.copy(result = result) }
    }

    // --- تحميل وحفظ ---
    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val example = SandConeExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    calibrationData = example.calibrationData,
                    fieldTestData = example.fieldTestData,
                    // 🟢 (تصحيح) استخدام نص عام
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Field Density Test (Good Compaction)"),
                    result = null,
                    selectedProctorReport = null,
                    manualMdd = ""
                )
            }
            calculate()
            _userMessage.emit(R.string.example_data_loaded)
        }
    }

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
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

        // 🟢 (تصحيح) استخدام ?. للوصول الآمن إلى state.result
        if (state.result?.compactionPercentage == null && (state.selectedProctorReport == null && state.manualMdd.isBlank())) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_compute_mdd) }
            return
        }

        // 🟢 (جديد) تحديد الـ ID للجسّة
        val linkedBoreholeId = state.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    // 1. التأكد من حفظ MDD المستخدم في الحساب داخل كائن النتيجة
                    // 🟢 (تصحيح) استخدام ?. للوصول الآمن إلى state.result
                    val resultToSave = state.result?.copy(
                        proctorMDD = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
                            ?: state.manualMdd.toDoubleOrNull()
                            ?: state.result?.proctorMDD // الاحتفاظ بالقيمة القديمة إذا لم يتغير شيء
                    )

                    val report = SandConeReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        calibrationData = state.calibrationData,
                        fieldTestData = state.fieldTestData,
                        selectedProctorId = state.selectedProctorReport?.id,
                        result = resultToSave // حفظ النتيجة المحدثة
                    )
                    repository.saveSandConeReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SandConeViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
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