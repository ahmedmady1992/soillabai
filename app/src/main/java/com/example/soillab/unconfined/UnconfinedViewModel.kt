package com.example.soillab.unconfined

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
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.unconfined.repo.UnconfinedRepository
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

// --- Updated UI State ---
data class UnconfinedUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val data: UnconfinedTestData = UnconfinedTestData(),
    val result: UnconfinedTestResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class UnconfinedViewModel @Inject constructor(
    private val repository: UnconfinedRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<UnconfinedTest, UnconfinedUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(UnconfinedUiState())
    val uiState: StateFlow<UnconfinedUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _calculationTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loadInitialData()
        setupCalculationDebounce()
    }

    @OptIn(FlowPreview::class)
    private fun setupCalculationDebounce() {
        _calculationTrigger
            .debounce(300)
            .onEach { performCalculation() }
            .launchIn(viewModelScope)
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

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }

    fun onDataChange(newData: UnconfinedTestData) {
        _uiState.update { it.copy(data = newData) }
        calculateResults()
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val result = UnconfinedTestCalculator.calculate(state.data)
            _uiState.update { it.copy(result = result, isCalculated = result != null) }
        }
    }

    override fun createSummary(test: UnconfinedTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "Qu: ${String.format(Locale.US, "%.1f", result.unconfinedCompressiveStrength)} kPa"
        } else "No results"
        
        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.UNCONFINED_TEST.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = test.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = UnconfinedTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            data = state.data,
            result = state.result
        )

        viewModelScope.launch {
            repository.saveTest(testEntity)
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        val qu_target = kotlin.random.Random.nextDouble(100.0, 300.0)
        val area_m2 = Math.PI * Math.pow(0.038 / 2.0, 2.0)
        val load_N = qu_target * area_m2 * 1000.0
        
        val exampleData = UnconfinedTestData(
            sampleDiameter = "38.0",
            sampleHeight = "76.0",
            sampleMass = String.format(Locale.US, "%.1f", kotlin.random.Random.nextDouble(160.0, 180.0)),
            maxLoad = String.format(Locale.US, "%.1f", load_N),
            axialDeformation = String.format(Locale.US, "%.1f", kotlin.random.Random.nextDouble(2.0, 5.0))
        )
        _uiState.update { 
            it.copy(
                data = exampleData,
                testInfo = it.testInfo.copy(
                    sampleNo = "UCS-EXP-${kotlin.random.Random.nextInt(100)}",
                    sampleDescription = "Firm Grayish Silt (Example)"
                )
            ) 
        }
        calculateResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId
                val borehole = if (bhId != null) projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() else null
                val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).firstOrNull() }

                val finalBorehole = borehole ?: Borehole(UUID.randomUUID().toString(), currentUserId, UUID.randomUUID().toString(), state.testInfo.boreholeNo.ifEmpty { "N/A" }, null, null, null)
                val finalProject = project ?: Project(UUID.randomUUID().toString(), currentUserId, state.testInfo.projectName.ifEmpty { "General Project" }, state.testInfo.clientName.ifEmpty { "Client Name" }, state.testInfo.location.ifEmpty { null })

                val profile = profileDao.getProfile() ?: OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = UnconfinedTestReport(testInfo = state.testInfo, data = state.data, result = state.result)
                val tempFile = File(context.cacheDir, "UCS_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateUnconfinedTestReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "UCS_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Error") } }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
