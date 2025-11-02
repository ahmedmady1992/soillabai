package com.example.soillab.fielddensity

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

// --- حالة واجهة المخروط الرملي ---
data class SandConeUiState(
    val testInfo: TestInfo = TestInfo(),
    val calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    val fieldTestData: SandConeFieldData = SandConeFieldData(),
    val availableProctorReports: List<ProctorReport> = emptyList(),
    val selectedProctorReport: ProctorReport? = null,
    val manualMdd: String = "", // <-- تمت الإضافة في التعديلات السابقة
    val result: SandConeResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null
)

// --- ViewModel للمخروط الرملي ---
class SandConeViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لمعرفات الموارد ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    init {
        loadProctorReports()
    }

    private fun loadProctorReports() {
        viewModelScope.launch {
            repository.proctorReports.collect { reports ->
                _uiState.update { it.copy(availableProctorReports = reports) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }
    fun onCalibrationDataChange(newData: SandConeCalibrationData) {
        _uiState.update { it.copy(calibrationData = newData) }
        calculate() // إعادة الحساب عند تغيير بيانات المعايرة
    }
    fun onFieldDataChange(newData: SandConeFieldData) {
        _uiState.update { it.copy(fieldTestData = newData) }
        calculate() // إعادة الحساب عند تغيير بيانات الحقل
    }

    fun onManualMddChange(mdd: String) {
        _uiState.update { it.copy(manualMdd = mdd) }
        calculate() // إعادة الحساب عند تغيير MDD اليدوي
    }

    fun onProctorReportSelected(report: ProctorReport?) {
        _uiState.update { it.copy(selectedProctorReport = report, manualMdd = "") } // مسح MDD اليدوي عند اختيار تقرير
        calculate() // إعادة الحساب
    }

    fun calculate() {
        val state = _uiState.value
        // تحديد MDD المستخدم: إما من التقرير المحدد، أو المدخل يدويًا
        val mddToUse = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
            ?: state.manualMdd.toDoubleOrNull()

        val result = SandConeCalculator.calculate(
            state.calibrationData,
            state.fieldTestData,
            mddToUse // تمرير القيمة المحددة
        )
        _uiState.update { it.copy(result = result) }
    }

    // --- (تصحيح) إبقاء context هنا فقط لجلب نص الوصف ---
    fun loadExampleData(context: Context) {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            val example = SandConeExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    calibrationData = example.calibrationData,
                    fieldTestData = example.fieldTestData,
                    testInfo = it.testInfo.copy(sampleDescription = context.getString(example.descriptionResId)), // استخدام context لجلب النص
                    result = null,
                    selectedProctorReport = null, // مسح التحديدات
                    manualMdd = "" // مسح القيمة اليدوية
                )
            }
            calculate() // حساب النتيجة للمثال
            _userMessage.emit(R.string.example_data_loaded) // إرسال معرف المورد
        }
    }

    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val state = _uiState.value
        // التحقق من وجود نتيجة ومعلومات أساسية
        if (state.result == null || state.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) } // إرسال معرف المورد
            return
        }

        // التحقق من وجود MDD (سواء من تقرير أو يدوي) إذا كانت النسبة المئوية مطلوبة
        if (state.result.compactionPercentage == null && (state.selectedProctorReport == null && state.manualMdd.isBlank())) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_compute_mdd) } // إرسال معرف المورد
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    // التأكد من حفظ MDD المستخدم في الحساب داخل كائن النتيجة (إذا لم يكن كذلك بالفعل)
                    val resultToSave = state.result.copy(
                        proctorMDD = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
                            ?: state.manualMdd.toDoubleOrNull()
                            ?: state.result.proctorMDD // الاحتفاظ بالقيمة القديمة إذا لم يتغير شيء
                    )

                    val report = SandConeReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = state.testInfo,
                        calibrationData = state.calibrationData,
                        fieldTestData = state.fieldTestData,
                        selectedProctorId = state.selectedProctorReport?.id, // حفظ معرف التقرير المرتبط
                        result = resultToSave // حفظ النتيجة المحدثة
                    )
                    repository.saveSandConeReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved) // إرسال معرف المورد
            } catch (e: Exception) {
                Log.e("SandConeViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report) // إرسال معرف المورد
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SandConeUiState()
            loadProctorReports() // التأكد من تحميل قائمة بروكتور
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getSandConeReportById(reportId)?.let { report ->
                // جلب تقرير بروكتور المرتبط (إن وجد)
                val proctorReport = report.selectedProctorId?.let { pId ->
                    repository.getProctorReportById(pId)
                }

                // تحديد ما إذا كان MDD يدويًا (إذا لم يكن هناك تقرير مرتبط ولكن توجد قيمة MDD)
                val manualMdd = if (proctorReport == null && report.result?.proctorMDD != null) {
                    String.format(Locale.US, "%.3f", report.result?.proctorMDD)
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
                        manualMdd = manualMdd, // تعبئة القيمة اليدوية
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
}

