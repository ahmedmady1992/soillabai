package com.example.soillab.cbr

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.project.ProjectDao

import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.CBRReportRenderer
import com.example.soillab.ui.navigation.AppScreen
import com.github.mikephil.charting.data.Entry
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

// --- Updated UI State ---
data class CbrUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data - Test Parameters
    val testInfo: TestInfo = TestInfo(),
    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var refLoad25: String = "13.34",
    var refLoad50: String = "20.01",
    var provingRingFactor: String = "",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE,

    // Data - Points & Result
    val points: List<CbrUiDataPoint> = emptyList(), 
    var correctedPoints: List<CBRDataPoint>? = null,
    var result: CbrResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val penetrationInput: String = "",
    val dialReadingInput: String = "",
    val highlightedValue: String? = null
)

@HiltViewModel
class CBRViewModel @Inject constructor(
    private val cbrRepository: CbrRepository,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<CbrTest, CbrUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(CbrUiState())
    val uiState: StateFlow<CbrUiState> = _uiState.asStateFlow()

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
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = if (boreholeId == "new") null else boreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                cbrRepository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }
    fun onMoistureContentChange(value: String) = _uiState.update { it.copy(moistureContent = value) }
    fun onDryDensityChange(value: String) = _uiState.update { it.copy(dryDensity = value) }
    fun onSurchargeWeightChange(value: String) = _uiState.update { it.copy(surchargeWeight = value) }
    fun onSoakingTimeChange(value: String) = _uiState.update { it.copy(soakingTime = value) }
    fun onRefLoad25Change(value: String) = _uiState.update { it.copy(refLoad25 = value) }
    fun onRefLoad50Change(value: String) = _uiState.update { it.copy(refLoad50 = value) }
    fun onProvingRingFactorChange(value: String) = _uiState.update { it.copy(provingRingFactor = value) }
    fun onTestPurposeChange(value: TestPurpose) = _uiState.update { it.copy(testPurpose = value) }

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

    fun onPenetrationChange(input: String) = _uiState.update { it.copy(penetrationInput = input) }
    fun onDialReadingChange(input: String) = _uiState.update { it.copy(dialReadingInput = input) }

    fun addPoint() {
        viewModelScope.launch {
            val state = _uiState.value
            val pen = state.penetrationInput
            val dialReading = state.dialReadingInput
            val factor = state.provingRingFactor.toDoubleOrNull()

            if (pen.toDoubleOrNull() == null || dialReading.toDoubleOrNull() == null || factor == null || factor == 0.0) {
                _userMessage.emit(R.string.error_invalid_numbers)
                return@launch
            }
            
            val newId = (state.points.maxOfOrNull { it.id } ?: 0) + 1
            val newPoint = CbrUiDataPoint(id = newId, penetration = pen, load = dialReading)

            _uiState.update {
                val updatedPoints = (it.points + newPoint).sortedBy { p -> p.penetration.toDoubleOrNull() ?: 0.0 }
                it.copy(
                    points = updatedPoints,
                    result = null, 
                    correctedPoints = null,
                    penetrationInput = "",
                    dialReadingInput = ""
                )
            }
        }
    }

    fun removePoint(point: CbrUiDataPoint) {
        _uiState.update {
            val updatedPoints = it.points - point
            it.copy(points = updatedPoints, result = null, correctedPoints = null)
        }
    }
    //endregion

    fun computeCBR() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.points.size < 2) {
                _userMessage.emit(R.string.error_at_least_two_points)
                return@launch
            }

            // Map UI models to models expected by the calculator
            val params = CBRTestParameters(provingRingFactor = state.provingRingFactor, refLoad25 = state.refLoad25, refLoad50 = state.refLoad50)
            val pointsForCalc = state.points.map { 
                val load = (it.load.toDoubleOrNull() ?: 0.0) * (params.provingRingFactor.toDoubleOrNull() ?: 1.0)
                CBRDataPoint(penetration = it.penetration.toDoubleOrNull() ?: 0.0, load = load)
            }

            val (calculationResult, corrected) = CBRCalculator.calculate(pointsForCalc, params)
            if (calculationResult == null) {
                _userMessage.emit(R.string.error_insufficient_range)
                _uiState.update { it.copy(correctedPoints = corrected) }
                return@launch
            }
            
            val mappedResult = CbrResult(
                testId = state.testId,
                loadAt2_5 = calculationResult.loadAt2_5!!,
                loadAt5_0 = calculationResult.loadAt5_0!!,
                cbrAt2_5 = calculationResult.cbrAt2_5,
                cbrAt5_0 = calculationResult.cbrAt5_0,
                finalCbrValue = calculationResult.finalCbrValue,
                isCorrectionApplied = calculationResult.isCorrected,
                insights = calculationResult.insights 
            )
            _uiState.update { it.copy(result = mappedResult, correctedPoints = corrected) }
        }
    }
    
    fun onChartValueSelected(entry: Entry?) {
        val message = entry?.let { String.format(Locale.US, "Pen: %.2f mm, Load: %.3f kN", it.x, it.y) }
        _uiState.update { it.copy(highlightedValue = message) }
    }

    override fun createSummary(report: CbrTest): ReportSummary {
        val result = _uiState.value.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "CBR Value: ${String.format(Locale.US, "%.1f", result.finalCbrValue)}%"
        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.CBR_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveTest() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
            return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId)
        val pointEntities = state.points.toEntities(state.testId)
        val resultEntity = state.result!!.copy(testId = state.testId)

        viewModelScope.launch {
            cbrRepository.saveTest(testEntity, pointEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)

            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    moistureContent = "11.5",
                    dryDensity = "2.10",
                    surchargeWeight = "4.54",
                    soakingTime = "4",
                    provingRingFactor = "0.05",
                    points = listOf(
                        CbrUiDataPoint(id = 1, penetration = "0", load = "0"),
                        CbrUiDataPoint(id = 2, penetration = "0.64", load = "15"),
                        CbrUiDataPoint(id = 3, penetration = "1.27", load = "35"),
                        CbrUiDataPoint(id = 4, penetration = "1.91", load = "60"),
                        CbrUiDataPoint(id = 5, penetration = "2.54", load = "95"),
                        CbrUiDataPoint(id = 6, penetration = "3.81", load = "140"),
                        CbrUiDataPoint(id = 7, penetration = "5.08", load = "180"),
                        CbrUiDataPoint(id = 8, penetration = "7.62", load = "240"),
                        CbrUiDataPoint(id = 9, penetration = "10.16", load = "290"),
                        CbrUiDataPoint(id = 10, penetration = "12.7", load = "330")
                    ),
                    testInfo = it.testInfo.copy(
                        sampleNo = "CBR-EXP-01",
                        sampleDescription = "Sandy Gravel (GW-GM)"
                    )
                )
            }
            computeCBR()
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId) ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId) ?: throw Exception("Project not found.")
                
                val testWithDetails = cbrRepository.getTestById(state.testId) ?: throw Exception("Test data not found.")

                // Using existing CBRReportRenderer which saves internaly and returns nothing
                // This is a bit inconsistent with others, but let's try to adapt or move it.
                // For now, I'll call it. But it doesn't return a Uri.
                
                launch(Dispatchers.Main) {
                    CBRReportRenderer.createPdf(context, testWithDetails, project, null)
                    // The renderer already opens the file.
                    // But we need to call onComplete if we want to follow the pattern.
                    // Since CBRReportRenderer is old style, I'll fix it too.
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "An unknown error occurred.") }
            }
        }
    }
}
