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
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.*
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class ConsolidationTestUiState(
    val report: ConsolidationTestWithDetails = ConsolidationTestWithDetails(
        test = ConsolidationTest(boreholeId = ""),
        readings = listOf(
            ConsolidationReadingEntity(testId = "", pressure = "25"),
            ConsolidationReadingEntity(testId = "", pressure = "50"),
            ConsolidationReadingEntity(testId = "", pressure = "100"),
            ConsolidationReadingEntity(testId = "", pressure = "200"),
            ConsolidationReadingEntity(testId = "", pressure = "400"),
            ConsolidationReadingEntity(testId = "", pressure = "800")
        ),
        result = null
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
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ConsolidationTestWithDetails, ConsolidationTestUiState>(savedStateHandle, userManager, projectDao, reportDao) {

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
                val testId = UUID.randomUUID().toString()
                _uiState.update {
                    it.copy(
                        report = ConsolidationTestWithDetails(
                            test = ConsolidationTest(
                                testId = testId,
                                boreholeId = boreholeId,
                                testInfo = newInfo
                            ),
                            readings = listOf(
                                ConsolidationReadingEntity(testId = testId, pressure = "25"),
                                ConsolidationReadingEntity(testId = testId, pressure = "50"),
                                ConsolidationReadingEntity(testId = testId, pressure = "100"),
                                ConsolidationReadingEntity(testId = testId, pressure = "200"),
                                ConsolidationReadingEntity(testId = testId, pressure = "400"),
                                ConsolidationReadingEntity(testId = testId, pressure = "800")
                            ),
                            result = null
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId, currentUserId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(test = it.report.test.copy(testInfo = newInfo))) }
    }

    fun onDataParametersChange(height: String, diameter: String, specificGravity: String, initialMoisture: String, finalMoisture: String) {
        _uiState.update { state ->
            val newData = state.report.test.data.copy(
                sampleHeight = height,
                sampleDiameter = diameter,
                specificGravity = specificGravity,
                initialMoisture = initialMoisture,
                finalMoisture = finalMoisture
            )
            val newTest = state.report.test.copy(data = newData) // Update the embedded data object
            state.copy(report = state.report.copy(test = newTest, result = null), isCalculated = false)
        }
    }

    fun onReadingChange(index: Int, pressure: String, finalDialReading: String) {
        _uiState.update { state ->
            val updatedReadings = state.report.readings.toMutableList().apply {
                if (index in indices) {
                    this[index] = this[index].copy(pressure = pressure, finalDialReading = finalDialReading)
                }
            }
            state.copy(report = state.report.copy(readings = updatedReadings, result = null), isCalculated = false)
        }
    }

    fun addReading() {
        _uiState.update { state ->
            val testId = state.report.test.testId
            val newReadings = state.report.readings + ConsolidationReadingEntity(testId = testId, pressure = "")
            state.copy(report = state.report.copy(readings = newReadings, result = null), isCalculated = false)
        }
    }

    fun removeReading(index: Int) {
        _uiState.update { state ->
            val newList = state.report.readings.toMutableList()
            if (newList.size > 1 && index in newList.indices) {
                newList.removeAt(index)
            }
            state.copy(report = state.report.copy(readings = newList, result = null), isCalculated = false)
        }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = calculateConsolidation(report)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: ConsolidationTestWithDetails): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Cc: ${String.format(Locale.US, "%.2f", result.compressionIndex)}, Pc: ${String.format(Locale.US, "%.0f", result.preconsolidationPressure)} kPa"
        val testDateLong = try {
            SimpleDateFormat("dd-MMM-yyyy", Locale.US).parse(report.test.testInfo.testDate)?.time ?: 0L
        } catch (e: Exception) {
            0L
        }

        return ReportSummary(
            reportId = report.test.testId,
            boreholeId = report.test.boreholeId,
            testType = AppScreen.CONSOLIDATION_TEST.name,
            sampleNo = report.test.testInfo.sampleNo,
            testDate = report.test.testInfo.testDate,
            testDateLong = testDateLong,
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
            repository.saveTest(it.test, it.readings, it.result!!)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadExampleData() {
        val testId = _uiState.value.report.test.testId
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    test = it.report.test.copy(
                        data = it.report.test.data.copy( // Update the embedded data object
                            sampleHeight = "25.4",
                            sampleDiameter = "63.5",
                            specificGravity = "2.70",
                            initialMoisture = "25.0",
                            finalMoisture = "20.0"
                        )
                    ),
                    readings = listOf(
                        ConsolidationReadingEntity(testId, "25", "10"),
                        ConsolidationReadingEntity(testId, "50", "20"),
                        ConsolidationReadingEntity(testId, "100", "40"),
                        ConsolidationReadingEntity(testId, "200", "80"),
                        ConsolidationReadingEntity(testId, "400", "160"),
                        ConsolidationReadingEntity(testId, "800", "320")
                    ),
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
                FileInputStream(tempFile).use { fileInputStream -> fileInputStream.copyTo(outputStream) }
            }
        }
    }
}
