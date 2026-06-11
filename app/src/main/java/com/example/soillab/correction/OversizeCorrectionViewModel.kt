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
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.correction.repo.OversizeCorrectionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class OversizeCorrectionUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: OversizeCorrectionData = OversizeCorrectionData(),
    val result: OversizeCorrectionResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class OversizeCorrectionViewModel @Inject constructor(
    private val repository: OversizeCorrectionRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<OversizeCorrectionTest, OversizeCorrectionUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(OversizeCorrectionUiState())
    val uiState: StateFlow<OversizeCorrectionUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init { loadInitialData() }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update { it.copy(testId = UUID.randomUUID().toString(), boreholeId = initialBoreholeId, testInfo = newInfo, isLoading = false) }
            } else {
                val testDetails = repository.getTestById(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update { testDetails.test.toUiState() }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(context.getString(R.string.error_report_not_found))
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onDataChange(newData: OversizeCorrectionData) {
        _uiState.update { it.copy(data = newData, isCalculated = false) }
        calculate()
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName)
            )
        }
    }

    fun calculate() {
        val state = _uiState.value
        val result = OversizeCorrectionCalculator.calculate(state.data)
        _uiState.update { it.copy(result = result, isCalculated = result != null) }
    }

    fun loadExampleData() {
        val pf = 65.0 + kotlin.random.Random.nextDouble(0.0, 20.0)
        val fdd = 1.70 + kotlin.random.Random.nextDouble(0.0, 0.2)
        val fmc = 10.0 + kotlin.random.Random.nextDouble(0.0, 5.0)
        
        val newData = OversizeCorrectionData(
            percentFine = String.format(Locale.US, "%.1f", pf),
            fineDryDensity = String.format(Locale.US, "%.3f", fdd),
            fineWaterContent = String.format(Locale.US, "%.1f", fmc),
            coarseSpecGravity = "2.65",
            coarseWaterContent = "2.5",
            unitWeightWater = "1.0"
        )
        _uiState.update {
            it.copy(
                data = newData,
                testInfo = it.testInfo.copy(
                    sampleNo = "OC-EXP-${kotlin.random.Random.nextInt(100)}",
                    sampleDescription = "Subbase Material (Corrected)",
                    depth = "0.5m"
                )
            )
        }
        calculate()
    }

    override fun createSummary(report: OversizeCorrectionTest): ReportSummary {
        val res = report.result
        val summaryText = if (res != null) {
            "Corrected DD: ${String.format(Locale.US, "%.3f", res.correctedDryDensity)}, OMC: ${String.format(Locale.US, "%.1f", res.correctedWaterContent)}%"
        } else "No results"
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.OVERSIZE_CORRECTION.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val bhId = state.boreholeId ?: return
        val testEntity = state.toEntity(state.testId, bhId).copy(userId = currentUserId)
        executeSave(testEntity) { report ->
            repository.saveTest(report)
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception("Select Borehole")
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() ?: throw Exception("Borehole not found")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).firstOrNull() ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                val oversizeReport = OversizeCorrectionReport(state.testId, bhId, state.testInfo, state.data, state.result)
                val tempFile = File(context.cacheDir, "OversizeCorrection_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateOversizeCorrectionReport(project, borehole, oversizeReport, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "OC_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Error") } }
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
