package com.example.soillab.aggquality

import android.content.Context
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
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class ClayLumpsUiState(
    val report: ClayLumpsReport = ClayLumpsReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class ClayLumpsViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ClayLumpsReport, ClayLumpsUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ClayLumpsUiState())
    val uiState: StateFlow<ClayLumpsUiState> = _uiState.asStateFlow()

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
                        report = ClayLumpsReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getClayLumpsReport(reportId)?.let { report ->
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

    fun onDataChange(newData: ClayLumpsData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }
    //endregion

    fun calculate() {
        val report = _uiState.value.report
        val result = AggregateQualityCalculator.calculateClayLumps(report.data)

        if (result != null) {
            _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
        }
    }

    override fun createSummary(report: ClayLumpsReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Loss: ${String.format(Locale.US, "%.1f", result.percentLoss)}%"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.CLAY_LUMPS_TEST.name,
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
            repository.saveClayLumpsReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
