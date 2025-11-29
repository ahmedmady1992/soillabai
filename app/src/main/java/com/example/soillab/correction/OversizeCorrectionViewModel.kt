package com.example.soillab.correction

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.correction.repo.OversizeCorrectionRepository
import com.example.soillab.data.*
import com.example.soillab.project.ProjectDao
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

// --- Updated UI State ---
data class OversizeCorrectionUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var data: OversizeCorrectionData = OversizeCorrectionData(),
    var result: OversizeCorrectionResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class OversizeCorrectionViewModel @Inject constructor(
    private val repository: OversizeCorrectionRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<OversizeCorrectionTest, OversizeCorrectionUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(OversizeCorrectionUiState())
    val uiState = _uiState.asStateFlow()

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
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId)?.let { test ->
                    val loadedState = test.toUiState()
                    _uiState.update { loadedState.copy(isCalculated = loadedState.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onDataChange(newData: OversizeCorrectionData) {
        _uiState.update { it.copy(data = newData, result = null, isCalculated = false) }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            val result = OversizeCorrectionCalculator.calculate(state.data)

            if (result == null) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
            } else {
                _uiState.update { it.copy(result = result, isCalculated = true) }
            }
        }
    }

    fun loadExampleData() {
        val exampleData = OversizeCorrectionData(
            percentFine = "85.0",
            fineDryDensity = "1.850",
            fineWaterContent = "12.5",
            coarseSpecGravity = "2.65",
            coarseWaterContent = "1.2",
            unitWeightWater = "1.0"
        )
        _uiState.update {
            it.copy(
                data = exampleData,
                testInfo = it.testInfo.copy(
                    sampleNo = "OC-Ex-001",
                    sampleDescription = "Base Material",
                    depth = "0.5m"
                )
            )
        }
        calculate()
    }

    override fun createSummary(test: OversizeCorrectionTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "Corrected Density: ${String.format(Locale.US, "%.3f", result.correctedDryDensity)}"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.OVERSIZE_CORRECTION.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_select_borehole)) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)

        viewModelScope.launch {
            repository.saveTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val oversizeReport = OversizeCorrectionReport(
                    id = state.testId,
                    boreholeId = bhId,
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "OversizeCorrection_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateOversizeCorrectionReport(project, borehole, oversizeReport, profile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "OC_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save PDF to Downloads.") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "An unknown error occurred.") }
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
}
