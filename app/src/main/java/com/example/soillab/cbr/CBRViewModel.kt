package com.example.soillab.cbr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject
import kotlin.math.abs

// Enhanced TestStandard enum to support multiple international standards
enum class TestStandard(
    val standardStress254: Double, // Load in kN for 13.2 kN standard load
    val standardStress508: Double, // Load in kN for 19.8 kN standard load
    val standardPenetrations: List<Double>,
    val defaultSurchargeKg: Double,
    val defaultSoakingDays: Int
) {
    ASTM(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 7.5, 10.0, 12.5), 4.54, 4),
    AASHTO(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 7.5, 10.0, 12.5), 4.54, 4),
    BS(13.2, 19.8, listOf(0.25, 0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0), 4.5, 4),
    EN(13.2, 19.8, listOf(0.25, 0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0), 4.5, 4),
    IS(13.2, 19.8, listOf(0.5, 1.0, 1.5, 2.0, 2.5, 4.0, 5.0, 7.5, 10.0, 12.5), 2.5, 4); // IS uses 2.5kg surcharge

    companion object {
        fun safeValueOf(name: String?): TestStandard {
            return try {
                valueOf(name ?: ASTM.name)
            } catch (_: IllegalArgumentException) {
                ASTM
            }
        }
    }
}

// --- UI State Structures ---

data class CbrUiState(
    val testType: CbrTestType = CbrTestType.DESIGN,
    val testInfo: TestInfo = TestInfo(testStandard = TestStandard.ASTM.name),
    val boreholeId: String? = null,
    val isApproved: Boolean = false,
    val isLoading: Boolean = false,
    val chartBitmap: Bitmap? = null,
    val singleSampleState: SingleSampleState = SingleSampleState(),
    val designState: DesignState = DesignState(),
    val validationErrors: Map<String, String> = emptyMap(),
    val showRestoreDraftDialog: Boolean = false,
    val draftToRestore: CbrTestWithDetails? = null
)

data class SingleSampleState(
    val testId: String = UUID.randomUUID().toString(),
    val points: List<CbrUiDataPoint> = emptyList(),
    val result: CBRCalculationResult? = null,
    var moistureContent: String = "",
    var dryDensity: String = "",
    var isSoaked: Boolean = true,
    var initialSwellReading: String = "",
    var finalSwellReading: String = "",
    val swellPercent: Double? = null,
    var provingRingFactor: String = "1.0",
    val penetrationInput: String = "",
    val dialReadingInput: String = "",
    var surchargeWeight: String = "4.54",
    var soakingTime: String = "4",
    val loadUnit: LoadUnit = LoadUnit.DIAL
)

data class DesignState(
    val designTestId: String = UUID.randomUUID().toString(),
    val proctorMDD: String = "",
    val targetCompaction: String = "95",
    val specimens: List<SpecimenState> = listOf(
        SpecimenState(blowCount = 10),
        SpecimenState(blowCount = 30),
        SpecimenState(blowCount = 65)
    ),
    val activeSpecimenIndex: Int = 0,
    val designCbrResult: Double? = null,
    val targetDensityResult: Double? = null,
    val loadUnit: LoadUnit = LoadUnit.DIAL
)

data class SpecimenState(
    val specimenId: String = UUID.randomUUID().toString(),
    val blowCount: Int,
    val achievedDryDensity: String = "",
    val moistureContent: String = "",
    val points: List<CbrUiDataPoint> = emptyList(),
    val result: CBRCalculationResult? = null,
    val penetrationInput: String = "",
    val dialReadingInput: String = "",
    var isSoaked: Boolean = true,
    var initialSwellReading: String = "",
    var finalSwellReading: String = "",
    val swellPercent: Double? = null
)

enum class CbrTestType { SINGLE, DESIGN }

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

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
        setupAutoSave()
    }
    private fun loadInitialData() {
        if (!isNewReport) {
            viewModelScope.launch {
                cbrRepository.getTestWithDetails(reportId).collectLatest { testWithDetails ->
                    testWithDetails?.let {
                        _uiState.value = mapEntityToUiState(it)
                    }
                }
            }
        } else {
            _uiState.value = CbrUiState(testInfo = createNewTestInfo())
        }
    }


    @OptIn(FlowPreview::class)
    private fun setupAutoSave() {
        viewModelScope.launch {
            _uiState.debounce(2000).collect { state ->
                if (!isNewReport && !state.isApproved) saveDraft()
            }
        }
    }


    @Suppress("unused")
    fun restoreDraft() { /* ... */ }
    @Suppress("unused")
    fun discardDraft() { /* ... */ }
    private fun saveDraft() {
        viewModelScope.launch {
            cbrRepository.saveCbrTest(mapUiStateToEntity(_uiState.value))
            _userMessage.emit("Draft saved")
        }
    }

    private fun validateInput(field: String, value: String): Boolean {
        val doubleValue = value.toDoubleOrNull()
        val isValid = when (field) {
            "moistureContent" -> doubleValue != null && doubleValue in 0.0..100.0
            "dryDensity", "proctorMDD", "achievedDryDensity" -> doubleValue != null && doubleValue > 0.5 && doubleValue < 3.5
            "targetCompaction" -> doubleValue != null && doubleValue in 50.0..150.0
            else -> value.toDoubleOrNull() != null
        }
        _uiState.update {
            val errors = it.validationErrors.toMutableMap()
            if (isValid) errors.remove(field) else errors[field] = "Invalid value"
            it.copy(validationErrors = errors)
        }
        return isValid
    }

    // --- Event Handlers ---
    fun onTestTypeChange(testType: CbrTestType) = _uiState.update { it.copy(testType = testType) }
    fun onTestInfoChange(info: TestInfo) = _uiState.update { it.copy(testInfo = info) }

    fun onStandardChange(standard: TestStandard) {
        val standardPoints = standard.standardPenetrations.mapIndexed { index, penetration ->
            CbrUiDataPoint(id = index + 1, penetration = penetration.toString(), load = "")
        }
        _uiState.update {
            val newState = it.copy(
                testInfo = it.testInfo.copy(testStandard = standard.name),
                singleSampleState = it.singleSampleState.copy(
                    points = if(it.testType == CbrTestType.SINGLE) standardPoints else it.singleSampleState.points,
                    surchargeWeight = standard.defaultSurchargeKg.toString(),
                    soakingTime = standard.defaultSoakingDays.toString()
                )
            )
            if (it.testType == CbrTestType.DESIGN) {
                val activeIndex = newState.designState.activeSpecimenIndex
                updateSpecimen(activeIndex) { spec -> spec.copy(points = standardPoints) }
            }
            newState
        }
    }

    fun onLoadUnitChange(unit: LoadUnit) {
        _uiState.update {
            if (it.testType == CbrTestType.SINGLE) {
                it.copy(singleSampleState = it.singleSampleState.copy(loadUnit = unit))
            } else {
                it.copy(designState = it.designState.copy(loadUnit = unit))
            }
        }
    }

    // --- Borehole Linking ---
    fun onBoreholeSelected(project: Project, borehole: Borehole) = _uiState.update {
        it.copy(boreholeId = borehole.boreholeId.toString(), testInfo = it.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName, projectName = project.projectName, clientName = project.clientName ?: "", location = project.location ?: ""))
    }
    fun onBoreholeCreated(borehole: Borehole) = _uiState.update {
        it.copy(boreholeId = borehole.boreholeId.toString(), testInfo = it.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName))
    }

    // --- Input Handlers ---
    fun onSingleMoistureChange(value: String) { validateInput("moistureContent", value); _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(moistureContent = value)) } }
    fun onSingleDensityChange(value: String) { validateInput("dryDensity", value); _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dryDensity = value)) } }
    @Suppress("unused")
    fun onProctorMDDChange(value: String) { validateInput("proctorMDD", value); _uiState.update { it.copy(designState = it.designState.copy(proctorMDD = value)) } }
    @Suppress("unused")
    fun onTargetCompactionChange(value: String) { validateInput("targetCompaction", value); _uiState.update { it.copy(designState = it.designState.copy(targetCompaction = value)) } }
    @Suppress("unused")
    fun onSpecimenAchievedDryDensityChange(index: Int, value: String) { validateInput("achievedDryDensity", value); updateSpecimen(index) { it.copy(achievedDryDensity = value) } }
    @Suppress("unused")
    fun onSpecimenMoistureContentChange(index: Int, value: String) { validateInput("moistureContent", value); updateSpecimen(index) { it.copy(moistureContent = value) } }
    fun onSingleProvingRingFactorChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(provingRingFactor = value)) }
    fun onSinglePenetrationChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(penetrationInput = value)) }
    fun onSingleDialReadingChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dialReadingInput = value)) }
    fun onSingleInitialSwellReadingChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(initialSwellReading = value)) }
    fun onSingleFinalSwellReadingChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(finalSwellReading = value)) }

    // --- Design Test Handlers for Swell and Load-Penetration ---
    fun onSpecimenInitialSwellReadingChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(initialSwellReading = value) }
    }

    fun onSpecimenFinalSwellReadingChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(finalSwellReading = value) }
    }

    fun onSpecimenPenetrationChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(penetrationInput = value) }
    }

    fun onSpecimenDialReadingChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(dialReadingInput = value) }
    }

    fun addSinglePoint() {
        val state = _uiState.value.singleSampleState
        val penetration = state.penetrationInput.toDoubleOrNull()
        val load = state.dialReadingInput.toDoubleOrNull()
        if (penetration == null || load == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers)) }
            return
        }
        if (state.points.any { it.penetration.toDoubleOrNull() == penetration }) {
            viewModelScope.launch { _userMessage.emit("Error: Penetration value already exists.") }
            return
        }
        state.points.lastOrNull()?.load?.toDoubleOrNull()?.let {
            if (load < it) {
                viewModelScope.launch { _userMessage.emit("Warning: Load should generally increase with penetration.") }
            }
        }
        val newPoint = CbrUiDataPoint((state.points.maxOfOrNull { it.id } ?: 0) + 1, state.penetrationInput, state.dialReadingInput)
        _uiState.update {
            val updatedPoints = (it.singleSampleState.points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            it.copy(singleSampleState = it.singleSampleState.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = ""))
        }
    }
    fun removeSinglePoint(point: CbrUiDataPoint) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(points = it.singleSampleState.points.filter { p -> p.id != point.id })) }

    // --- Design Test Handlers ---
    private fun updateSpecimen(index: Int, update: (SpecimenState) -> SpecimenState) = _uiState.update { state ->
        val updatedSpecimens = state.designState.specimens.toMutableList()
        updatedSpecimens[index] = update(updatedSpecimens[index])
        state.copy(designState = state.designState.copy(specimens = updatedSpecimens))
    }
    @Suppress("unused")
    fun addSpecimenPoint() {
        val state = _uiState.value; val idx = state.designState.activeSpecimenIndex; val spec = state.designState.specimens[idx]
        val penetration = spec.penetrationInput.toDoubleOrNull()
        val load = spec.dialReadingInput.toDoubleOrNull()
        if (penetration == null || load == null) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers))}; return }
        if (spec.points.any { it.penetration.toDoubleOrNull() == penetration }) {
            viewModelScope.launch { _userMessage.emit("Error: Penetration value already exists.") }
            return
        }
        val newPoint = CbrUiDataPoint((spec.points.maxOfOrNull { it.id } ?: 0) + 1, spec.penetrationInput, spec.dialReadingInput)
        updateSpecimen(idx) {
            val updatedPoints = (it.points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            it.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = "")
        }
    }
    @Suppress("unused")
    fun removeSpecimenPoint(point: CbrUiDataPoint) {
        val idx = _uiState.value.designState.activeSpecimenIndex
        updateSpecimen(idx) { it.copy(points = it.points.filter { p -> p.id != point.id }) }
    }

    // --- Computations ---
    fun compute() {
        if (_uiState.value.validationErrors.isNotEmpty()) {
            viewModelScope.launch { _userMessage.emit("Please fix validation errors before computing.") }
            return
        }
        if (_uiState.value.testType == CbrTestType.DESIGN) computeDesignCBR() else computeSingleCBR()
    }

    private fun calculateSwell(initial: String, final: String): Double? {
        val i = initial.toDoubleOrNull(); val f = final.toDoubleOrNull()
        val specimenHeightMm = 116.43 // ASTM standard
        return if (i != null && f != null) abs(f - i) / specimenHeightMm * 100.0 else null
    }

    private fun convertLoadToKN(load: Double, unit: LoadUnit, factor: Double): Double {
        return when (unit) {
            LoadUnit.DIAL -> load * factor
            LoadUnit.KG -> load * 9.80665 / 1000.0
            LoadUnit.N -> load / 1000.0
            LoadUnit.LB -> load * 4.44822 / 1000.0
            LoadUnit.KN -> load
        }
    }

    private fun computeSingleCBR() {
        val state = _uiState.value.singleSampleState
        val swell = calculateSwell(state.initialSwellReading, state.finalSwellReading)
        val factor = state.provingRingFactor.toDoubleOrNull() ?: 1.0
        val standard = TestStandard.safeValueOf(_uiState.value.testInfo.testStandard)

        val points = state.points.mapNotNull { p ->
            p.penetration.toDoubleOrNull()?.let { pen ->
                p.load.toDoubleOrNull()?.let { loadReading ->
                    val loadInKN = convertLoadToKN(loadReading, state.loadUnit, factor)
                    CBRDataPoint(pen, loadInKN)
                }
            }
        }

        if (points.size < 2) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_at_least_two_points)) }
            return
        }

        val params = CBRTestParameters(
            refLoad25 = standard.standardStress254.toString(),
            refLoad50 = standard.standardStress508.toString()
        )
        val result = CBRCalculator.calculate(points, params)
        _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(result = result, swellPercent = swell)) }
    }

    private fun computeDesignCBR() {
        val designState = _uiState.value.designState
        val proctorMDD = designState.proctorMDD.toDoubleOrNull()
        val targetCompaction = designState.targetCompaction.toDoubleOrNull()
        val factor = _uiState.value.singleSampleState.provingRingFactor.toDoubleOrNull() ?: 1.0
        val standard = TestStandard.safeValueOf(_uiState.value.testInfo.testStandard)
        val params = CBRTestParameters(
            refLoad25 = standard.standardStress254.toString(),
            refLoad50 = standard.standardStress508.toString()
        )

        if (proctorMDD == null || targetCompaction == null) { return }

        val updatedSpecimens = designState.specimens.map { spec ->
            val swell = calculateSwell(spec.initialSwellReading, spec.finalSwellReading)
            val points = spec.points.mapNotNull { p ->
                p.penetration.toDoubleOrNull()?.let { pen ->
                    p.load.toDoubleOrNull()?.let { loadReading ->
                         val loadInKN = convertLoadToKN(loadReading, designState.loadUnit, factor)
                         CBRDataPoint(pen, loadInKN)
                    }
                }
            }
            if (points.size < 2) {
                spec.copy(result = null, swellPercent = swell)
            } else {
                val result = CBRCalculator.calculate(points, params)
                spec.copy(result = result, swellPercent = swell)
            }
        }
        val specResults = updatedSpecimens.mapNotNull { s -> s.result?.finalCbrValue?.let { cbr -> s.achievedDryDensity.toDoubleOrNull()?.let { dens -> DesignCbrCalculator.SpecimenResult(dens, cbr) } } }
        if (specResults.size < 2) {
            _uiState.update { it.copy(designState = it.designState.copy(specimens = updatedSpecimens)) }
            return
        }
        val targetDensity = (targetCompaction / 100.0) * proctorMDD
        val designCbr = DesignCbrCalculator.calculate(specResults, targetDensity)
        _uiState.update { it.copy(designState = it.designState.copy(specimens = updatedSpecimens, designCbrResult = designCbr, targetDensityResult = targetDensity)) }
    }


    fun loadExampleData() {
        viewModelScope.launch { if (_uiState.value.testType == CbrTestType.SINGLE) loadSingleSampleExample() else loadDesignExampleData() }
    }
    private fun loadSingleSampleExample() {
        _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(moistureContent = "11.5", dryDensity = "2.10", provingRingFactor = "0.05", initialSwellReading = "0.12", finalSwellReading = "1.85", points = listOf(
            CbrUiDataPoint(1,"0.64","15"), CbrUiDataPoint(2,"1.27","35"), CbrUiDataPoint(3,"1.91","60"), CbrUiDataPoint(4,"2.54","95"), CbrUiDataPoint(5,"3.81","140"), CbrUiDataPoint(6,"5.08","180"), CbrUiDataPoint(7,"7.62","240"), CbrUiDataPoint(8,"10.16","290"), CbrUiDataPoint(9,"12.7","330")
        ), loadUnit = LoadUnit.DIAL), testInfo = it.testInfo.copy(sampleNo = "CBR-SINGLE-01", testStandard = TestStandard.ASTM.name)) }
        compute()
    }
    private fun loadDesignExampleData() {
        _uiState.update {
            it.copy(
                // The proving ring factor is shared state for now
                singleSampleState = it.singleSampleState.copy(provingRingFactor = "0.05"),
                designState = it.designState.copy(
                    proctorMDD = "2.15",
                    targetCompaction = "95",
                    loadUnit = LoadUnit.DIAL,
                    specimens = listOf(
                        SpecimenState(
                            blowCount = 10, achievedDryDensity = "1.98", moistureContent = "12.1",
                            initialSwellReading = "0.21", finalSwellReading = "2.15",
                            points = listOf(
                                CbrUiDataPoint(1, "1.27", "8.5"), CbrUiDataPoint(2, "2.54", "15.2"),
                                CbrUiDataPoint(3, "5.08", "22.1"), CbrUiDataPoint(4, "7.62", "26.8")
                            )
                        ),
                        SpecimenState(
                            blowCount = 30, achievedDryDensity = "2.09", moistureContent = "12.3",
                            initialSwellReading = "0.18", finalSwellReading = "1.99",
                            points = listOf(
                                CbrUiDataPoint(1, "1.27", "21.0"), CbrUiDataPoint(2, "2.54", "38.5"),
                                CbrUiDataPoint(3, "5.08", "55.9"), CbrUiDataPoint(4, "7.62", "69.1")
                            )
                        ),
                        SpecimenState(
                            blowCount = 65, achievedDryDensity = "2.18", moistureContent = "12.2",
                            initialSwellReading = "0.11", finalSwellReading = "1.54",
                            points = listOf(
                                CbrUiDataPoint(1, "1.27", "44.6"), CbrUiDataPoint(2, "2.54", "82.3"),
                                CbrUiDataPoint(3, "5.08", "118.0"), CbrUiDataPoint(4, "7.62", "143.2")
                            )
                        )
                    )
                ),
                testInfo = it.testInfo.copy(
                    sampleNo = "CBR-DESIGN-01",
                    testStandard = TestStandard.ASTM.name
                )
            )
        }
        compute()
    }

    fun setChartBitmap(bitmap: Bitmap) = _uiState.update { it.copy(chartBitmap = bitmap) }
    fun saveReport() {
        val state = _uiState.value
        val entity = mapUiStateToEntity(state)
        executeSave(entity.test) {
            cbrRepository.saveCbrTest(entity)
        }
        viewModelScope.launch {
            _userMessage.emit("Report saved successfully")
        }
    }


    override fun createSummary(report: CbrTest): ReportSummary = ReportSummary(report.testId, report.boreholeId, "CBR", report.testInfo.sampleNo, report.testInfo.testDate, System.currentTimeMillis(), _uiState.value.singleSampleState.result?.let { "CBR: ${String.format(Locale.US, "%.1f", it.finalCbrValue)}%" } ?: "No results")
    @Suppress("unused")
    private fun createDesignSummary(test: DesignCbrTest): ReportSummary = ReportSummary(test.designTestId, test.boreholeId, "Design CBR", test.testInfo.sampleNo, test.testInfo.testDate, System.currentTimeMillis(), "Design CBR: ${String.format(Locale.US, "%.1f", test.designCbrValue ?: 0.0)}%")

    fun exportToPdf(onComplete: (Uri?) -> Unit, onError: (Throwable) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.boreholeId == null) {
                _userMessage.emit("Please link a borehole before exporting.")
                onError(IllegalStateException("Borehole not linked"))
                return@launch
            }

            val borehole = projectDao.getBoreholeById(state.boreholeId).first()
            val project = borehole?.let { projectDao.getProjectById(it.projectId).first() }

            if (borehole == null || project == null) {
                _userMessage.emit("Could not find project and borehole information.")
                onError(IllegalStateException("Project or borehole information missing"))
                return@launch
            }

            try {
                val fileName = "CBR_Report_${state.testInfo.sampleNo}.pdf"
                val tempFile = withContext(Dispatchers.IO) {
                    File.createTempFile("cbr_", ".pdf", context.cacheDir)
                }

                if (state.testType == CbrTestType.SINGLE) {
                    val testDetails = mapUiStateToEntity(state)
                    CBRReportRenderer.renderToPdf(testDetails, project, borehole, state.chartBitmap, tempFile)
                } else {
                    // Note: Design PDF rendering is simplified. You might need to expand this.
                    val designTest = DesignCbrTest(designTestId = state.designState.designTestId, boreholeId = state.boreholeId, testInfo = state.testInfo, proctorMDD = 0.0, targetCompactionPercent = 0.0)
                    val specimens = emptyList<CbrSpecimenWithPoints>() // Placeholder
                    val details = DesignCbrTestWithDetails(designTest, specimens)
                    CBRReportRenderer.renderDesignToPdf(details, project, borehole, state.chartBitmap, "", tempFile)
                }


                val uri = saveFileToPublicDownloads(tempFile, fileName)
                onComplete(uri)
            } catch (e: Exception) {
                _userMessage.emit("Error exporting PDF: ${e.message}")
                onError(e)
            }
        }
    }


    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

            uri?.let {
                try {
                    resolver.openOutputStream(it).use { outputStream ->
                        FileInputStream(tempFile).use { inputStream ->
                            inputStream.copyTo(outputStream!!)
                        }
                    }
                    tempFile.delete()
                    return it
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            val newFile = File(downloadsDir, fileName)
            try {
                FileInputStream(tempFile).use { inputStream ->
                    newFile.outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                tempFile.delete()
                return Uri.fromFile(newFile)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return null
    }


    private fun mapUiStateToEntity(state: CbrUiState): CbrTestWithDetails {
        val test = CbrTest(
            testId = state.singleSampleState.testId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            moistureContent = state.singleSampleState.moistureContent,
            dryDensity = state.singleSampleState.dryDensity,
            isSoaked = state.singleSampleState.isSoaked,
            initialSwellReading = state.singleSampleState.initialSwellReading,
            finalSwellReading = state.singleSampleState.finalSwellReading,
            swellPercent = state.singleSampleState.swellPercent,
            provingRingFactor = state.singleSampleState.provingRingFactor,
            surchargeWeight = state.singleSampleState.surchargeWeight,
            soakingTime = state.singleSampleState.soakingTime,
            loadUnit = state.singleSampleState.loadUnit.name,
            finalCbrValue = state.singleSampleState.result?.finalCbrValue
        )
        val points = state.singleSampleState.points.map {
            CbrDataPointEntity(
                id = it.id,
                testId = test.testId,
                penetration = it.penetration.toDoubleOrNull() ?: 0.0,
                dialReading = it.load.toDoubleOrNull() ?: 0.0
            )
        }
        return CbrTestWithDetails(test, points, result = null)
    }

    private fun mapEntityToUiState(entity: CbrTestWithDetails): CbrUiState {
        val test = entity.test
        val points = entity.points.map {
            CbrUiDataPoint(
                id = it.id,
                penetration = it.penetration.toString(),
                load = it.dialReading.toString()
            )
        }
        val singleState = SingleSampleState(
            testId = test.testId,
            points = points,
            moistureContent = test.moistureContent,
            dryDensity = test.dryDensity,
            isSoaked = test.isSoaked,
            initialSwellReading = test.initialSwellReading,
            finalSwellReading = test.finalSwellReading,
            swellPercent = test.swellPercent,
            provingRingFactor = test.provingRingFactor,
            surchargeWeight = test.surchargeWeight,
            soakingTime = test.soakingTime,
            loadUnit = LoadUnit.valueOf(test.loadUnit)
        )
        return CbrUiState(
            boreholeId = test.boreholeId,
            testInfo = test.testInfo,
            singleSampleState = singleState
            // Note: Design state not mapped yet
        )
    }

    fun onSpecimenSelected(index: Int) {
        _uiState.update { it.copy(designState = it.designState.copy(activeSpecimenIndex = index)) }
    }
}
