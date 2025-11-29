package com.example.soillab.aggregate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregatePropertiesRepository
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class AggregateSgUiState(
    val report: AggregateSgReport = AggregateSgReport(),
    val isLoading: Boolean = false
)

@HiltViewModel
class AggregateSgViewModel @Inject constructor(
    private val repository: AggregatePropertiesRepository,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AggregateSgReport, AggregateSgUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(AggregateSgUiState())
    val uiState: StateFlow<AggregateSgUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _project = MutableStateFlow<Project?>(null)
    val project = _project.asStateFlow()

    init {
        loadInitialData()
        loadProject()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = AggregateSgReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = safeBoreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getSgReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun loadProject() {
        viewModelScope.launch {
            borehole.collect { bh ->
                bh?.let {
                    _project.value = projectDao.getProjectById(it.projectId)
                }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) } }
    fun onTestTypeChange(type: AggregateSgTestType) {
        _uiState.update { it.copy(report = it.report.copy(testType = type, result = null)) }
        calculateSg()
    }
    fun onCoarseInputChanged(dry: String, ssd: String, sub: String) {
        _uiState.update { it.copy(report = it.report.copy(data = it.report.data.copy(coarseDryMass = dry, coarseSsdMass = ssd, coarseSubmergedMass = sub), result = null)) }
        calculateSg()
    }
    fun onFineInputChanged(dry: String, pycWater: String, pycSoilWater: String, ssd: String) {
        _uiState.update { it.copy(report = it.report.copy(data = it.report.data.copy(fineDryMass = dry, pycnometerWaterMass = pycWater, pycnometerSampleWaterMass = pycSoilWater, fineSsdMass = ssd), result = null)) }
        calculateSg()
    }
    //endregion

    fun loadExampleData() {
        viewModelScope.launch {
            val currentType = _uiState.value.report.testType
            val sampleData = if (currentType == AggregateSgTestType.COARSE) {
                AggregateSgData(coarseDryMass = "3000.0", coarseSsdMass = "3050.0", coarseSubmergedMass = "1900.0")
            } else {
                AggregateSgData(fineDryMass = "490.0", pycnometerWaterMass = "650.0", pycnometerSampleWaterMass = "960.0", fineSsdMass = "500.0")
            }
            val result = AggregateSgCalculator.calculate(sampleData, currentType)
            val currentInfo = _uiState.value.report.testInfo
            val newInfo = currentInfo.copy(
                sampleNo = if (currentInfo.sampleNo.isBlank()) "AGG-SG-EXAMPLE" else currentInfo.sampleNo,
                testedBy = if (currentInfo.testedBy.isBlank()) "Example" else currentInfo.testedBy
            )
            _uiState.update {
                it.copy(
                    report = it.report.copy(
                        testInfo = newInfo,
                        data = sampleData,
                        result = result
                    )
                )
            }
        }
    }

    fun calculateSg() {
        viewModelScope.launch {
            val stateReport = _uiState.value.report
            val result = AggregateSgCalculator.calculate(stateReport.data, stateReport.testType)

            if (result != null) {
                _uiState.update { it.copy(report = it.report.copy(result = result)) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = null)) }
            }
        }
    }

    override fun createSummary(report: AggregateSgReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Bulk SG: ${String.format(Locale.US, "%.3f", result.bulkDryGs)}"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.AGGREGATE_SG.name,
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
            repository.saveSgReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
