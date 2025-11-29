package com.example.soillab.consolidation

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.consolidation.repo.ConsolidationRepository
import com.example.soillab.data.*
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

data class ConsolidationTestUiState(
    val report: ConsolidationTestReport = ConsolidationTestReport(
        data = ConsolidationData(
            readings = listOf(
                ConsolidationReading(pressure = "25"),
                ConsolidationReading(pressure = "50"),
                ConsolidationReading(pressure = "100"),
                ConsolidationReading(pressure = "200"),
                ConsolidationReading(pressure = "400"),
                ConsolidationReading(pressure = "800")
            )
        )
    ),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class ConsolidationTestViewModel @Inject constructor(
    private val repository: ConsolidationRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ConsolidationTestReport, ConsolidationTestUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ConsolidationTestUiState())
    val uiState: StateFlow<ConsolidationTestUiState> = _uiState.asStateFlow()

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
                        report = ConsolidationTestReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo,
                            data = ConsolidationData(
                                readings = listOf(
                                    ConsolidationReading(pressure = "25"),
                                    ConsolidationReading(pressure = "50"),
                                    ConsolidationReading(pressure = "100"),
                                    ConsolidationReading(pressure = "200"),
                                    ConsolidationReading(pressure = "400"),
                                    ConsolidationReading(pressure = "800")
                                )
                            )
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

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onDataParametersChange(height: String, diameter: String, specificGravity: String, initialMoisture: String, finalMoisture: String) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(data = state.report.data.copy(sampleHeight = height, sampleDiameter = diameter, specificGravity = specificGravity, initialMoisture = initialMoisture, finalMoisture = finalMoisture), result = null), isCalculated = false)
        }
    }

    fun onReadingChange(index: Int, pressure: String, finalDialReading: String) {
        _uiState.update { state ->
            val updatedReadings = state.report.data.readings.toMutableList().apply {
                if (index in indices) {
                    this[index] = this[index].copy(pressure = pressure, finalDialReading = finalDialReading)
                }
            }
            state.copy(report = state.report.copy(data = state.report.data.copy(readings = updatedReadings), result = null), isCalculated = false)
        }
    }

    fun addReading() {
        _uiState.update { state ->
            state.copy(report = state.report.copy(data = state.report.data.copy(readings = state.report.data.readings + ConsolidationReading()), result = null), isCalculated = false)
        }
    }

    fun removeReading(index: Int) {
        _uiState.update { state ->
            val newList = state.report.data.readings.toMutableList()
            if (newList.size > 1 && index in newList.indices) {
                newList.removeAt(index)
            }
            state.copy(report = state.report.copy(data = state.report.data.copy(readings = newList), result = null), isCalculated = false)
        }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = calculateConsolidation(report.data)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: ConsolidationTestReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Cc: ${String.format(Locale.US, "%.2f", result.compressionIndex)}, Pc: ${String.format(Locale.US, "%.0f", result.preconsolidationPressure)} kPa"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.CONSOLIDATION_TEST.name,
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

    fun loadExampleData() {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    data = ConsolidationData.getExampleData(),
                    result = null
                ),
                isCalculated = false
            )
        }
        viewModelScope.launch { _userMessage.emit(R.string.example_data_loaded_no_compute) }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                launch(Dispatchers.Main) { onError("PDF Export not implemented for Consolidation Test yet") }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Export failed") }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
