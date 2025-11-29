package com.example.soillab.cbr

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.project.Borehole // Corrected import
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.ui.navigation.AppScreen
import com.github.mikephil.charting.data.Entry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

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
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class CBRViewModel @Inject constructor(
    private val cbrRepository: CbrRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(CBRUiState())
    val uiState: StateFlow<CBRUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            // محاولة جلب بيانات الجسة لتعبئة الهيدر تلقائياً
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null

            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    parameters = it.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            boreholeNo = borehole?.boreholeName ?: "" // Corrected .name
                        )
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        // 🟢 (إضافة) التحقق من أن المعرف غير فارغ قبل استدعاء المستودع
        if (reportId.isNullOrBlank()) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_loading_report)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // الآن نمرر reportId بثقة لأنه تم التحقق منه
            val report = cbrRepository.getReportById(reportId)
            if (report != null) {
                // جلب الجسّة المرتبطة
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        parameters = report.testParameters,
                        points = report.points,
                        correctedPoints = report.correctedPoints,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحديث البيانات ---

    fun onParamsChange(newParams: CBRTestParameters) {
        val currentBorehole = _uiState.value.selectedBorehole
        var updatedParams = newParams

        // إذا كانت الجسّة مربوطة، لا تسمح بتغيير boreholeNo يدوياً
        if (currentBorehole != null) {
            updatedParams = newParams.copy(
                testInfo = newParams.testInfo.copy(
                    boreholeNo = currentBorehole.boreholeName // Corrected .name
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

    // --- الحساب ---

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

    // --- تفاعل الرسم البياني ---

    fun onChartValueSelected(entry: Entry?) {
        if (entry == null) {
            _uiState.update { it.copy(highlightedValue = null) }
            return
        }
        val message = String.format(Locale.US, "Pen: %.2f mm, Load: %.3f kN", entry.x, entry.y)
        _uiState.update { it.copy(highlightedValue = message) }
    }

    // --- الحفظ والتحميل ---

    fun saveReport() {
        val state = _uiState.value

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // التحقق من الربط
        if (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId // Corrected .id

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val report = CBRReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testParameters = state.parameters,
                    points = state.points,
                    correctedPoints = state.correctedPoints,
                    result = state.result
                )
                cbrRepository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "CBR @ 2.5mm: ${String.format(Locale.US, "%.1f", state.result.finalCbrValue)}%"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.CBR_TEST.name,
                    sampleNo = report.testParameters.testInfo.sampleNo,
                    testDate = report.testParameters.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("CBRViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun getCurrentReport(): CBRReport? {
        val state = _uiState.value
        // Only return a report if results are available
        return if (state.result != null) {
            CBRReport(
                id = state.currentReportId ?: UUID.randomUUID().toString(),
                boreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId, // Corrected .id
                testParameters = state.parameters,
                points = state.points,
                correctedPoints = state.correctedPoints,
                result = state.result
            )
        } else {
            null
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = CBRExampleDataGenerator.generate()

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

    // --- إدارة الربط ---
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
                        boreholeNo = borehole.boreholeName, // Corrected .name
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
