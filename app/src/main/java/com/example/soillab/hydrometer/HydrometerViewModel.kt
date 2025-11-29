package com.example.soillab.hydrometer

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
import com.example.soillab.hydrometer.repo.HydrometerRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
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

// حالة واجهة المستخدم لاختبار الهيدروميتر (تم إعادة هيكلتها)
data class HydrometerUiState(
    val report: HydrometerReport = HydrometerReport(),
    val isLoading: Boolean = false
)

@HiltViewModel
class HydrometerViewModel @Inject constructor(
    private val hydrometerRepository: HydrometerRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<HydrometerReport, HydrometerUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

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
                        report = HydrometerReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                hydrometerRepository.getReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }
    
    fun onDataChange(newData: HydrometerData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null)) }
    }
    
    fun addReading() {
        _uiState.update { state ->
            val newList = state.report.data.hydrometerReadings.toMutableList()
            newList.add(HydrometerReadingPoint())
            state.copy(report = state.report.copy(data = state.report.data.copy(hydrometerReadings = newList)))
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val newList = state.report.data.hydrometerReadings.filterNot { it.id == id }
            state.copy(report = state.report.copy(data = state.report.data.copy(hydrometerReadings = newList)))
        }
    }

    fun onReadingChanged(id: Int, time: String, reading: String, temp: String) {
        _uiState.update { state ->
            val newList = state.report.data.hydrometerReadings.map { r ->
                if (r.id == id) r.copy(elapsedTime = time, hydrometerReading = reading, temperature = temp) else r
            }
            state.copy(report = state.report.copy(data = state.report.data.copy(hydrometerReadings = newList)))
        }
    }
    //endregion

    fun calculateResults() {
        val report = _uiState.value.report
        val result = HydrometerCalculator.calculate(report.data)
        viewModelScope.launch {
            if (result == null) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(report = it.report.copy(result = null)) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result)) }
            }
        }
    }

    override fun createSummary(report: HydrometerReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val lastPoint = result.hydrometerResultPoints.lastOrNull()
        val summaryText = if (lastPoint != null) "Finer: ${String.format(Locale.US, "%.1f", lastPoint.percentFiner)}% @ ${String.format(Locale.US, "%.4f", lastPoint.particleDiameter)}mm" else "Hydrometer Analysis Complete"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.HYDROMETER.name,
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
            hydrometerRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.success_report_saved)) }
        }
    }

    // Other functions like exportToPdf, loadExampleData, clearData etc. would remain,
    // but would be updated to use the report object from _uiState.value.report
    // ...
}
