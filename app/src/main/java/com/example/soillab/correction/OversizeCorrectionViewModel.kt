package com.example.soillab.correction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.correction.repo.OversizeCorrectionRepository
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

data class OversizeCorrectionUiState(
    val report: OversizeCorrectionReport = OversizeCorrectionReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class OversizeCorrectionViewModel @Inject constructor(
    private val repository: OversizeCorrectionRepository,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<OversizeCorrectionReport, OversizeCorrectionUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(OversizeCorrectionUiState())
    val uiState = _uiState.asStateFlow()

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
                        report = OversizeCorrectionReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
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
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onDataChange(newData: OversizeCorrectionData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = OversizeCorrectionCalculator.calculate(report.data)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val sampleData = OversizeCorrectionData(
                percentFine = "75.0",
                fineDryDensity = "1.850",
                fineWaterContent = "12.5",
                coarseSpecGravity = "2.65",
                coarseWaterContent = "1.0",
                unitWeightWater = "1.0"
            )
            val result = OversizeCorrectionCalculator.calculate(sampleData)
            val currentInfo = _uiState.value.report.testInfo
            val newInfo = currentInfo.copy(
                sampleNo = if (currentInfo.sampleNo.isBlank()) "EXAMPLE-001" else currentInfo.sampleNo,
                depth = if (currentInfo.depth.isBlank()) "1.50" else currentInfo.depth
            )
            _uiState.update {
                it.copy(
                    report = it.report.copy(
                        testInfo = newInfo,
                        data = sampleData,
                        result = result
                    ),
                    isCalculated = result != null
                )
            }
        }
    }

    override fun createSummary(report: OversizeCorrectionReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Corrected MDD: ${String.format(Locale.US, "%.3f", result.correctedDryDensity)}"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.OVERSIZE_CORRECTION.name,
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
            repository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
