package com.example.soillab.dcp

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
import com.example.soillab.dcp.repo.DcpRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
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
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class DcpUiState(
    val report: DcpReport = DcpReport(readings = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0"))),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class DcpViewModel @Inject constructor(
    private val dcpRepository: DcpRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<DcpReport, DcpUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(DcpUiState())
    val uiState: StateFlow<DcpUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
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
                        report = DcpReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo,
                            readings = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0"))
                        ),
                        isLoading = false
                    )
                }
            } else {
                dcpRepository.getReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun addReading() {
        _uiState.update { state ->
            state.copy(report = state.report.copy(readings = state.report.readings + DcpReadingPoint(), result = null), isCalculated = false)
        }
    }

    fun removeReading(index: Int) {
        if (index > 0 && index < _uiState.value.report.readings.size) {
            _uiState.update { state ->
                val newList = state.report.readings.toMutableList().apply { removeAt(index) }
                state.copy(report = state.report.copy(readings = newList, result = null), isCalculated = false)
            }
        }
    }

    fun updateReading(index: Int, cumBlows: String, cumPenetration: String) {
        if (index >= 0 && index < _uiState.value.report.readings.size) {
            _uiState.update { state ->
                val newList = state.report.readings.toMutableList()
                newList[index] = newList[index].copy(cumulativeBlows = cumBlows, cumulativePenetration = cumPenetration)
                state.copy(report = state.report.copy(readings = newList, result = null), isCalculated = false)
            }
        }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val readings = _uiState.value.report.readings
            val layerResults = DcpCalculator.calculateDcpAndCbr(readings)
            if (layerResults.isEmpty()) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
                return@launch
            }
            val totalDepth = layerResults.lastOrNull()?.depthEnd ?: 0.0
            val result = DcpResult(layers = layerResults, totalDepth = totalDepth)
            _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
        }
    }

    override fun createSummary(report: DcpReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val avgCbr = result.layers.map { it.estimatedCbr }.average()
        val summaryText = "Avg CBR: ${String.format(Locale.US, "%.1f", avgCbr)}%, Depth: ${String.format(Locale.US, "%.0f", result.totalDepth)}mm"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.DCP.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        executeSave(reportToSave) {
            dcpRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.success_report_saved)) }
        }
    }

    // Other functions like exportToPdf, loadExampleData etc. would remain,
    // but would be updated to use the report object from _uiState.value.report
    // ...
}
