package com.example.soillab.resilientmodulus

import android.content.ContentValues
import android.content.Context
import android.net.Uri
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
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.resilientmodulus.repo.ResilientModulusRepository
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

data class ResilientModulusUiState(
    val report: ResilientModulusReport = ResilientModulusReport(
        data = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE)
    ),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val sampleHeightInput: String = "140", // mm
    val sampleDiameterInput: String = "71" // mm
)

@HiltViewModel
class ResilientModulusViewModel @Inject constructor(
    private val repository: ResilientModulusRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ResilientModulusReport, ResilientModulusUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ResilientModulusUiState())
    val uiState: StateFlow<ResilientModulusUiState> = _uiState.asStateFlow()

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
                        report = ResilientModulusReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo,
                            data = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE)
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

    fun onTestTypeChange(type: ModulusTestType) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(testType = type, data = ResilientModulusExampleDataGenerator.getStandardSequences(type), result = null), isCalculated = false)
        }
    }

    fun onSampleDimensionsChange(height: String, diameter: String) {
        _uiState.update { it.copy(sampleHeightInput = height, sampleDiameterInput = diameter, report = it.report.copy(result = null), isCalculated = false) }
    }

    fun onDeformationChange(sequenceNo: Int, deformation: String) {
        _uiState.update { state ->
            val updatedData = state.report.data.map {
                if (it.sequenceNo == sequenceNo) it.copy(resilientDeformation_mm = deformation) else it
            }
            state.copy(report = state.report.copy(data = updatedData, result = null), isCalculated = false)
        }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val state = _uiState.value
            val sampleHeight = state.sampleHeightInput.toDoubleOrNull()
            val sampleDiameter = state.sampleDiameterInput.toDoubleOrNull()

            if (sampleHeight == null || sampleDiameter == null || sampleHeight <= 0 || sampleDiameter <= 0) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
                return@launch
            }

            val result = ResilientModulusCalculator.calculate(state.report.data, sampleHeight, sampleDiameter)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: ResilientModulusReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "K1: ${String.format(Locale.US, "%.1f", result.k1)}, K2: ${String.format(Locale.US, "%.1f", result.k2)} (R²: ${String.format(Locale.US, "%.2f", result.rSquared)})"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.RESILIENT_MODULUS.name,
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

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val sampleHeight = 140.0
            val sampleDiameter = 71.0
            val sequences = ResilientModulusExampleDataGenerator.generate(_uiState.value.report.testType)
            val result = ResilientModulusCalculator.calculate(sequences, sampleHeight, sampleDiameter)
            
            val report = ResilientModulusReport(
                id = UUID.randomUUID().toString(),
                boreholeId = boreholeId,
                testInfo = createNewTestInfo().copy(sampleNo = "MR-SAMPLE", testedBy = "Auto-Generator"),
                testType = _uiState.value.report.testType,
                data = sequences,
                result = result
            )
            executeSave(report) {
                repository.saveReport(it)
                _uiState.update { state -> state.copy(report = it, isCalculated = true, sampleHeightInput = sampleHeight.toString(), sampleDiameterInput = sampleDiameter.toString()) }
                _userMessage.emit(R.string.success_report_saved)
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val report = state.report
                if (report.result == null) {
                    throw IllegalStateException(context.getString(R.string.error_fill_info_and_compute))
                }

                val bId = report.boreholeId
                val borehole = if (!bId.isNullOrBlank()) projectDao.getBoreholeById(bId) else null
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID(),
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "ResilientModulus_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateResilientModulusReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "ResilientModulus_Report_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to downloads") }
                }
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
