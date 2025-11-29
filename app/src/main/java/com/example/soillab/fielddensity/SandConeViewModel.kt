package com.example.soillab.fielddensity

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.fielddensity.repo.SandConeRepository
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class SandConeUiState(
    val report: SandConeReport = SandConeReport(),
    val isLoading: Boolean = false,
    val availableProctorReports: List<ProctorReport> = emptyList(),
    val selectedProctorReport: ProctorReport? = null,
    val manualMdd: String = ""
)

@HiltViewModel
class SandConeViewModel @Inject constructor(
    private val sandConeRepository: SandConeRepository,
    private val proctorRepository: ProctorRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandConeReport, SandConeUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState: StateFlow<SandConeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadProctorReports()
        loadInitialData()
    }

    private fun loadProctorReports() {
        viewModelScope.launch {
            proctorRepository.allReports.collect { reports ->
                _uiState.update { it.copy(availableProctorReports = reports) }
            }
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = SandConeReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                sandConeRepository.getReportById(reportId)?.let { report ->
                    val proctorReport = report.selectedProctorId?.let { pId -> proctorRepository.getReportById(pId) }
                    val manualMdd = if (proctorReport == null) report.result?.proctorMDD?.let { String.format(Locale.US, "%.3f", it) } ?: "" else ""
                    _uiState.update {
                        it.copy(
                            report = report,
                            selectedProctorReport = proctorReport,
                            manualMdd = manualMdd,
                            isLoading = false
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) } }
    fun onCalibrationDataChange(newData: SandConeCalibrationData) { _uiState.update { it.copy(report = it.report.copy(calibrationData = newData)) }; calculate() }
    fun onFieldDataChange(newData: SandConeFieldData) { _uiState.update { it.copy(report = it.report.copy(fieldTestData = newData)) }; calculate() }
    fun onManualMddChange(mdd: String) { _uiState.update { it.copy(manualMdd = mdd) }; calculate() }
    fun onProctorReportSelected(report: ProctorReport?) { _uiState.update { it.copy(selectedProctorReport = report, manualMdd = "") }; calculate() }
    //endregion

    fun calculate() {
        val state = _uiState.value
        val mddToUse = state.selectedProctorReport?.result?.maxDryDensity?.toDouble() ?: state.manualMdd.toDoubleOrNull()
        val result = SandConeCalculator.calculate(state.report.calibrationData, state.report.fieldTestData, mddToUse)
        _uiState.update { it.copy(report = it.report.copy(result = result)) }
    }

    override fun createSummary(report: SandConeReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val compaction = result.compactionPercentage?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
        val summaryText = "Compaction: $compaction% (Dry Density: ${String.format(Locale.US, "%.3f", result.dryDensity)})"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.FIELD_DENSITY.name,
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
            sandConeRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val exampleData = SandConeExampleDataGenerator.generate()
            val mdd = 2.100
            val result = SandConeCalculator.calculate(exampleData.calibrationData, exampleData.fieldTestData, mdd)
            val report = SandConeReport(
                id = UUID.randomUUID().toString(),
                boreholeId = boreholeId,
                testInfo = createNewTestInfo().copy(sampleNo = "SC-SAMPLE", testedBy = "Auto-Generator"),
                calibrationData = exampleData.calibrationData,
                fieldTestData = exampleData.fieldTestData,
                result = result?.copy(proctorMDD = mdd)
            )
            executeSave(report) {
                sandConeRepository.saveReport(it)
                _uiState.update { state -> state.copy(report = it) }
                _userMessage.emit(R.string.success_report_saved)
            }
        }
    }
}
