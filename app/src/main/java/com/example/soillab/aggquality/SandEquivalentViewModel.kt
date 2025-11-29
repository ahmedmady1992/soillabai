package com.example.soillab.aggquality

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggquality.repo.AggQualityRepository
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.ceil

data class SandEquivalentUiState(
    val report: SandEquivalentReport = SandEquivalentReport(data = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1)))),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class SandEquivalentViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandEquivalentReport, SandEquivalentUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SandEquivalentUiState())
    val uiState: StateFlow<SandEquivalentUiState> = _uiState.asStateFlow()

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
                        report = SandEquivalentReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo,
                            data = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1)))
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getSandEquivalentReport(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName,
                        projectName = project.projectName,
                        clientName = project.clientName ?: "",
                        location = project.location ?: ""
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
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName
                    )
                )
            )
        }
    }

    fun onDataChange(newData: SandEquivalentData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }

    fun addReading() {
        _uiState.update { state ->
            val currentReadings = state.report.data.readings.toMutableList()
            if (currentReadings.size < 3) {
                val nextId = (currentReadings.maxOfOrNull { it.id } ?: 0) + 1
                val updatedData = state.report.data.copy(readings = currentReadings + SandEquivalentReading(id = nextId))
                state.copy(report = state.report.copy(data = updatedData, result = null), isCalculated = false)
            } else {
                state // No change if already 3 readings
            }
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val currentReadings = state.report.data.readings.toMutableList()
            if (currentReadings.size > 1) {
                val updatedData = state.report.data.copy(readings = currentReadings.filter { it.id != id })
                state.copy(report = state.report.copy(data = updatedData, result = null), isCalculated = false)
            } else {
                state // No change if only one reading left
            }
        }
    }

    fun onReadingChange(id: Int, clay: String, sand: String) {
        _uiState.update { state ->
            val currentReadings = state.report.data.readings.map {
                if (it.id == id) it.copy(clayReading = clay, sandReading = sand) else it
            }
            val updatedData = state.report.data.copy(readings = currentReadings)
            state.copy(report = state.report.copy(data = updatedData, result = null), isCalculated = false)
        }
    }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = AggregateQualityCalculator.calculateSandEquivalent(report.data)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: SandEquivalentReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val reportedValue = ceil(result.averageResult).toInt()
        val summaryText = "SE Value: $reportedValue%"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.SAND_EQUIVALENT_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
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
            repository.saveSandEquivalentReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
