package com.example.soillab.aggquality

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
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.aggquality.repo.AggregateQualityRepository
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

data class SandEquivalentUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val specLimit: String = "30",
    val readings: List<SandEquivalentReading> = listOf(SandEquivalentReading(1, "", "")),
    val result: SandEquivalentResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class SandEquivalentViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandEquivalentTest, SandEquivalentUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(SandEquivalentUiState())
    val uiState: StateFlow<SandEquivalentUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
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
                _uiState.update { it.copy(testId = UUID.randomUUID().toString(), boreholeId = initialBoreholeId, testInfo = newInfo, isLoading = false) }
            } else {
                val testWithDetails = repository.getSandEquivalentTest(reportId, currentUserId)
                if (testWithDetails != null) {
                    _uiState.update {
                        it.copy(
                            testId = testWithDetails.test.testId,
                            boreholeId = testWithDetails.test.boreholeId,
                            testInfo = testWithDetails.test.testInfo,
                            specLimit = testWithDetails.test.specLimit,
                            readings = testWithDetails.readings.map { r -> SandEquivalentReading(r.readingNumber, r.clayReading, r.sandReading) },
                            result = testWithDetails.test.result,
                            isLoading = false,
                            isCalculated = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(context.getString(R.string.error_report_not_found))
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onSpecLimitChange(newLimit: String) { _uiState.update { it.copy(specLimit = newLimit) }; calculate() }

    fun addReading() {
        _uiState.update { state ->
            val nextNumber = (state.readings.maxByOrNull { it.id }?.id ?: 0) + 1
            state.copy(readings = state.readings + SandEquivalentReading(nextNumber, "", ""))
        }
        calculate()
    }

    fun removeReading(number: Int) {
        _uiState.update { state ->
            if (state.readings.size > 1) {
                state.copy(readings = state.readings.filter { it.id != number })
            } else state
        }
        calculate()
    }

    fun onReadingChange(number: Int, clay: String, sand: String) {
        _uiState.update { state ->
            val updated = state.readings.map { if (it.id == number) it.copy(clayReading = clay, sandReading = sand) else it }
            state.copy(readings = updated)
        }
        calculate()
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

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val validReadings = state.readings.filter { it.clayReading.toDoubleOrNull() != null && it.sandReading.toDoubleOrNull() != null }
        if (validReadings.isNotEmpty()) {
            val data = SandEquivalentData(readings = validReadings)
            val result = AggregateQualityCalculator.calculateSandEquivalent(data)
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    fun loadExampleData() {
        _uiState.update {
            it.copy(
                readings = listOf(
                    SandEquivalentReading(1, "12.5", "10.2"),
                    SandEquivalentReading(2, "12.8", "10.4")
                ),
                testInfo = it.testInfo.copy(sampleNo = "SE-EXP-${kotlin.random.Random.nextInt(100)}", sampleDescription = "Clean Fine Aggregate (Example)")
            )
        }
        calculate()
    }

    override fun createSummary(report: SandEquivalentTest): ReportSummary {
        val result = report.result
        val summaryText = if (result != null) {
            "Sand Equivalent: ${String.format(Locale.US, "%.1f", result.averageResult)}%"
        } else "No results"
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.SAND_EQUIVALENT_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val res = state.result ?: return
        val testEntity = SandEquivalentTest(state.testId, currentUserId, state.boreholeId, state.testInfo, state.specLimit, res)
        val readingEntities = state.readings.map { SandEquivalentReadingEntity(state.testId, it.id, it.clayReading, it.sandReading) }
        executeSave(testEntity) { report ->
            repository.saveSandEquivalentTest(report, readingEntities)
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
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

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                val testWithDetails = SandEquivalentTestWithDetails(
                    SandEquivalentTest(state.testId, currentUserId, bhId, state.testInfo, state.specLimit, state.result),
                    state.readings.map { SandEquivalentReadingEntity(state.testId, it.id, it.clayReading, it.sandReading) }
                )
                val tempFile = File(context.cacheDir, "SandEquivalent_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSandEquivalentReport(finalProject, finalBorehole, testWithDetails, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "SE_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Error") } }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, context.getString(R.string.mime_type_pdf))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(tempFile).use { ins -> ins.copyTo(out) } }
        }
    }
}
