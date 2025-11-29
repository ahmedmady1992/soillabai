package com.example.soillab.fwd

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.fwd.repo.FwdRepository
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
import kotlin.math.pow

data class FwdUiState(
    val report: FwdReport = FwdReport(
        readings = listOf(
            FwdSensorReading("0", ""),
            FwdSensorReading("300", ""),
            FwdSensorReading("600", ""),
            FwdSensorReading("900", ""),
            FwdSensorReading("1200", ""),
            FwdSensorReading("1500", "")
        )
    ),
    val isLoading: Boolean = false
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<FwdReport, FwdUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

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
                        report = FwdReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getFwdReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(info: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = info)) }
    }

    fun onDataChange(newData: FwdData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null)) }
    }

    fun updateReading(index: Int, value: String) {
        _uiState.update { state ->
            val newReadings = state.report.readings.toMutableList()
            if (index in newReadings.indices) {
                newReadings[index] = newReadings[index].copy(deflectionMicrons = value)
            }
            state.copy(report = state.report.copy(readings = newReadings, result = null))
        }
    }
    //endregion

    fun calculate() {
        val report = _uiState.value.report
        val loadKn = report.data.appliedLoad.toDoubleOrNull()
        val radiusMm = report.data.plateRadius.toDoubleOrNull()
        val centerDeflectionMicrons = report.readings.firstOrNull { it.offsetMm == "0" }?.deflectionMicrons?.toDoubleOrNull()

        if (loadKn != null && radiusMm != null && centerDeflectionMicrons != null && centerDeflectionMicrons > 0) {
            val poisson = 0.35
            val loadN = loadKn * 1000.0
            val deflectionMm = centerDeflectionMicrons / 1000.0
            val modulusMpa = (2 * (1 - poisson.pow(2)) * loadN) / (Math.PI * radiusMm * deflectionMm)

            val result = FwdResult(elasticModulus = modulusMpa)
            _uiState.update { it.copy(report = it.report.copy(result = result)) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    override fun createSummary(report: FwdReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "E0: ${String.format(Locale.US, "%.1f", result.elasticModulus)} MPa"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.FWD.name,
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
            repository.saveFwdReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }
}
