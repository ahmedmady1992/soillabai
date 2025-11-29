package com.example.soillab.liquidlimittest

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.soillab.project.ProjectDao

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.ReportSettingsRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.*
import javax.inject.Inject

// --- Updated UI State ---
data class AtterbergUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val llSamples: List<LiquidLimitSample> = emptyList(),
    val plSamples: List<PlasticLimitSample> = emptyList(),
    val calculationResult: AtterbergResult? = null,

    // Inputs
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(),
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(),

    val isLoading: Boolean = false,
)

@HiltViewModel
class AtterbergCoreViewModel @Inject constructor(
    private val atterbergRepository: AtterbergRepository,
    private val pdfReportEngine: PdfReportEngine,
    private val reportSettingsRepository: ReportSettingsRepository,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AtterbergTest, AtterbergUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState: StateFlow<AtterbergUiState> = _uiState.asStateFlow()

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
                        testInfo = newInfo.copy(boreholeId = initialBoreholeId ?: ""),
                        isLoading = false
                    )
                }
            } else {
                val testDetails = atterbergRepository.getAtterbergTestById(reportId)
                if (testDetails != null) {
                    _uiState.update { testDetails.toUiState() }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update {
            it.copy(
                testInfo = newInfo,
                boreholeId = newInfo.boreholeId
            )
        }
    }

    fun onLLBlowsChange(blows: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(blows = blows)) }
    }

    fun onLLWaterContentChange(wc: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(waterContent = wc)) }
    }

    fun onPLWaterContentChange(wc: String) {
        _uiState.update { it.copy(plSampleInput = it.plSampleInput.copy(waterContent = wc)) }
    }

    fun addLLSample() {
        val input = _uiState.value.llSampleInput
        if (input.blows.toIntOrNull() != null && input.waterContent.toDoubleOrNull() != null) {
            _uiState.update { state ->
                val newList = state.llSamples + input
                state.copy(
                    llSamples = newList.sortedBy { s -> s.blows.toIntOrNull() ?: Int.MAX_VALUE },
                    llSampleInput = LiquidLimitSample()
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removeLLSample(sample: LiquidLimitSample) {
        _uiState.update { state ->
            state.copy(
                llSamples = state.llSamples - sample,
                calculationResult = null
            )
        }
    }

    fun addPLSample() {
        val input = _uiState.value.plSampleInput
        if (input.waterContent.toDoubleOrNull() != null) {
            _uiState.update { state ->
                val newList = state.plSamples + input
                state.copy(
                    plSamples = newList,
                    plSampleInput = PlasticLimitSample()
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removePLSample(sample: PlasticLimitSample) {
        _uiState.update { state ->
            state.copy(
                plSamples = state.plSamples - sample,
                calculationResult = null
            )
        }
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

    fun computeResults() {
        val state = _uiState.value
        AtterbergCalculator.calculate(state.llSamples, state.plSamples)
            .onSuccess { (resultData, warnings) ->
                val mappedResult = AtterbergResult(
                    testId = state.testId,
                    liquidLimit = resultData.liquidLimit,
                    plasticLimit = resultData.plasticLimit,
                    plasticityIndex = resultData.plasticityIndex,
                    isNonPlastic = resultData.isNonPlastic,
                    points = resultData.points.map { AtterbergDataPoint(it.x.toFloat(), it.y.toFloat()) },
                    bestFitLine = resultData.bestFitLine.map { AtterbergDataPoint(it.x.toFloat(), it.y.toFloat()) },
                    calculationMethod = resultData.calculationMethod,
                    correlationCoefficient = resultData.correlationCoefficient
                )

                _uiState.update { it.copy(calculationResult = mappedResult) }
                warnings.forEach { msgId -> viewModelScope.launch { _userMessage.emit(msgId) } }
            }
            .onFailure { throwable ->
                _uiState.update { it.copy(calculationResult = null) }
                val errorMsgId = (throwable as? AtterbergCalculator.CalculationException)?.messageResId
                    ?: R.string.error_calculation_failed
                viewModelScope.launch { _userMessage.emit(errorMsgId) }
            }
    }

    override fun createSummary(report: AtterbergTest): ReportSummary {
        val state = _uiState.value
        val result = state.calculationResult

        val summaryText = if (result != null) {
            "LL: %.1f, PL: %.1f, PI: %.1f".format(
                Locale.US,
                result.liquidLimit ?: 0f,
                result.plasticLimit ?: 0f,
                result.plasticityIndex ?: 0f
            )
        } else {
            "No results"
        }

        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.ATTERBERG_LIMITS_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value

        if (state.boreholeId.isNullOrEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
            return
        }

        if (state.calculationResult == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)
        val llEntities = state.llSamples.toLLEntities(state.testId)
        val plEntities = state.plSamples.toPLEntities(state.testId)
        val resultEntity = state.calculationResult.copy(testId = state.testId)

        viewModelScope.launch {
            atterbergRepository.saveCompleteAtterbergTest(testEntity, llEntities, plEntities, resultEntity)
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        val exampleLL = listOf(
            LiquidLimitSample(blows = "34", waterContent = "31"),
            LiquidLimitSample(blows = "28", waterContent = "34.1"),
            LiquidLimitSample(blows = "22", waterContent = "36"),
            LiquidLimitSample(blows = "16", waterContent = "38")
        )
        val examplePL = listOf(
            PlasticLimitSample(waterContent = "20.8"),
            PlasticLimitSample(waterContent = "21.5"),
            PlasticLimitSample(waterContent = "22.2")
        )
        _uiState.update {
            it.copy(
                llSamples = exampleLL,
                plSamples = examplePL,
                testInfo = it.testInfo.copy(
                    sampleNo = "EXP-001",
                    sampleDescription = "Brown Silty Clay"
                )
            )
        }
        computeResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.calculationResult == null || state.boreholeId.isNullOrEmpty()) {
                onError("Please select a project/borehole and compute results first.")
                return@launch
            }

            try {
                // Fetch the latest project and borehole info from the database
                val borehole = projectDao.getBoreholeById(state.boreholeId!!).first() ?: throw IllegalStateException("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw IllegalStateException("Project not found for borehole.")

                val atterbergReport = AtterbergReport(
                    testId = state.testId,
                    testInfo = state.testInfo,
                    llSamples = state.llSamples,
                    plSamples = state.plSamples,
                    calculationResult = state.calculationResult,
                    project = project,
                    borehole = borehole
                )

                val profile = reportSettingsRepository.getOrganizationProfile()

                withContext(Dispatchers.IO) {
                    val reportsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "reports")
                    if (!reportsDir.exists()) reportsDir.mkdirs()
                    
                    val file = File(reportsDir, "Atterberg_Report_${state.testInfo.sampleNo}.pdf")
                    pdfReportEngine.generateAtterbergReport(project, borehole, atterbergReport, profile, file)

                    val authority = "${context.packageName}.provider"
                    val uri = FileProvider.getUriForFile(context, authority, file)
                    
                    withContext(Dispatchers.Main){
                        onComplete(uri)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main){
                    onError(e.message ?: "An unknown error occurred during PDF export.")
                }
            }
        }
    }
}
