package com.example.soillab.cbr

import android.content.Context
import android.util.Log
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
    val highlightedValue: String? = null,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel لـ CBR ---
class CBRViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(CBRUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // هذا يعني إنشاء تقرير جديد
            _uiState.value = CBRUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getCBRReportById(reportId)
            if (report != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        parameters = report.testParameters,
                        points = report.points,
                        correctedPoints = report.correctedPoints,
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

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     */
    fun saveReport() {
        val state = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (state.result == null || (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                // 🟢 (جديد) إذا لم يتم إدخال بيانات يدوية ولم يتم الربط، اطلب الربط
                if (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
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
                    val report = CBRReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testParameters = state.parameters,
                        points = state.points,
                        correctedPoints = state.correctedPoints,
                        result = state.result
                    )
                    repository.saveCBRReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("CBRViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // 🟢 (تعديل) تحديث معلومات العينة
    fun onParamsChange(newParams: CBRTestParameters) {
        val currentBorehole = _uiState.value.selectedBorehole
        var updatedParams = newParams

        // إذا كانت الجسّة مربوطة، لا تسمح بتغيير boreholeNo يدوياً
        if (currentBorehole != null) {
            updatedParams = newParams.copy(
                testInfo = newParams.testInfo.copy(
                    boreholeNo = currentBorehole.name
                )
            )
        }
        _uiState.update { it.copy(parameters = updatedParams) }
    }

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
                _userMessage.emit(R.string.error_invalid_numbers)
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
            val (calculationResult, corrected) = SoilLogic.CBRCalculator.calculate(state.points, state.parameters)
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

    // 🟢 (تصحيح) إزالة Context من الدالة
    fun loadExampleData() {
        viewModelScope.launch {
            val example = SoilLogic.CBRExampleDataGenerator.generate()

            // 🟢 استخدام نص عام بدلاً من context.getString
            val description = when (example.descriptionResId) {
                R.string.example_desc_cbr_good_subbase -> "Example: Good quality sub-base"
                R.string.example_desc_cbr_soft_clay -> "Example: Soft clay subgrade"
                else -> "Example: Material requiring correction"
            }

            _uiState.update {
                it.copy(
                    points = example.points,
                    parameters = it.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            sampleDescription = description
                        )
                    ),
                    result = null,
                    correctedPoints = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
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
                parameters = it.parameters.copy(
                    testInfo = it.parameters.testInfo.copy(
                        boreholeNo = borehole.name,
                        sampleNo = ""
                    )
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                parameters = it.parameters.copy(
                    testInfo = it.parameters.testInfo.copy(
                        boreholeNo = "",
                        sampleNo = ""
                    )
                )
            )
        }
    }
}