package com.example.soillab.cbr

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.github.mikephil.charting.data.Entry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

// --- CBR UI State ---
data class CBRUiState(
    val report: CBRReport = CBRReport(),
    val isLoading: Boolean = false,
    val penetrationInput: String = "",
    val dialReadingInput: String = "",
    val highlightedValue: String? = null
)

@HiltViewModel
class CBRViewModel @Inject constructor(
    private val cbrRepository: CbrRepository,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<CBRReport, CBRUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(CBRUiState())
    val uiState: StateFlow<CBRUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = CBRReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testParameters = CBRTestParameters(testInfo = newInfo)
                        ),
                        isLoading = false
                    )
                }
            } else {
                cbrRepository.getReportById(reportId)?.let { report ->
                    _uiState.update {
                        it.copy(report = report, isLoading = false)
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onParamsChange(newParams: CBRTestParameters) {
        _uiState.update { it.copy(report = it.report.copy(testParameters = newParams)) }
    }
    
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { state ->
            val updatedParams = state.report.testParameters.copy(testInfo = newInfo)
            state.copy(report = state.report.copy(testParameters = updatedParams))
        }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testParameters = it.report.testParameters.copy(
                        testInfo = it.report.testParameters.testInfo.copy(
                            boreholeId = borehole.boreholeId.toString(),
                            boreholeNo = borehole.boreholeName,
                            projectName = project.projectName,
                            clientName = project.clientName ?: "",
                            location = project.location ?: ""
                        )
                    )
                )
            )
        }
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testParameters = it.report.testParameters.copy(
                        testInfo = it.report.testParameters.testInfo.copy(
                            boreholeId = borehole.boreholeId.toString(),
                            boreholeNo = borehole.boreholeName
                        )
                    )
                )
            )
        }
    }

    fun onPenetrationChange(input: String) = _uiState.update { it.copy(penetrationInput = input) }
    fun onDialReadingChange(input: String) = _uiState.update { it.copy(dialReadingInput = input) }

    fun addPoint() {
        viewModelScope.launch {
            val state = _uiState.value
            val pen = state.penetrationInput.toDoubleOrNull()
            val dialReading = state.dialReadingInput.toDoubleOrNull()
            val factor = state.report.testParameters.provingRingFactor.toDoubleOrNull()

            if (pen == null || dialReading == null || factor == null || factor == 0.0) {
                _userMessage.emit(R.string.error_invalid_numbers)
                return@launch
            }

            val loadValue = dialReading * factor
            val newPoint = CBRDataPoint(penetration = pen, load = loadValue)

            _uiState.update {
                val updatedPoints = (it.report.points + newPoint).sortedBy { p -> p.penetration }
                it.copy(
                    report = it.report.copy(points = updatedPoints, result = null, correctedPoints = null),
                    penetrationInput = "",
                    dialReadingInput = ""
                )
            }
        }
    }

    fun removePoint(point: CBRDataPoint) {
        _uiState.update {
            val updatedPoints = it.report.points - point
            it.copy(report = it.report.copy(points = updatedPoints, result = null, correctedPoints = null))
        }
    }
    //endregion

    fun computeCBR() {
        viewModelScope.launch {
            val report = _uiState.value.report
            if (report.points.size < 2) {
                _userMessage.emit(R.string.error_at_least_two_points)
                return@launch
            }
            val (calculationResult, corrected) = CBRCalculator.calculate(report.points, report.testParameters)
            if (calculationResult == null) {
                _userMessage.emit(R.string.error_insufficient_range)
                _uiState.update { it.copy(report = it.report.copy(correctedPoints = corrected)) }
                return@launch
            }
            _uiState.update { it.copy(report = it.report.copy(result = calculationResult, correctedPoints = corrected)) }
        }
    }
    
    fun onChartValueSelected(entry: Entry?) {
        val message = entry?.let { String.format(Locale.US, "Pen: %.2f mm, Load: %.3f kN", it.x, it.y) }
        _uiState.update { it.copy(highlightedValue = message) }
    }

    override fun createSummary(report: CBRReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "CBR Value: ${String.format(Locale.US, "%.1f", result.finalCbrValue)}%"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.CBR_TEST.name,
            sampleNo = report.testParameters.testInfo.sampleNo,
            testDate = report.testParameters.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        executeSave(reportToSave) {
            cbrRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadExampleData() {
        // Implement if needed
        viewModelScope.launch { _userMessage.emit(R.string.feature_under_development) }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        // Implement if needed
    }
}
