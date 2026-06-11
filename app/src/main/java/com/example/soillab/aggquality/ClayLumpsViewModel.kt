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

data class ClayLumpsUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: ClayLumpsData = ClayLumpsData(),
    val result: ClayLumpsResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class ClayLumpsViewModel @Inject constructor(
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
) : BaseReportViewModel<ClayLumpsTest, ClayLumpsUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(ClayLumpsUiState())
    val uiState: StateFlow<ClayLumpsUiState> = _uiState.asStateFlow()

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
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                val details = repository.getClayLumpsTest(reportId, currentUserId)
                if (details != null) {
                    _uiState.update {
                        it.copy(
                            testId = details.test.testId,
                            boreholeId = details.test.boreholeId,
                            testInfo = details.test.testInfo,
                            data = details.test.data.copy(
                                fractions = details.fractions.map { f -> f.toUiModel() }
                            ),
                            result = details.test.result,
                            isLoading = false,
                            isCalculated = details.test.result != null
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(context.getString(R.string.error_report_not_found))
                }
            }
        }
    }

    // UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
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

    fun onDataChange(newData: ClayLumpsData) {
        _uiState.update { it.copy(data = newData) }
        calculate()
    }

    fun addFraction() {
        _uiState.update { state ->
            val newList = state.data.fractions.toMutableList().apply { add(ClayLumpsFraction()) }
            state.copy(data = state.data.copy(fractions = newList))
        }
    }

    fun removeFraction(fractionId: String) {
        _uiState.update { state ->
            if (state.data.fractions.size <= 1) return@update state
            val newList = state.data.fractions.filter { it.id != fractionId }
            state.copy(data = state.data.copy(fractions = newList))
        }
        calculate()
    }

    fun updateFraction(updatedFraction: ClayLumpsFraction) {
        _uiState.update { state ->
            val newList = state.data.fractions.map { if (it.id == updatedFraction.id) updatedFraction else it }
            state.copy(data = state.data.copy(fractions = newList))
        }
        calculate()
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val result = AggregateQualityCalculator.calculateClayLumps(state.data)
        _uiState.update { it.copy(result = result, isCalculated = result != null) }
    }

    fun loadExampleData() {
        val example = ClayLumpsExampleDataGenerator.generate()
        _uiState.update {
            it.copy(
                data = example.data,
                testInfo = it.testInfo.copy(
                    sampleNo = "CL-EXP-${Random().nextInt(100)}",
                    sampleDescription = "Coarse Aggregate (Graded Example)",
                    depth = "Surface"
                )
            )
        }
        calculate()
    }

    override fun createSummary(report: ClayLumpsTest): ReportSummary {
        val result = report.result
        val summaryText = if (result != null) {
            "Total Weighted Clay: ${String.format(Locale.US, "%.2f", result.totalWeightedLossPercent)}%"
        } else "No results"

        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.CLAY_LUMPS_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val currentResult = state.result

        if (currentResult == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = ClayLumpsTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            data = state.data,
            result = state.result
        )

        executeSave(testEntity) { report ->
            repository.saveClayLumpsTest(report, state.data.fractions.toEntities(state.testId))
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

                val clayLumpsReport = ClayLumpsReport(
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result!!
                )

                val tempFile = File(context.cacheDir, "ClayLumps_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateClayLumpsReport(finalProject, finalBorehole, clayLumpsReport, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "ClayLumps_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_save_pdf)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown)) }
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
