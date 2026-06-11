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
import kotlin.random.Random
import javax.inject.Inject

data class LAAbrasionUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: LAAbrasionData = LAAbrasionData(),
    val result: LAAbrasionResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class LAAbrasionViewModel @Inject constructor(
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
) : BaseReportViewModel<LaAbrasionTest, LAAbrasionUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(LAAbrasionUiState())
    val uiState: StateFlow<LAAbrasionUiState> = _uiState.asStateFlow()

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
                val testDetails = repository.getLaAbrasionTest(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update {
                        it.copy(
                            testId = testDetails.testId,
                            boreholeId = testDetails.boreholeId,
                            testInfo = testDetails.testInfo,
                            data = testDetails.data,
                            result = testDetails.result,
                            isLoading = false,
                            isCalculated = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    // UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onDataChange(newData: LAAbrasionData) { 
        _uiState.update { it.copy(data = newData) }
        calculate()
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }

    fun loadExampleData() {
        val grading = listOf("A", "B", "C").random()
        val init = 5000.0
        val loss = init * kotlin.random.Random.nextDouble(0.15, 0.45)
        val newData = LAAbrasionData(grading = grading, initialWeight = String.format(Locale.US, "%.1f", init), finalWeight = String.format(Locale.US, "%.1f", init - loss))
        _uiState.update { it.copy(data = newData, testInfo = it.testInfo.copy(sampleNo = "LA-EXP-${kotlin.random.Random.nextInt(100)}", depth = "1.5m")) }
        calculate()
    }


    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val data = state.data
        if (data.initialWeight.toDoubleOrNull() != null && data.finalWeight.toDoubleOrNull() != null) {
            val result = AggregateQualityCalculator.calculateLAAbrasion(data)
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    override fun createSummary(report: LaAbrasionTest): ReportSummary {
        val result = report.result
        val summaryText = if (result != null) {
            "LA Loss: ${String.format(Locale.US, "%.1f", result.percentLoss)}% | ${if(result.isPassing) "PASS" else "FAIL"}"
        } else "No results"

        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.LA_ABRASION_TEST.name,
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
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = LaAbrasionTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            data = state.data,
            result = state.result
        )

        executeSave(testEntity) { report ->
            repository.saveLaAbrasionTest(report)
            _userMessage.emit(R.string.report_saved_success)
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

                val laAbrasionCore = LaAbrasionCore(
                    testId = state.testId,
                    boreholeId = bhId ?: "",
                    testInfo = state.testInfo,
                    data = LAAbrasionDataCore(grading = state.data.grading, initialWeight = state.data.initialWeight, finalWeight = state.data.finalWeight, specLimit = state.data.specLimit),
                    result = state.result?.let { LAAbrasionResultCore(it.percentLoss, it.isPassing) }
                )

                val tempFile = File(context.cacheDir, "LAAbrasion_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateLAAbrasionReport(finalProject, finalBorehole, laAbrasionCore, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "LA_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_pdf)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown)) }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, context.getString(R.string.mime_type_pdf))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
