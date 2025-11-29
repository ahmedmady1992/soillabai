package com.example.soillab.consolidation

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.consolidation.repo.ConsolidationRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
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
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// --- Updated UI State ---
data class ConsolidationViewModelUiState(
    val report: ConsolidationTestWithDetails = ConsolidationTestWithDetails(
        test = ConsolidationTest(boreholeId = ""),
        readings = emptyList(),
        result = null
    ),
    val isLoading: Boolean = false
)

@HiltViewModel
class ConsolidationViewModel @Inject constructor(
    private val repository: ConsolidationRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConsolidationViewModelUiState())
    val uiState: StateFlow<ConsolidationViewModelUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage = _userMessage.asSharedFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            if (reportId == null || reportId == "new") {
                val borehole = if (boreholeId.isNotEmpty() && boreholeId != "new") projectRepository.getBoreholeById(boreholeId) else null
                val testId = UUID.randomUUID().toString()
                _uiState.update {
                    it.copy(
                        report = ConsolidationTestWithDetails(
                            test = ConsolidationTest(
                                testId = testId,
                                boreholeId = borehole?.boreholeId?.toString() ?: boreholeId,
                                testInfo = it.report.test.testInfo.copy(boreholeNo = borehole?.boreholeName ?: "")
                            ),
                            readings = listOf(ConsolidationReadingEntity(testId = testId, pressure = "")),
                            result = null
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { it.copy(report = testDetails, isLoading = false) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { 
        _uiState.update { 
            it.copy(report = it.report.copy(test = it.report.test.copy(testInfo = newInfo))) 
        } 
    }
    
    fun onDataChange(height: String, diameter: String, specificGravity: String, initialMoisture: String, finalMoisture: String) {
        _uiState.update { state ->
            val newData = state.report.test.data.copy(
                sampleHeight = height,
                sampleDiameter = diameter,
                specificGravity = specificGravity,
                initialMoisture = initialMoisture,
                finalMoisture = finalMoisture
            )
            val newTest = state.report.test.copy(data = newData) // Update the embedded data object
            state.copy(report = state.report.copy(test = newTest, result = null))
        }
    }

    fun addReading() {
        _uiState.update { state ->
            val testId = state.report.test.testId
            val newReadings = state.report.readings + ConsolidationReadingEntity(testId = testId, pressure = "")
            state.copy(report = state.report.copy(readings = newReadings, result = null))
        }
    }

    fun removeReading(index: Int) {
        if (_uiState.value.report.readings.size > 1) {
            _uiState.update { state ->
                val newReadings = state.report.readings.toMutableList().apply { removeAt(index) }
                state.copy(report = state.report.copy(readings = newReadings, result = null))
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_one_point) }
        }
    }

    fun updateReading(index: Int, pressure: String, dial: String) {
        _uiState.update { state ->
            val newReadings = state.report.readings.toMutableList().apply {
                this[index] = this[index].copy(pressure = pressure, finalDialReading = dial)
            }
            state.copy(report = state.report.copy(readings = newReadings, result = null))
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            val newTest = it.report.test.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.report.test.testInfo.copy(boreholeNo = borehole.boreholeName)
            )
            it.copy(report = it.report.copy(test = newTest))
        }
    }
    
    fun onBoreholeUnlink() {
        _uiState.update { 
            val newTest = it.report.test.copy(
                boreholeId = "",
                testInfo = it.report.test.testInfo.copy(boreholeNo = "")
            )
            it.copy(report = it.report.copy(test = newTest))
        }
    }
    //endregion

    fun calculate() {
        val report = _uiState.value.report
        
        val result = calculateConsolidation(report) 
        
        if (result != null) {
            _uiState.update { it.copy(report = it.report.copy(result = result)) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_calculation_failed) }
        }
    }

    fun saveReport() {
        val state = _uiState.value.report
        if (state.test.boreholeId.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_borehole_link_required) }
            return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.saveTest(state.test, state.readings, state.result)

                val summaryText = "Cc: ${String.format(Locale.US, "%.3f", state.result.compressionIndex)}, Cr: ${String.format(Locale.US, "%.3f", state.result.recompressionIndex)}"
                val testDateLong = try {
                    SimpleDateFormat("dd-MMM-yyyy", Locale.US).parse(state.test.testInfo.testDate)?.time ?: 0L
                } catch (e: Exception) {
                    0L
                }
                val summary = ReportSummary(
                    reportId = state.test.testId,
                    boreholeId = state.test.boreholeId,
                    testType = AppScreen.CONSOLIDATION_TEST.name,
                    sampleNo = state.test.testInfo.sampleNo,
                    testDate = state.test.testInfo.testDate,
                    testDateLong = testDateLong,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)
                
                _userMessage.emit(R.string.report_saved_success)
            } catch (e: Exception) {
                 // Log error
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = _uiState.value.report
                if (report.test.boreholeId.isEmpty()) throw Exception("Borehole not linked")
                
                val borehole = projectRepository.getBoreholeById(report.test.boreholeId) ?: throw Exception("Borehole not found")
                val project = projectRepository.getProjectById(borehole.projectId) ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val tempFile = File(context.cacheDir, "Consolidation_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateConsolidationReport(project, borehole, report, profile, tempFile)
                
                val fileName = "Consolidation_${report.test.testInfo.sampleNo}.pdf"
                val publicUri = saveFileToPublicDownloads(tempFile, fileName)
                
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to Downloads") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Unknown Error") }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val testId = _uiState.value.report.test.testId
            val exampleData = ConsolidationData(
                sampleHeight = "25.4",
                sampleDiameter = "63.5",
                specificGravity = "2.70",
                initialMoisture = "22.5",
                finalMoisture = "18.9"
            )
            val exampleReadings = listOf(
                ConsolidationReadingEntity(testId = testId, pressure = "25", finalDialReading = "0.12"),
                ConsolidationReadingEntity(testId = testId, pressure = "50", finalDialReading = "0.25"),
                ConsolidationReadingEntity(testId = testId, pressure = "100", finalDialReading = "0.55"),
                ConsolidationReadingEntity(testId = testId, pressure = "200", finalDialReading = "1.15"),
                ConsolidationReadingEntity(testId = testId, pressure = "400", finalDialReading = "2.30"),
                ConsolidationReadingEntity(testId = testId, pressure = "800", finalDialReading = "4.50"),
                ConsolidationReadingEntity(testId = testId, pressure = "200", finalDialReading = "4.35"),
                ConsolidationReadingEntity(testId = testId, pressure = "50", finalDialReading = "4.20")
            )

            val newTest = _uiState.value.report.test.copy(data = exampleData)
            _uiState.update {
                it.copy(
                    report = it.report.copy(
                        test = newTest,
                        readings = exampleReadings
                    )
                )
            }
            calculate()
        }
    }
}