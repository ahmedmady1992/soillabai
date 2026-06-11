package com.example.soillab.specificgravity

import android.app.Application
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
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.specificgravity.repo.SpecificGravityRepository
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
data class SpecificGravityUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val trials: List<GsFineSoilData> = emptyList(),
    val result: GsResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

@HiltViewModel
class SpecificGravityViewModel @Inject constructor(
    private val repository: SpecificGravityRepository,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SpecificGravityTest, SpecificGravityUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState: StateFlow<SpecificGravityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String?>()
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
                repository.getTestById(reportId, currentUserId)?.let { details ->
                    _uiState.update { it.copy(
                        testId = details.test.testId,
                        boreholeId = details.test.boreholeId,
                        testInfo = details.test.testInfo,
                        trials = details.trials.map { it.data.copy(id = it.id) },
                        result = details.test.result,
                        isLoading = false
                    ) }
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

    fun onTrialChange(trialId: String, field: String, value: String) {
        _uiState.update { state ->
            val updatedTrials = state.trials.map { trial ->
                if (trial.id == trialId) {
                    when (field) {
                        "w1" -> trial.copy(massPycnometer = value)
                        "w2" -> trial.copy(massPycnometerSoil = value)
                        "w3" -> trial.copy(massPycnometerSoilWater = value)
                        "w4" -> trial.copy(massPycnometerWater = value)
                        "temp" -> trial.copy(temperature = value.toDoubleOrNull() ?: trial.temperature)
                        else -> trial
                    }
                } else trial
            }
            state.copy(trials = updatedTrials)
        }
        calculate()
    }

    fun addTrial() {
        _uiState.update { it.copy(trials = it.trials + GsFineSoilData()) }
    }

    fun removeTrial(id: String) {
        _uiState.update { it.copy(trials = it.trials.filter { t -> t.id != id }) }
        calculate()
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val result = SpecificGravityCalculator.calculateStandard(state.trials)
        _uiState.update { it.copy(result = result) }
    }

    override fun createSummary(test: SpecificGravityTest): ReportSummary {
        val result = test.result
        val summaryText = if (result != null) "Gs: ${String.format(Locale.US, "%.3f", result.specificGravityAt20C)}" else "No results"

        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.SPECIFIC_GRAVITY.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = test.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }
        val testEntity = SpecificGravityTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            result = state.result
        )
        val trialEntities = state.trials.mapIndexed { i, t ->
            GsTrialEntity(id = t.id, testId = state.testId, trialNumber = i + 1, data = t)
        }
        
        viewModelScope.launch {
            try {
                repository.saveTest(testEntity, trialEntities)
                val summary = createSummary(testEntity)
                reportDao.insertReportSummary(summary)
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) { }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = com.example.soillab.util.ExampleDataGenerator.generateGsExample()
            _uiState.update {
                it.copy(
                    trials = listOf(example, example.copy(id = UUID.randomUUID().toString(), temperature = 23.5)),
                    testInfo = it.testInfo.copy(
                        sampleNo = "GS-EXP-${Random().nextInt(100)}",
                        sampleDescription = "Clayey Soil Example",
                        depth = "2.0m"
                    )
                )
            }
            calculate()
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = SpecificGravityReport(
                    testInfo = state.testInfo,
                    testType = GsTestType.FINE_SOIL,
                    trials = state.trials,
                    coarseSoilData = GsCoarseSoilData(),
                    result = state.result!!
                )

                val tempFile = File(context.cacheDir, "Specific_Gravity_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSpecificGravityReport(project, borehole, report, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "Specific_Gravity_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Unknown Error") } }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(tempFile).use { ins -> ins.copyTo(out) } }
        }
    }
}
