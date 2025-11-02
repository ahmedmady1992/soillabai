package com.example.soillab.cbr

import android.content.Context
import android.util.Log // استيراد Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.github.mikephil.charting.data.Entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

// --- حالة واجهة CBR ---
data class CBRUiState(
    val parameters: CBRTestParameters = CBRTestParameters(),
    val penetrationInput: String = "",
    val dialReadingInput: String = "",
    val points: List<CBRDataPoint> = emptyList(),
    val correctedPoints: List<CBRDataPoint>? = null,
    val result: CBRCalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val requiredCbr: String = "",
    val highlightedValue: String? = null
)

// --- ViewModel لـ CBR ---
class CBRViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CBRUiState())
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لمعرفات الموارد ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = CBRUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getCBRReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        parameters = report.testParameters,
                        points = report.points,
                        correctedPoints = report.correctedPoints,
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

    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val state = _uiState.value
        if (state.result == null || state.parameters.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) } // إرسال معرف المورد
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = CBRReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testParameters = state.parameters,
                        points = state.points,
                        correctedPoints = state.correctedPoints,
                        result = state.result
                    )
                    repository.saveCBRReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved) // إرسال معرف المورد
            } catch (e: Exception) {
                Log.e("CBRViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report) // إرسال معرف المورد
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onParamsChange(newParams: CBRTestParameters) = _uiState.update { it.copy(parameters = newParams) }
    fun onPenetrationChange(input: String) = _uiState.update { it.copy(penetrationInput = input) }
    fun onDialReadingChange(input: String) = _uiState.update { it.copy(dialReadingInput = input) }
    fun onRequiredCbrChange(input: String) = _uiState.update { it.copy(requiredCbr = input) }
    fun onTestPurposeChange(purpose: TestPurpose) {
        _uiState.update { it.copy(parameters = it.parameters.copy(testPurpose = purpose)) }
    }


    fun addPoint() {
        viewModelScope.launch {
            val pen = _uiState.value.penetrationInput.toDoubleOrNull()
            val dialReading = _uiState.value.dialReadingInput.toDoubleOrNull()
            val factor = _uiState.value.parameters.provingRingFactor.toDoubleOrNull()
            if (pen == null || dialReading == null || factor == null || factor == 0.0) {
                _userMessage.emit(R.string.error_invalid_numbers) // (استخدام معرف نص عام)
                return@launch
            }
            val load = dialReading * factor
            val newPoint = CBRDataPoint(penetration = pen, load = load)
            _uiState.update { state ->
                val updatedPoints = (state.points + newPoint).sortedBy { it.penetration }
                state.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = "", result = null, correctedPoints = null)
            }
        }
    }

    fun removePoint(point: CBRDataPoint) {
        _uiState.update { state ->
            state.copy(points = state.points - point, result = null, correctedPoints = null)
        }
    }

    fun computeCBR() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.points.size < 2) {
                _userMessage.emit(R.string.error_at_least_two_points)
                return@launch
            }
            val (calculationResult, corrected) = CBRCalculator.calculate(state.points, state.parameters)
            if (calculationResult == null) {
                _userMessage.emit(R.string.error_insufficient_range)
                _uiState.update { it.copy(correctedPoints = corrected) }
                return@launch
            }
            _uiState.update { it.copy(result = calculationResult, correctedPoints = corrected) }
        }
    }

    fun onChartValueSelected(entry: Entry?) {
        if (entry == null) {
            _uiState.update { it.copy(highlightedValue = null) }
            return
        }
        val message = String.format(Locale.US, "Pen: %.2f mm, Load: %.3f kN", entry.x, entry.y)
        _uiState.update { it.copy(highlightedValue = message) }
    }

    // --- (تصحيح) إبقاء context هنا فقط لجلب نص الوصف ---
    fun loadExampleData(context: Context) {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            val example = CBRExampleDataGenerator.generate()
            // --- (تصحيح جذري) إصلاح تحديث testInfo ---
            _uiState.update {
                it.copy(
                    points = example.points,
                    parameters = it.parameters.copy( // 1. ابدأ بـ parameters الحالية
                        testInfo = it.parameters.testInfo.copy( // 2. احتفظ بـ testInfo
                            sampleDescription = context.getString(example.descriptionResId) // 3. قم بتحديث الوصف فقط
                        )
                    ),
                    result = null,
                    correctedPoints = null
                )
            }
            // --- نهاية التصحيح ---
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }
}

