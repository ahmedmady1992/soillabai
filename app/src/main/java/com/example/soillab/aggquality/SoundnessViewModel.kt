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
    val fractions: List<SoundnessFraction> = standardFractions(),
    val result: SoundnessTestResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
) {
    companion object {
        fun standardFractions(): List<SoundnessFraction> = listOf(
            SoundnessFraction("1 1/2\" - 1\""),
            SoundnessFraction("1\" - 3/4\""),
            SoundnessFraction("3/4\" - 1/2\""),
            SoundnessFraction("1/2\" - 3/8\""),
            SoundnessFraction("3/8\" - No. 4"),
            SoundnessFraction("No. 4 - No. 8")
        )
    }
}

@HiltViewModel
class SoundnessViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    userManager: UserManager,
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
                repository.getSoundnessTest(reportId, currentUserId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                    _uiState.update { it.copy(isCalculated = testDetails.test.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onSolutionTypeChange(type: SoundnessSolutionType) { _uiState.update { it.copy(solutionType = type) }; calculate() }
    fun onSpecLimitChange(limit: String) { _uiState.update { it.copy(specLimit = limit) }; calculate() }

    fun onFractionWeightChange(sieveSize: String, initial: String, final: String) {
        _uiState.update { state ->
            val updatedFractions = state.fractions.map {
                if (it.sieveSize == sieveSize) it.copy(initialWeight = initial, finalWeight = final) else it
            }
            state.copy(fractions = updatedFractions)
        }
        calculate()
    }

    fun loadExampleData() {
        val sieveSizes = SoundnessUiState.standardFractions().map { it.sieveSize }
        val updatedFractions = sieveSizes.map { size ->
            val init = 300.0 + kotlin.random.Random.nextDouble(0.0, 200.0)
            val loss = init * kotlin.random.Random.nextDouble(0.02, 0.15)
            SoundnessFraction(size, String.format(Locale.US, "%.1f", init), String.format(Locale.US, "%.1f", init - loss))
        }
        _uiState.update { it.copy(fractions = updatedFractions) }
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
            val logicData = SoundnessData(
                solutionType = state.solutionType,
                fractions = state.fractions.map { 
                    SoundnessFraction(it.sieveSize, it.initialWeight, it.finalWeight) 
                },
                specLimit = state.specLimit
            )
            
            val result = AggregateQualityCalculator.calculateSoundness(logicData)

            if (result != null) {
                val mappedResult = SoundnessTestResult(weightedAverageLoss = result.weightedAverageLoss)
                _uiState.update { it.copy(result = mappedResult, isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: SoundnessTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "Avg Loss: ${String.format(Locale.US, "%.1f", result.weightedAverageLoss)}% (${report.data.solutionType.name})"
        } else {
            "No results"
        }
        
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
            data = SoundnessData(state.solutionType, state.fractions.map { SoundnessFraction(it.sieveSize, it.initialWeight, it.finalWeight) }, state.specLimit),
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

    @Suppress("UNUSED_PARAMETER")
    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
         onError("PDF Export is currently under maintenance.")
    }
}
