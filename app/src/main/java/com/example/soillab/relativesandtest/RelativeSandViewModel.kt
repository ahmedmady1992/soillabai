package com.example.soillab.relativesandtest

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.*
import com.example.soillab.relativesandtest.repo.RelativeDensityRepository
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
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// --- Updated UI State ---
data class RelativeSandUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var data: RelativeDensityData = RelativeDensityData(),
    var result: RelativeDensityResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class RelativeSandViewModel @Inject constructor(
    private val repository: RelativeDensityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<RelativeDensityTest, RelativeSandUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(RelativeSandUiState())
    val uiState: StateFlow<RelativeSandUiState> = _uiState.asStateFlow()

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
                repository.getTestById(reportId, currentUserId)?.let { test ->
                    _uiState.update { test.toUiState() }
                    _uiState.update { it.copy(isCalculated = test.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onDataChange(newData: RelativeDensityData) {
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
        val state = _uiState.value
        val data = state.data
        
        val WwContainer = data.wetSoilContainer.toDoubleOrNull()
        val WContainer = data.containerWeight.toDoubleOrNull()
        val Wdry = data.drySoilWeight.toDoubleOrNull()
        val vol = data.volume.toDoubleOrNull()
        val gammaMax = data.maxDensity.toDoubleOrNull()
        val gammaMin = data.minDensity.toDoubleOrNull()
        val reqCompaction = data.requiredCompaction.toDoubleOrNull() ?: 95.0

        if (WwContainer == null || WContainer == null || Wdry == null || vol == null || gammaMax == null || gammaMin == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }
        if (vol <= 0 || Wdry <= 0 || gammaMax <= gammaMin) {
             viewModelScope.launch { _userMessage.emit(R.string.error_invalid_values) }
            return
        }


        val Wwet = WwContainer - WContainer
        val moistureContent = ((Wwet - Wdry) / Wdry) * 100
        val wetDensity = Wwet / vol
        val dryDensity = Wdry / vol 
        
        val relativeDensity = ((dryDensity - gammaMin) / (gammaMax - gammaMin)) * (gammaMax / dryDensity) * 100
        val isPass = relativeDensity >= reqCompaction

        val result = RelativeDensityResult(
            wetDensity = wetDensity,
            dryDensity = dryDensity,
            moistureContent = moistureContent,
            relativeDensity = relativeDensity,
            isPass = isPass
        )

        _uiState.update { it.copy(result = result, isCalculated = true) }
    }

    override fun createSummary(test: RelativeDensityTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) "Dr: ${String.format(Locale.US, "%.1f", result.relativeDensity)}%" else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.RELATIVE_DENSITY.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)

        viewModelScope.launch {
            repository.saveTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
        }
    }
    
    fun loadExampleData() {
        val exampleData = RelativeDensityData(
            wetSoilContainer = "3850.0",
            containerWeight = "550.0",
            drySoilWeight = "3150.0",
            volume = "2100.0",
            maxDensity = "1.650",
            minDensity = "1.420",
            requiredCompaction = "85.0"
        )
        _uiState.update { 
            it.copy(
                data = exampleData,
                testInfo = it.testInfo.copy(
                    sampleNo = "RD-EXP-01",
                    sampleDescription = "Clean Sand (SP)",
                    depth = "1.5m"
                )
            )
        }
        calculate()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val report = RelativeDensityReport(
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "RelativeDensity_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateRelativeDensityReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "RelativeDensity_Report_${state.testInfo.sampleNo}.pdf")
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
