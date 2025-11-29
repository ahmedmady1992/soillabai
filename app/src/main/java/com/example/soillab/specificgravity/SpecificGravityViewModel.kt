package com.example.soillab.specificgravity

import android.app.Application
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.specificgravity.repo.SpecificGravityRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

// Updated UI State to match ASTM D854 requirements
data class SpecificGravityUiState(
    val report: SpecificGravityReport = SpecificGravityReport(),
    val isLoading: Boolean = false
)

@HiltViewModel
class SpecificGravityViewModel @Inject constructor(
    private val repository: SpecificGravityRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    private val application: Application,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SpecificGravityReport, SpecificGravityUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState: StateFlow<SpecificGravityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String?>()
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
                        report = SpecificGravityReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = safeBoreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) } }
    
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

    fun onFineDataChange(newData: GsFineSoilData) { _uiState.update { it.copy(report = it.report.copy(fineData = newData, result = null)) }; calculate() }
    fun onCoarseDataChange(newData: GsCoarseSoilData) { _uiState.update { it.copy(report = it.report.copy(coarseData = newData, result = null)) }; calculate() }
    fun onTestTypeChange(newType: GsTestType) { _uiState.update { it.copy(report = it.report.copy(testType = newType, result = null)) }; calculate() }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value.report
            val result = if (state.testType == GsTestType.FINE_SOIL) {
                val fineData = state.fineData ?: return@launch
                SpecificGravityCalculator.calculate(
                    w1 = fineData.massPycnometer.toDoubleOrNull(),
                    w2 = fineData.massPycnometerSoil.toDoubleOrNull(),
                    w3 = fineData.massPycnometerSoilWater.toDoubleOrNull(),
                    w4 = fineData.massPycnometerWater.toDoubleOrNull(),
                    temp = fineData.temperature
                )
            } else {
                val coarseData = state.coarseData ?: return@launch
                SpecificGravityCalculator.calculateCoarse(
                    massDry = coarseData.massDry.toDoubleOrNull(),
                    massSSD = coarseData.massSSD.toDoubleOrNull(),
                    massSubmerged = coarseData.massSubmerged.toDoubleOrNull()
                )
            }

            if (result == null) {
                _userMessage.emit(application.getString(R.string.error_invalid_numbers))
                return@launch
            }

            _uiState.update { it.copy(report = it.report.copy(result = result)) }
            if (result.warnings.isNotEmpty()) {
                _userMessage.emit(result.warnings.joinToString(separator = "\n"))
            }
        }
    }

    override fun createSummary(report: SpecificGravityReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Gs: ${String.format(Locale.US, "%.3f", result.specificGravityAt20C)}"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.SPECIFIC_GRAVITY.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(application.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        executeSave(reportToSave) {
            repository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(application.getString(R.string.success_report_saved)) }
        }
    }

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val sampleData = GsFineSoilData(
                massPycnometer = "50.0",
                massPycnometerSoil = "100.0",
                massPycnometerSoilWater = "150.0",
                massPycnometerWater = "120.0",
                temperature = 23.5
            )
            val result = SpecificGravityCalculator.calculate(
                w1 = sampleData.massPycnometer.toDoubleOrNull(),
                w2 = sampleData.massPycnometerSoil.toDoubleOrNull(),
                w3 = sampleData.massPycnometerSoilWater.toDoubleOrNull(),
                w4 = sampleData.massPycnometerWater.toDoubleOrNull(),
                temp = sampleData.temperature
            )
            val report = SpecificGravityReport(
                id = UUID.randomUUID().toString(),
                boreholeId = safeBoreholeId,
                testInfo = createNewTestInfo().copy(sampleNo = "GS-SAMPLE", testedBy = "Auto-Generator"),
                testType = GsTestType.FINE_SOIL,
                fineData = sampleData,
                result = result
            )
            executeSave(report) {
                repository.saveReport(it)
                _uiState.update { state -> state.copy(report = it) }
                _userMessage.emit("Sample report saved successfully")
            }
        }
    }

    fun clearData() {
        _uiState.update { it.copy(report = it.report.copy(fineData = GsFineSoilData(), coarseData = GsCoarseSoilData(), result = null)) }
    }
}
