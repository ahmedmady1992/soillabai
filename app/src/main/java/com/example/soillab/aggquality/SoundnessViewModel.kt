package com.example.soillab.aggquality

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggquality.repo.AggregateQualityRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// --- Updated UI State ---
data class SoundnessUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var solutionType: SoundnessSolutionType = SoundnessSolutionType.SODIUM_SULFATE,
    var specLimit: String = "12",
    val fractions: List<SoundnessFraction> = emptyList(),
    val result: SoundnessTestResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
) {
    companion object {
        fun standardFractions(): List<SoundnessFraction> = listOf(
            // Coarse
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "63", retainedSieve = "50", afterTestSieve = "31.5"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "50", retainedSieve = "37.5", afterTestSieve = "25"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "37.5", retainedSieve = "25", afterTestSieve = "19"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "25", retainedSieve = "19", afterTestSieve = "16"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "19", retainedSieve = "9.5", afterTestSieve = "8"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.COARSE, passingSieve = "9.5", retainedSieve = "4.75", afterTestSieve = "4"),
            // Fine
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "4.75", retainedSieve = "2.36", afterTestSieve = "1.18"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "2.36", retainedSieve = "1.18", afterTestSieve = "0.60"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "1.18", retainedSieve = "0.60", afterTestSieve = "0.30"),
            SoundnessFraction(aggregateType = SoundnessAggregateType.FINE, passingSieve = "0.60", retainedSieve = "0.30", afterTestSieve = "0.15")
        )
    }
}

@HiltViewModel
class SoundnessViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: com.example.soillab.reports.engine.PdfReportEngine,
    private val profileRepository: com.example.soillab.repository.ProfileRepository,
    private val profileDao: com.example.soillab.reports.settings.OrganizationProfileDao,
    userManager: UserManager,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SoundnessTest, SoundnessUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SoundnessUiState())
    val uiState: StateFlow<SoundnessUiState> = _uiState.asStateFlow()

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
                val newId = UUID.randomUUID().toString()
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = newId,
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        fractions = SoundnessUiState.standardFractions(),
                        isLoading = false
                    )
                }
            } else {
                repository.getSoundnessTest(reportId, currentUserId)?.let { details ->
                    _uiState.update { details.toUiState() }
                    _uiState.update { it.copy(isCalculated = details.test.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onSolutionTypeChange(type: SoundnessSolutionType) { _uiState.update { it.copy(solutionType = type) }; calculate() }
    fun onSpecLimitChange(limit: String) { _uiState.update { it.copy(specLimit = limit) }; calculate() }

    fun updateFraction(updated: SoundnessFraction) {
        _uiState.update { state ->
            val newList = state.fractions.map { if (it.id == updated.id) updated else it }
            state.copy(fractions = newList)
        }
        calculate()
    }

    fun loadExampleData() {
        val example = SoundnessExampleDataGenerator.generate()
        _uiState.update { 
            it.copy(
                solutionType = example.data.solutionType,
                fractions = example.data.fractions,
                specLimit = example.data.specLimit
            )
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
    //endregion

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val result = AggregateQualityCalculator.calculateSoundness(state.toData())
            if (result != null) {
                _uiState.update { it.copy(result = result, isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: SoundnessTest): ReportSummary {
        val res = report.result
        val summaryText = if (res != null) {
            "Weighted Loss: ${String.format(Locale.US, "%.2f", res.weightedAverageLoss)}%"
        } else "No results"
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.SOUNDNESS_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = SoundnessTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            data = state.toData(),
            result = state.result
        )
        val fractionEntities = state.fractions.toSoundnessEntities(state.testId)

        viewModelScope.launch {
            repository.saveSoundnessTest(testEntity, fractionEntities)
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.success_report_saved)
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

                val reportData = SoundnessReport(
                    testInfo = state.testInfo,
                    data = state.toData(),
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "Soundness_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSoundnessReport(finalProject, finalBorehole, reportData, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "Soundness_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) withContext(Dispatchers.Main) { onComplete(publicUri) }
                else withContext(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onError(e.message ?: "Unknown Error") }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(android.provider.MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                java.io.FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
    
    private fun SoundnessUiState.toData() = SoundnessData(
        solutionType = solutionType,
        specLimit = specLimit,
        fractions = fractions
    )
}
