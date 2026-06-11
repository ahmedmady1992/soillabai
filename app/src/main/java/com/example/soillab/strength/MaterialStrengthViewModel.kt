package com.example.soillab.strength

import android.content.Context
import android.net.Uri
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
import com.example.soillab.strength.repo.MaterialStrengthRepository
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.util.*
import kotlin.random.Random
import javax.inject.Inject

// --- Updated UI State ---
data class MaterialStrengthUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var testType: StrengthTestType = StrengthTestType.UCS,
    var data: MaterialStrengthData = MaterialStrengthData(),
    var result: MaterialStrengthResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class MaterialStrengthViewModel @Inject constructor(
    private val repository: MaterialStrengthRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<MaterialStrengthTest, MaterialStrengthUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(MaterialStrengthUiState())
    val uiState: StateFlow<MaterialStrengthUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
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
                    val loadedState = test.toUiState()
                    _uiState.update { 
                        loadedState.copy(isCalculated = loadedState.result != null) 
                    }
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

    fun onTestTypeChange(type: StrengthTestType) {
        _uiState.update { it.copy(testType = type, result = null, isCalculated = false) }
    }

    fun onInputChanged(diameter: String = _uiState.value.data.sampleDiameter, height: String = _uiState.value.data.sampleHeight, load: String = _uiState.value.data.peakLoad, deformation: String = _uiState.value.data.deformationAtPeak) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(sampleDiameter = diameter, sampleHeight = height, peakLoad = load, deformationAtPeak = deformation))
        }
        calculateStrength()
    }

    fun loadExampleData() {
        val isUcs = _uiState.value.testType == StrengthTestType.UCS
        val dia = 50.0 + Random.nextDouble(0.0, 50.0)
        val h = dia * 2.0
        val load = if (isUcs) 5.0 + Random.nextDouble(0.0, 20.0) else 2.0 + Random.nextDouble(0.0, 5.0)
        val def = if (isUcs) 2.0 + Random.nextDouble(0.0, 3.0) else "0.0"
        
        val newData = MaterialStrengthData(
            sampleDiameter = String.format(Locale.US, "%.1f", dia),
            sampleHeight = String.format(Locale.US, "%.1f", h),
            peakLoad = String.format(Locale.US, "%.2f", load),
            deformationAtPeak = if (isUcs) String.format(Locale.US, "%.2f", def) else "0.0"
        )
        _uiState.update {
            it.copy(
                data = newData,
                testInfo = it.testInfo.copy(
                    sampleNo = "STR-EXP-${Random.nextInt(100)}",
                    sampleDescription = "Specimen Example"
                )
            )
        }
        calculateStrength()
    }
    //endregion

    fun calculateStrength() {
        viewModelScope.launch {
            val state = _uiState.value
            
            // Map UI state to logic data object
            val logicData = com.example.soillab.strength.MaterialStrengthData(
                sampleDiameter = state.data.sampleDiameter,
                sampleHeight = state.data.sampleHeight,
                peakLoad = state.data.peakLoad,
                deformationAtPeak = state.data.deformationAtPeak
            )
            
            val result = MaterialStrengthCalculator.calculate(logicData, state.testType)
            if (result != null) {
                // Map Logic result to Entity result
                val mappedResult = com.example.soillab.strength.MaterialStrengthResult(
                    calculatedStress = result.calculatedStress,
                    resultUnit = result.resultUnit
                )
                _uiState.update { it.copy(result = mappedResult, isCalculated = true) }
            } else {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
            }
        }
    }

    override fun createSummary(test: MaterialStrengthTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "Strength: ${String.format(Locale.US, "%.2f", result.calculatedStress)} ${result.resultUnit} (${test.testType})"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.MATERIAL_STRENGTH.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_select_borehole)) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)

        viewModelScope.launch {
            repository.saveTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
         onError("PDF Export is currently under maintenance.")
    }
}
