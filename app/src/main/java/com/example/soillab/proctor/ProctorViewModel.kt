package com.example.soillab.proctor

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

// --- حالة واجهة بروكتور ---
data class ProctorUiState(
    val parameters: ProctorTestParameters = ProctorTestParameters(),
    val points: List<ProctorDataPoint> = emptyList(),
    val result: ProctorResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    // بيانات إدخال النقطة الحالية
    val currentWetSoilMold: String = "",
    val currentMoisture: String = "",
    // بيانات محاكي الدمك الميداني
    val fieldMoistureInput: String = "",
    val requiredCompactionInput: String = "95", // افتراضي 95%
    // حالة الحاسبة المنبثقة
    val isCalculatorOpen: Boolean = false
)

// --- ViewModel لاختبار بروكتور ---
class ProctorViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // --- دوال تحديث الحالة ---
    fun onParamsChange(newParams: ProctorTestParameters) {
        _uiState.update { it.copy(parameters = newParams) }
        // إعادة الحساب إذا كانت النتائج موجودة (لتحديث منحنى ZAV)
        if (_uiState.value.result != null) calculateProctor()
    }

    fun onTestTypeChange(testType: ProctorTestType) {
        _uiState.update { it.copy(parameters = it.parameters.copy(testType = testType)) }
    }

    fun onWetSoilMoldChange(input: String) { _uiState.update { it.copy(currentWetSoilMold = input) } }
    fun onMoistureChange(input: String) { _uiState.update { it.copy(currentMoisture = input) } }

    fun onFieldMoistureChange(input: String) {
        _uiState.update { it.copy(fieldMoistureInput = input) }
        // استدعاء الدالة بعد التحديث باستخدام .value للوصول للحالة المحدثة
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, input, currentState.requiredCompactionInput)
    }

    fun onRequiredCompactionChange(input: String) {
        _uiState.update { it.copy(requiredCompactionInput = input) }
        // استدعاء الدالة بعد التحديث باستخدام .value للوصول للحالة المحدثة
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, currentState.fieldMoistureInput, input)
    }

    fun showMoistureCalculator(show: Boolean) { _uiState.update { it.copy(isCalculatorOpen = show) } }

    // --- إضافة وحذف النقاط ---
    fun addPoint() {
        val state = _uiState.value
        val moldWeight = state.parameters.moldWeight.toDoubleOrNull()
        val moldVolume = state.parameters.moldVolume.toDoubleOrNull()
        val wetSoilMold = state.currentWetSoilMold.toDoubleOrNull()
        val moisture = state.currentMoisture.toDoubleOrNull()

        if (moldWeight == null || moldVolume == null || moldVolume == 0.0 || wetSoilMold == null || moisture == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val wetSoil = wetSoilMold - moldWeight
        if (wetSoil <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) } // خطأ منطقي
            return
        }

        val wetDensity = wetSoil / moldVolume // g/cm³
        val dryDensity = wetDensity / (1 + moisture / 100.0)

        val newPoint = ProctorDataPoint(
            moistureContent = moisture,
            wetDensity = wetDensity,
            dryDensity = dryDensity
        )

        _uiState.update {
            it.copy(
                points = (it.points + newPoint).sortedBy { p -> p.moistureContent },
                currentWetSoilMold = "", // مسح الحقول
                currentMoisture = "",
                result = null // مسح النتائج القديمة عند إضافة نقطة
            )
        }
    }

    fun removePoint(point: ProctorDataPoint) {
        _uiState.update {
            it.copy(
                points = it.points - point,
                result = null // مسح النتائج عند حذف نقطة
            )
        }
    }

    // --- الحساب الرئيسي ---
    fun calculateProctor() {
        val state = _uiState.value
        if (state.points.size < 3) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_three_points_proctor) }
            return
        }

        val result = ProctorCalculator.calculate(state.points, state.parameters)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
            return
        }

        _uiState.update { it.copy(result = result) }
        // تحديث المحاكاة الميدانية بالنتائج الجديدة
        updateFieldSimulation(result, state.fieldMoistureInput, state.requiredCompactionInput)
    }

    // --- تحديث المحاكاة الميدانية ---
    private fun updateFieldSimulation(result: ProctorResult?, fieldMc: String, reqComp: String) {
        if (result == null) return // لا يمكن التحديث بدون نتائج

        val mc = fieldMc.toDoubleOrNull()
        val req = reqComp.toDoubleOrNull()

        val achievableDensity = mc?.let {
            ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it)
        }

        // (تعديل) استدعاء الدالة المحدثة التي ترجع MoistureRange?
        val compactionBand = req?.let {
            ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, result.maxDryDensity, it)
        }

        _uiState.update {
            it.copy(
                result = it.result?.copy(
                    achievableDryDensity = achievableDensity,
                    compactionBand = compactionBand // (تعديل) تعيين MoistureRange?
                )
            )
        }
    }

    // --- تحميل وحفظ ---
    fun loadExampleData() {
        viewModelScope.launch {
            val example = ProctorExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    parameters = example.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            sampleDescription = "Example: ${example.parameters.testType.name}"
                        )
                    ),
                    points = example.points,
                    result = null,
                    currentWetSoilMold = "",
                    currentMoisture = ""
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || state.parameters.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = ProctorReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        parameters = state.parameters,
                        result = state.result
                    )
                    repository.saveProctorReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("ProctorViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = ProctorUiState()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getProctorReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        parameters = report.parameters,
                        points = report.result?.points ?: emptyList(), // استعادة النقاط
                        result = report.result, // استعادة النتائج
                        currentReportId = report.id,
                        isLoading = false,
                        currentWetSoilMold = "",
                        currentMoisture = "",
                        fieldMoistureInput = "",
                        requiredCompactionInput = "95"
                    )
                }
            } ?: run {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}

