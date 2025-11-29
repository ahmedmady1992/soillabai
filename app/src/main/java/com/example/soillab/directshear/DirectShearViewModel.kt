package com.example.soillab.directshear

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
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
import com.example.soillab.directshear.repo.DirectShearRepository

data class DirectShearUiState(
    val report: DirectShearReport = DirectShearReport(),
    val isLoading: Boolean = false
)

@HiltViewModel
class DirectShearViewModel @Inject constructor(
    private val repository: DirectShearRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<DirectShearReport, DirectShearUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(DirectShearUiState())
    val uiState: StateFlow<DirectShearUiState> = _uiState.asStateFlow()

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
                        report = DirectShearReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo,
                            data = DirectShearData(specimens = listOf(DirectShearSpecimenPoint())) // Initial specimen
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
    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newTestInfo)) }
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

    fun onDataChanged(newData: DirectShearData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null)) }
    }

    fun onSpecimenChanged(index: Int, specimen: DirectShearSpecimenPoint) {
        val currentData = _uiState.value.report.data
        if (index in currentData.specimens.indices) {
            val updatedSpecimens = currentData.specimens.toMutableList().apply {
                this[index] = specimen
            }
            onDataChanged(currentData.copy(specimens = updatedSpecimens))
        }
    }

    fun addSpecimen() {
        val currentData = _uiState.value.report.data
        val newId = (currentData.specimens.maxOfOrNull { it.id } ?: 0) + 1
        val newSpecimen = DirectShearSpecimenPoint(id = newId)
        onDataChanged(currentData.copy(specimens = currentData.specimens + newSpecimen))
    }

    fun removeSpecimen(specimen: DirectShearSpecimenPoint) {
        val currentData = _uiState.value.report.data
        if (currentData.specimens.size > 1) {
            onDataChanged(currentData.copy(specimens = currentData.specimens.filter { it.id != specimen.id }))
        } else if (currentData.specimens.size == 1) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_one_point) }
        }
    }
    //endregion

    fun calculate() {
        val currentReport = _uiState.value.report
        val result = DirectShearCalculator.calculate(currentReport.data)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(report = it.report.copy(result = null)) }
        } else {
            _uiState.update { it.copy(report = it.report.copy(result = result)) }
        }
    }

    override fun createSummary(report: DirectShearReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without result")
        val summaryText = "C: ${String.format(Locale.US, "%.1f", result.peakCohesion)} kPa, Phi: ${String.format(Locale.US, "%.1f", result.peakFrictionAngle)}°"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.DIRECT_SHEAR.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            calculate()
            if (_uiState.value.report.result == null) {
                viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
                return
            }
        }

        executeSave(reportToSave) {
            repository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
