package com.example.soillab.liquidlimittest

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
import com.example.soillab.reports.settings.ReportSettingsRepository
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.*
import javax.inject.Inject

data class AtterbergUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val llSamples: List<LiquidLimitSample> = emptyList(),
    val plSamples: List<PlasticLimitSample> = emptyList(),
    val calculationResult: AtterbergResult? = null,
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(),
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(),
    val isLoading: Boolean = false
)

@HiltViewModel
class AtterbergCoreViewModel @Inject constructor(
    private val atterbergRepository: AtterbergRepository,
    private val pdfReportEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val reportSettingsRepository: ReportSettingsRepository,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AtterbergTest, AtterbergUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState: StateFlow<AtterbergUiState> = _uiState.asStateFlow()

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
            .onEach { performComputation() }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update { it.copy(
                    testId = UUID.randomUUID().toString(), 
                    boreholeId = safeBoreholeId, 
                    testInfo = newInfo, 
                    isLoading = false
                ) }
            } else {
                val testDetails = atterbergRepository.getAtterbergTestById(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update { it.copy(
                        testId = testDetails.test.testId,
                        boreholeId = testDetails.test.boreholeId,
                        testInfo = testDetails.test.testInfo,
                        llSamples = testDetails.llSamples.map { it.toUiModel() },
                        plSamples = testDetails.plSamples.map { it.toUiModel() },
                        calculationResult = testDetails.result,
                        isLoading = false
                    ) }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }

        // Update borehole info when it's loaded from BaseReportViewModel
        viewModelScope.launch {
            borehole.collect { bh ->
                if (bh != null) {
                    _uiState.update { it.copy(
                        boreholeId = bh.boreholeId,
                        testInfo = it.testInfo.copy(
                            boreholeId = bh.boreholeId,
                            boreholeNo = bh.boreholeName
                        )
                    ) }
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onLLBlowsChange(v: String) { _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(blows = v)) } }
    fun onLLWaterContentChange(v: String) { _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(waterContent = v)) } }
    fun onPLWaterContentChange(v: String) { _uiState.update { it.copy(plSampleInput = it.plSampleInput.copy(waterContent = v)) } }

    fun onLLSampleInputWeightChange(field: String, value: String) {
        _uiState.update { 
            val updated = when(field) {
                "tare" -> it.llSampleInput.copy(massContainer = value)
                "wet" -> it.llSampleInput.copy(massWetSoil = value)
                "dry" -> it.llSampleInput.copy(massDrySoil = value)
                "container" -> it.llSampleInput.copy(containerId = value)
                else -> it.llSampleInput
            }
            it.copy(llSampleInput = updated) 
        }
        computeResults()
    }

    fun onPLSampleInputWeightChange(field: String, value: String) {
        _uiState.update { 
            val updated = when(field) {
                "tare" -> it.plSampleInput.copy(massContainer = value)
                "wet" -> it.plSampleInput.copy(massWetSoil = value)
                "dry" -> it.plSampleInput.copy(massDrySoil = value)
                "container" -> it.plSampleInput.copy(containerId = value)
                else -> it.plSampleInput
            }
            it.copy(plSampleInput = updated) 
        }
        computeResults()
    }

    fun addLLSample() {
        val s = _uiState.value.llSampleInput
        if (s.blows.isNotEmpty()) {
            val tare = s.massContainer.toDoubleOrNull() ?: 0.0
            val wet = s.massWetSoil.toDoubleOrNull() ?: 0.0
            val dry = s.massDrySoil.toDoubleOrNull() ?: 0.0
            val wc = if (dry > tare && wet > dry) String.format(Locale.US, "%.1f", (wet - dry) / (dry - tare) * 100.0) else ""
            
            if (s.waterContent.isNotEmpty() || wc.isNotEmpty()) {
                val finalS = s.copy(
                    id = UUID.randomUUID().toString(), 
                    sampleNumber = _uiState.value.llSamples.size + 1,
                    waterContent = if (s.waterContent.isEmpty()) wc else s.waterContent
                )
                _uiState.update { it.copy(llSamples = it.llSamples + finalS, llSampleInput = LiquidLimitSample()) }
                computeResults()
            }
        }
    }

    fun removeLLSample(s: LiquidLimitSample) { _uiState.update { it.copy(llSamples = it.llSamples - s) }; computeResults() }

    fun addPLSample() {
        val s = _uiState.value.plSampleInput
        val tare = s.massContainer.toDoubleOrNull() ?: 0.0
        val wet = s.massWetSoil.toDoubleOrNull() ?: 0.0
        val dry = s.massDrySoil.toDoubleOrNull() ?: 0.0
        val wc = if (dry > tare && wet > dry) String.format(Locale.US, "%.1f", (wet - dry) / (dry - tare) * 100.0) else ""

        if (s.waterContent.isNotEmpty() || wc.isNotEmpty()) {
            val finalS = s.copy(
                id = UUID.randomUUID().toString(), 
                sampleNumber = _uiState.value.plSamples.size + 1,
                waterContent = if (s.waterContent.isEmpty()) wc else s.waterContent
            )
            _uiState.update { it.copy(plSamples = it.plSamples + finalS, plSampleInput = PlasticLimitSample()) }
            computeResults()
        }
    }
    fun removePLSample(s: PlasticLimitSample) { _uiState.update { it.copy(plSamples = it.plSamples - s) }; computeResults() }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update { it.copy(boreholeId = borehole.boreholeId.toString(), testInfo = it.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName)) }
    }

    fun onBoreholeCreated(bh: Borehole) {
        _uiState.update { it.copy(boreholeId = bh.boreholeId.toString(), testInfo = it.testInfo.copy(boreholeId = bh.boreholeId.toString(), boreholeNo = bh.boreholeName)) }
    }

    fun computeResults() {
        viewModelScope.launch {
            _calculationTrigger.emit(Unit)
        }
    }

    private fun performComputation() {
        val state = _uiState.value
        // Combine current input with saved samples for live calculation
        val currentLLSamples = state.llSamples.toMutableList()
        if (state.llSampleInput.blows.isNotEmpty()) {
            currentLLSamples.add(state.llSampleInput)
        }
        
        val currentPLSamples = state.plSamples.toMutableList()
        if (state.plSampleInput.massDrySoil.isNotEmpty()) {
            currentPLSamples.add(state.plSampleInput)
        }

        val calcResult = AtterbergCalculator.calculate(currentLLSamples, currentPLSamples)
        calcResult.onSuccess { pair ->
            val res = pair.first
            _uiState.update { it.copy(calculationResult = AtterbergResult(
                testId = it.testId,
                liquidLimit = res.liquidLimit,
                plasticLimit = res.plasticLimit,
                plasticityIndex = res.plasticityIndex,
                points = res.points.map { AtterbergDataPoint(it.x.toFloat(), it.y.toFloat()) },
                bestFitLine = res.bestFitLine.map { AtterbergDataPoint(it.x.toFloat(), it.y.toFloat()) },
                isNonPlastic = res.isNonPlastic,
                advancedAnalysis = res.advancedAnalysis,
                calculationMethod = res.calculationMethod,
                correlationCoefficient = res.correlationCoefficient
            )) }
        }
    }

    override fun createSummary(report: AtterbergTest): ReportSummary {
        val res = _uiState.value.calculationResult
        val summaryText = if (res != null) "LL: ${res.liquidLimit}, PL: ${res.plasticLimit}, PI: ${res.plasticityIndex}" else "No results"
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.ATTERBERG_LIMITS_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val bhId = state.boreholeId // No longer mandatory
        val res = state.calculationResult ?: return
        val testEntity = AtterbergTest(state.testId, currentUserId, bhId, state.testInfo)
        executeSave(testEntity) { report ->
            atterbergRepository.saveCompleteAtterbergTest(report, state.llSamples.toLLEntities(state.testId), state.plSamples.toPLEntities(state.testId), res)
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun loadExampleData() {
        val example = com.example.soillab.util.ExampleDataGenerator.generateAtterbergExample()
        _uiState.update { it.copy(
            llSamples = example.first, 
            plSamples = example.second,
            testInfo = it.testInfo.copy(sampleDescription = example.third)
        ) }
        computeResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception("Select Borehole")
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() ?: throw Exception("Borehole not found")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).firstOrNull() ?: throw Exception("Project not found")
                val profile = reportSettingsRepository.getOrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                val report = AtterbergReport(
                    testId = state.testId,
                    testInfo = state.testInfo,
                    llSamples = state.llSamples,
                    plSamples = state.plSamples,
                    calculationResult = state.calculationResult,
                    project = project,
                    borehole = borehole
                )
                val tempFile = File(context.cacheDir, "Atterberg_${System.currentTimeMillis()}.pdf")
                pdfReportEngine.generateAtterbergReport(project, borehole, report, profile, userProfile, tempFile)
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Atterberg_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save PDF") }
                }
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
                java.io.FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
