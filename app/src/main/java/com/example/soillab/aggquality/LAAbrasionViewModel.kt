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
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class LAAbrasionUiState(
    val report: LAAbrasionReport = LAAbrasionReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
) {
    val testInfo: TestInfo get() = report.testInfo
    val laAbrasionData: LAAbrasionData get() = report.data
    val laAbrasionResult: LAAbrasionResult? get() = report.result
}

@HiltViewModel
class LAAbrasionViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<LAAbrasionReport, LAAbrasionUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(LAAbrasionUiState())
    val uiState: StateFlow<LAAbrasionUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            val initialBorehole = if (boreholeId.isNotEmpty() && boreholeId != "new") {
                 projectDao.getBoreholeById(boreholeId)
             } else {
                 null
             }
             
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = LAAbrasionReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false,
                        selectedBorehole = initialBorehole
                    )
                }
            } else {
                repository.getLaAbrasionReport(reportId)?.let { report ->
                    val reportBorehole = report.boreholeId?.let { projectDao.getBoreholeById(it) } ?: initialBorehole
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null, selectedBorehole = reportBorehole) }
                } ?: _uiState.update { it.copy(isLoading = false, selectedBorehole = initialBorehole) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onDataChange(newData: LAAbrasionData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }

    fun requestBoreholeLink() {
        viewModelScope.launch {
            _onRequestBoreholeLink.emit(Unit)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
         _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeNo = borehole.boreholeName,
                        boreholeId = borehole.boreholeId.toString()
                    )
                )
            )
        }
    }
    
    fun loadExampleData() {
        val exampleData = LAAbrasionData(
            grading = "B",
            initialWeight = "5000",
            finalWeight = "3500",
            specLimit = "40"
        )
         _uiState.update { it.copy(report = it.report.copy(data = exampleData, result = null), isCalculated = false) }
         calculate()
    }
    
    fun loadReportForEditing(reportId: String?) {
        if (reportId != null && reportId != "new" && reportId != this.reportId) {
             viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                repository.getLaAbrasionReport(reportId)?.let { report ->
                     val reportBorehole = report.boreholeId?.let { projectDao.getBoreholeById(it) }
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null, selectedBorehole = reportBorehole) }
                } ?: _uiState.update { it.copy(isLoading = false) }
             }
        }
    }
    //endregion

    fun calculate() {
        val report = _uiState.value.report
        val result = AggregateQualityCalculator.calculateLAAbrasion(report.data)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
        } else {
            _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
        }
    }

    override fun createSummary(report: LAAbrasionReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Loss: ${String.format(Locale.US, "%.1f", result.percentLoss)}% (${report.data.grading})"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.LA_ABRASION_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun getCurrentReport(): LAAbrasionReport? {
        val report = _uiState.value.report
        return if (report.result != null) report else null
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        executeSave(reportToSave) {
            repository.saveLaAbrasionReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
