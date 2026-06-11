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
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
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
import kotlin.math.pow
import kotlin.random.Random

// --- UI State Structures ---

data class CbrUiState(
    val testType: CbrTestType = CbrTestType.DESIGN,
    val testInfo: TestInfo = TestInfo(testStandard = TestStandard.ASTM.name),
    val boreholeId: String? = null,
    val isApproved: Boolean = false,
    val isLoading: Boolean = false,
    val chartBitmap: Bitmap? = null,
    val designMultiCurveBitmap: Bitmap? = null,
    val singleSampleState: SingleSampleState = SingleSampleState(),
    val designState: DesignState = DesignState(),
    val validationErrors: Map<String, String> = emptyMap(),
    val showRestoreDraftDialog: Boolean = false,
    val draftToRestore: CbrTestWithDetails? = null,
    
    // Ecosystem Link State
    val showProctorSelector: Boolean = false,
    val availableProctorTests: List<com.example.soillab.proctor.ProctorTestWithDetails> = emptyList(),
    val selectedProctorTest: com.example.soillab.proctor.ProctorTestWithDetails? = null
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
    private val proctorRepository: com.example.soillab.proctor.repo.ProctorRepository,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<CbrTest, CbrUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(CbrUiState())
    val uiState: StateFlow<CbrUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _calculationTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loadInitialData()
        setupCalculationDebounce()
        setupAutoSave()
    }

    @OptIn(FlowPreview::class)
    private fun setupCalculationDebounce() {
        _calculationTrigger
            .debounce(300)
            .onEach { performCalculation() }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        if (!isNewReport) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                
                // 1. Try to load as Design CBR Test FIRST (as it's more specific)
                val designTest = cbrRepository.getDesignTestById(reportId, currentUserId)
                if (designTest != null && designTest.specimens.isNotEmpty()) {
                    _uiState.update { it.copy(
                        testType = CbrTestType.DESIGN,
                        boreholeId = designTest.designTest.boreholeId,
                        testInfo = designTest.designTest.testInfo,
                        designState = designTest.toDesignState(),
                        isLoading = false
                    ) }
                } else {
                    // 2. Try to load as Single Sample Test
                    val singleTest = cbrRepository.getTestWithDetails(reportId, currentUserId).firstOrNull()
                    if (singleTest != null) {
                        _uiState.value = mapEntityToUiState(singleTest).copy(testType = CbrTestType.SINGLE, isLoading = false)
                    } else {
                        _uiState.update { it.copy(isLoading = false) }
                        _userMessage.emit("Report data not found.")
                    }
                }
            }
        } else {
            _uiState.update { it.copy(
                boreholeId = safeBoreholeId,
                testInfo = createNewTestInfo()
            ) }
        }
        
        // Update borehole info when it's loaded from BaseReportViewModel
        viewModelScope.launch {
            borehole.collect { bh ->
                if (bh != null) {
                    val project = projectDao.getProjectById(bh.projectId, currentUserId).firstOrNull()
                    _uiState.update { it.copy(
                        boreholeId = bh.boreholeId,
                        testInfo = it.testInfo.copy(
                            boreholeId = bh.boreholeId,
                            boreholeNo = bh.boreholeName,
                            projectName = project?.projectName ?: it.testInfo.projectName,
                            clientName = project?.clientName ?: it.testInfo.clientName,
                            location = project?.location ?: it.testInfo.location
                        )
                    ) }
                }
            }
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
                val updatedSpecimens = newState.designState.specimens.toMutableList()
                updatedSpecimens[activeIndex] = updatedSpecimens[activeIndex].copy(points = standardPoints)
                return@update newState.copy(designState = newState.designState.copy(specimens = updatedSpecimens))
            }
            newState
        }
        compute()
    }

    fun onLoadUnitChange(unit: LoadUnit) {
        _uiState.update {
            if (it.testType == CbrTestType.SINGLE) {
                it.copy(singleSampleState = it.singleSampleState.copy(loadUnit = unit))
            } else {
                it.copy(designState = it.designState.copy(loadUnit = unit))
            }
        }
        compute()
    }

    // --- Borehole Linking ---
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

    // --- Proctor Ecosystem Link ---
    fun toggleProctorSelector(show: Boolean) {
        _uiState.update { it.copy(showProctorSelector = show) }
        if (show) fetchProctorReports()
    }

    private fun fetchProctorReports() {
        viewModelScope.launch {
            val bhId = safeBoreholeId ?: boreholeId
            if (bhId != null && bhId != "new") {
                proctorRepository.getTestsForBorehole(bhId, currentUserId).collect { tests ->
                    if (tests.isNotEmpty()) {
                        _uiState.update { it.copy(availableProctorTests = tests) }
                    } else {
                        fetchAllUserProctorTests()
                    }
                }
            } else {
                fetchAllUserProctorTests()
            }
        }
    }

    private fun fetchAllUserProctorTests() {
        viewModelScope.launch {
            proctorRepository.getTestsForUser(currentUserId).collect { tests ->
                _uiState.update { it.copy(availableProctorTests = tests) }
            }
        }
    }

    fun onProctorReportSelected(proctor: com.example.soillab.proctor.ProctorTestWithDetails?) {
        if (proctor == null) {
            _uiState.update { it.copy(selectedProctorTest = null, showProctorSelector = false) }
            return
        }

        val mdd = proctor.result?.maxDryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: ""
        val omc = proctor.result?.optimumMoistureContent?.let { String.format(Locale.US, "%.1f", it) } ?: ""

        _uiState.update { state ->
            val updatedState = if (state.testType == CbrTestType.DESIGN) {
                state.copy(designState = state.designState.copy(proctorMDD = mdd))
            } else {
                state.copy(singleSampleState = state.singleSampleState.copy(dryDensity = mdd, moistureContent = omc))
            }
            updatedState.copy(selectedProctorTest = proctor, showProctorSelector = false)
        }
        compute()
    }

    // --- Input Handlers ---
    fun onSingleMoistureChange(value: String) { validateInput("moistureContent", value); _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(moistureContent = value)) }; compute() }
    fun onSingleDensityChange(value: String) { validateInput("dryDensity", value); _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dryDensity = value)) }; compute() }
    fun onProctorMDDChange(value: String) { validateInput("proctorMDD", value); _uiState.update { it.copy(designState = it.designState.copy(proctorMDD = value)) }; compute() }
    fun onTargetCompactionChange(value: String) { validateInput("targetCompaction", value); _uiState.update { it.copy(designState = it.designState.copy(targetCompaction = value)) }; compute() }
    fun onSpecimenAchievedDryDensityChange(index: Int, value: String) { validateInput("achievedDryDensity", value); updateSpecimen(index) { it.copy(achievedDryDensity = value) }; compute() }
    fun onSpecimenMoistureContentChange(index: Int, value: String) { validateInput("moistureContent", value); updateSpecimen(index) { it.copy(moistureContent = value) }; compute() }
    fun onSingleProvingRingFactorChange(value: String) { _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(provingRingFactor = value)) }; compute() }
    fun onSinglePenetrationChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(penetrationInput = value)) }
    fun onSingleDialReadingChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dialReadingInput = value)) }
    fun onSingleInitialSwellReadingChange(value: String) { _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(initialSwellReading = value)) }; compute() }
    fun onSingleFinalSwellReadingChange(value: String) { _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(finalSwellReading = value)) }; compute() }

    fun onSpecimenInitialSwellReadingChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(initialSwellReading = value) }
        compute()
    }

    fun onSpecimenFinalSwellReadingChange(index: Int, value: String) { 
        updateSpecimen(index) { it.copy(finalSwellReading = value) }
        compute()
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
        val newPoint = CbrUiDataPoint((state.points.maxOfOrNull { it.id } ?: 0) + 1, state.penetrationInput, state.dialReadingInput)
        _uiState.update {
            val updatedPoints = (it.singleSampleState.points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            it.copy(singleSampleState = it.singleSampleState.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = ""))
        }
        compute()
    }
    fun removeSinglePoint(point: CbrUiDataPoint) {
        _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(points = it.singleSampleState.points.filter { p -> p.id != point.id })) }
        compute()
    }

    private fun updateSpecimen(index: Int, update: (SpecimenState) -> SpecimenState) = _uiState.update { state ->
        val updatedSpecimens = state.designState.specimens.toMutableList()
        updatedSpecimens[index] = update(updatedSpecimens[index])
        state.copy(designState = state.designState.copy(specimens = updatedSpecimens))
    }

    fun addSpecimenPoint() {
        val state = _uiState.value; val idx = state.designState.activeSpecimenIndex; val spec = state.designState.specimens[idx]
        val penetration = spec.penetrationInput.toDoubleOrNull()
        val load = spec.dialReadingInput.toDoubleOrNull()
        if (penetration == null || load == null) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers))}; return }
        val newPoint = CbrUiDataPoint((spec.points.maxOfOrNull { it.id } ?: 0) + 1, spec.penetrationInput, spec.dialReadingInput)
        updateSpecimen(idx) {
            val updatedPoints = (it.points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            it.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = "")
        }
        compute()
    }

    fun removeSpecimenPoint(point: CbrUiDataPoint) {
        val idx = _uiState.value.designState.activeSpecimenIndex
        updateSpecimen(idx) { it.copy(points = it.points.filter { p -> p.id != point.id }) }
        compute()
    }

    // --- Computations ---
    fun compute() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        if (_uiState.value.validationErrors.isNotEmpty()) return
        
        viewModelScope.launch(Dispatchers.Default) {
            if (_uiState.value.testType == CbrTestType.DESIGN) performDesignCBR() else performSingleCBR()
        }
    }

    private fun calculateSwell(initial: String, final: String): Double? {
        val i = initial.toDoubleOrNull(); val f = final.toDoubleOrNull()
        val specimenHeightMm = 116.43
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

    private fun performSingleCBR() {
        val state = _uiState.value.singleSampleState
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
        if (points.size < 3) return

        val params = CBRTestParameters(refLoad25 = standard.standardStress254.toString(), refLoad50 = standard.standardStress508.toString())
        val result = CBRCalculator.calculate(points, params)
        val swell = calculateSwell(state.initialSwellReading, state.finalSwellReading)

        _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(result = result, swellPercent = swell)) }
    }

    private fun performDesignCBR() {
        val designState = _uiState.value.designState
        val proctorMDD = designState.proctorMDD.toDoubleOrNull()
        val targetCompaction = designState.targetCompaction.toDoubleOrNull()
        val factor = _uiState.value.singleSampleState.provingRingFactor.toDoubleOrNull() ?: 1.0
        val standard = TestStandard.safeValueOf(_uiState.value.testInfo.testStandard)
        val params = CBRTestParameters(refLoad25 = standard.standardStress254.toString(), refLoad50 = standard.standardStress508.toString())

        if (proctorMDD == null || targetCompaction == null) return

        val updatedSpecimens = designState.specimens.map { spec ->
            val points = spec.points.mapNotNull { p ->
                p.penetration.toDoubleOrNull()?.let { pen ->
                    p.load.toDoubleOrNull()?.let { loadReading ->
                         val loadInKN = convertLoadToKN(loadReading, designState.loadUnit, factor)
                         CBRDataPoint(pen, loadInKN)
                    }
                }
            }
            val result = if (points.size < 3) null else CBRCalculator.calculate(points, params)
            val swell = calculateSwell(spec.initialSwellReading, spec.finalSwellReading)
            spec.copy(result = result, swellPercent = swell)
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
        viewModelScope.launch { 
            if (_uiState.value.testType == CbrTestType.SINGLE) generateRealisticSingleExample()
            else generateRealisticDesignExample()
            compute()
        }
    }

    private fun generateRealisticSingleExample() {
        val targetCbr = listOf(4.0, 15.0, 60.0).random()
        val provingRingFactor = 0.0485
        val standard = TestStandard.ASTM
        val points = generateRealisticPoints(targetCbr, standard.standardStress254, provingRingFactor)
        val initialSwell = Random.nextDouble(0.0, 1.5)
        val finalSwell = initialSwell + (targetCbr / 100.0 * Random.nextDouble(0.5, 4.0))

        _uiState.update { 
            it.copy(
                singleSampleState = it.singleSampleState.copy(
                    moistureContent = String.format("%.1f", Random.nextDouble(8.0, 18.0)),
                    dryDensity = String.format("%.2f", Random.nextDouble(1.8, 2.2)),
                    provingRingFactor = provingRingFactor.toString(),
                    initialSwellReading = String.format("%.2f", initialSwell),
                    finalSwellReading = String.format("%.2f", finalSwell),
                    points = points,
                    loadUnit = LoadUnit.DIAL
                ),
                testInfo = it.testInfo.copy(sampleNo = "CBR-EXP-${Random.nextInt(1000, 9999)}", testStandard = standard.name)
            )
        }
    }

    private fun generateRealisticDesignExample() {
        val baseCbr = Random.nextDouble(10.0, 30.0)
        val provingRingFactor = 0.0485
        val proctorMDD = Random.nextDouble(1.9, 2.2)
        val standard = TestStandard.ASTM

        val specimens = listOf(10, 30, 65).mapIndexed { idx, blows ->
            val cbrFactor = (idx + 1) * 0.8
            val targetCbr = baseCbr * cbrFactor
            val density = proctorMDD * (0.88 + (idx * 0.05))
            SpecimenState(
                blowCount = blows,
                achievedDryDensity = String.format("%.2f", density),
                moistureContent = String.format("%.1f", Random.nextDouble(10.0, 14.0)),
                initialSwellReading = "0.00",
                finalSwellReading = String.format("%.2f", Random.nextDouble(0.1, 0.5)),
                points = generateRealisticPoints(targetCbr, standard.standardStress254, provingRingFactor)
            )
        }

        _uiState.update { 
            it.copy(
                singleSampleState = it.singleSampleState.copy(provingRingFactor = provingRingFactor.toString()),
                designState = it.designState.copy(
                    proctorMDD = String.format("%.2f", proctorMDD),
                    targetCompaction = "95",
                    specimens = specimens,
                    loadUnit = LoadUnit.DIAL
                ),
                testInfo = it.testInfo.copy(sampleNo = "DSGN-EXP-${Random.nextInt(100, 999)}")
            )
        }
    }

    private fun generateRealisticPoints(targetCbr: Double, refLoad: Double, factor: Double): List<CbrUiDataPoint> {
        val targetLoadAt25 = (targetCbr / 100.0) * refLoad
        val hasSoftStart = Random.nextDouble() < 0.3
        val penetrations = listOf(0.64, 1.27, 1.91, 2.54, 3.81, 5.08, 7.62, 10.16, 12.7)
        
        return penetrations.mapIndexed { idx, pen ->
            var theoreticalLoad = targetLoadAt25 * (pen / 2.54).pow(0.7)
            if (hasSoftStart && idx < 4) theoreticalLoad *= (pen / 2.54) * 0.6
            val jitter = 1.0 + (Random.nextDouble(-0.03, 0.03))
            val dialReading = (theoreticalLoad * jitter) / factor
            CbrUiDataPoint(id = idx + 1, penetration = pen.toString(), load = String.format("%.1f", dialReading))
        }
    }

    fun setChartBitmap(bitmap: Bitmap) = _uiState.update { it.copy(chartBitmap = bitmap) }
    fun setDesignMultiCurveBitmap(bitmap: Bitmap) = _uiState.update { it.copy(designMultiCurveBitmap = bitmap) }

    fun saveReport() {
        val state = _uiState.value
        val bhId = state.boreholeId ?: ""
        
        if (state.testType == CbrTestType.SINGLE) {
            val entity = mapUiStateToEntity(state)
            executeSave(entity.test) { _ -> 
                cbrRepository.saveCbrTest(entity)
                _userMessage.emit("Report saved successfully")
            }
        } else {
            val designTest = state.designState.toEntity(bhId, state.testInfo).copy(userId = currentUserId)
            val specimens = state.designState.specimens.map { it.toSpecimenWithPoints(state.designState.designTestId) }
            
            // Map DesignCbrTest to a generic CbrTest for BaseReportViewModel.executeSave
            // We use a shim to fulfill the interface requirement
            val shimTest = CbrTest(
                testId = designTest.designTestId,
                userId = designTest.userId,
                boreholeId = designTest.boreholeId,
                testInfo = designTest.testInfo
            )
            
            executeSave(shimTest) { _ ->
                cbrRepository.saveDesignTest(designTest, specimens)
                _userMessage.emit("Design CBR report saved successfully")
            }
        }
    }


    override fun createSummary(report: CbrTest): ReportSummary {
        val state = _uiState.value
        val summaryText = if (state.testType == CbrTestType.SINGLE) {
            state.singleSampleState.result?.let { "CBR: ${String.format(Locale.US, "%.1f", it.finalCbrValue)}%" } ?: "No results"
        } else {
            state.designState.designCbrResult?.let { "Design CBR: ${String.format(Locale.US, "%.1f", it)}%" } ?: "No results"
        }
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.CBR_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun exportToPdf(onComplete: (Uri?) -> Unit, onError: (Throwable) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            val hasResults = if (state.testType == CbrTestType.SINGLE) state.singleSampleState.result != null else state.designState.designCbrResult != null
            if (!hasResults) { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)); onComplete(null); return@launch }
            if (state.boreholeId == null) { _userMessage.emit(context.getString(R.string.error_select_borehole)); onComplete(null); return@launch }

            val borehole = projectDao.getBoreholeById(state.boreholeId, currentUserId).first()
            val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).first() }

            if (borehole == null || project == null) {
                _userMessage.emit("Could not find project information.")
                onError(IllegalStateException("Missing info"))
                return@launch
            }

            try {
                val fileName = "CBR_Report_${state.testInfo.sampleNo}.pdf"
                val tempFile = withContext(Dispatchers.IO) { File.createTempFile("cbr_", ".pdf", context.cacheDir) }

                if (state.testType == CbrTestType.SINGLE) {
                    val testDetails = mapUiStateToEntity(state)
                    CBRReportRenderer.renderToPdf(context, testDetails, project, borehole, state.chartBitmap, tempFile)
                } else {
                    val designTest = DesignCbrTest(designTestId = state.designState.designTestId, boreholeId = state.boreholeId, testInfo = state.testInfo, proctorMDD = state.designState.proctorMDD.toDoubleOrNull() ?: 0.0, targetCompactionPercent = state.designState.targetCompaction.toDoubleOrNull() ?: 0.0, designCbrValue = state.designState.designCbrResult, targetDryDensity = state.designState.targetDensityResult)
                    val specimens = state.designState.specimens.map { s ->
                        CbrSpecimenWithPoints(
                            CbrSpecimen(
                                specimenId = s.specimenId,
                                designTestId = state.designState.designTestId,
                                blowCount = s.blowCount,
                                moistureContent = s.moistureContent.toDoubleOrNull() ?: 0.0,
                                achievedDryDensity = s.achievedDryDensity.toDoubleOrNull() ?: 0.0,
                                result = CbrResult(
                                    testId = s.specimenId,
                                    loadAt2_5 = s.result?.stressAt2_5 ?: 0.0,
                                    loadAt5_0 = s.result?.stressAt5_0 ?: 0.0,
                                    cbrAt2_5 = s.result?.cbrAt2_5 ?: 0.0,
                                    cbrAt5_0 = s.result?.cbrAt5_0 ?: 0.0,
                                    finalCbrValue = s.result?.finalCbrValue ?: 0.0,
                                    isCorrectionApplied = s.result?.isCorrected ?: false,
                                    insights = emptyList() // Fixed positional argument
                                )
                            ),
                            s.points.map { p -> CbrDataPointEntity(s.specimenId, p.id, p.penetration.toDoubleOrNull() ?: 0.0, p.load.toDoubleOrNull() ?: 0.0) }
                        )
                    }
                    CBRReportRenderer.renderDesignToPdf(context, DesignCbrTestWithDetails(designTest, specimens), project, borehole, state.chartBitmap, state.designMultiCurveBitmap, state.singleSampleState.provingRingFactor, tempFile)
                }
                onComplete(saveFileToPublicDownloads(tempFile, fileName))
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
                try { resolver.openOutputStream(it).use { out -> FileInputStream(tempFile).use { ins -> ins.copyTo(out!!) } }; tempFile.delete(); return it }
                catch (e: Exception) { e.printStackTrace() }
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val newFile = File(downloadsDir, fileName)
            try { FileInputStream(tempFile).use { ins -> newFile.outputStream().use { out -> ins.copyTo(out) } }; tempFile.delete(); return Uri.fromFile(newFile) }
            catch (e: Exception) { e.printStackTrace() }
        }
        return null
    }


    private fun mapUiStateToEntity(state: CbrUiState): CbrTestWithDetails {
        val test = CbrTest(
            testId = state.singleSampleState.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            moistureContent = state.singleSampleState.moistureContent,
            dryDensity = state.singleSampleState.dryDensity,
            surchargeWeight = state.singleSampleState.surchargeWeight,
            soakingTime = state.singleSampleState.soakingTime,
            provingRingFactor = state.singleSampleState.provingRingFactor,
            testPurpose = TestPurpose.SUBGRADE, // Default or map if available
            loadUnit = state.singleSampleState.loadUnit.name,
            isSoaked = state.singleSampleState.isSoaked,
            initialSwellReading = state.singleSampleState.initialSwellReading,
            finalSwellReading = state.singleSampleState.finalSwellReading,
            swellPercent = state.singleSampleState.swellPercent,
            finalCbrValue = state.singleSampleState.result?.finalCbrValue
        )
        val points = state.singleSampleState.points.map { CbrDataPointEntity(test.testId, it.id, it.penetration.toDoubleOrNull() ?: 0.0, it.load.toDoubleOrNull() ?: 0.0) }
        return CbrTestWithDetails(test, points, result = null)
    }

    private fun mapEntityToUiState(entity: CbrTestWithDetails): CbrUiState {
        val test = entity.test
        val points = entity.points.map { CbrUiDataPoint(it.id, it.penetration.toString(), it.dialReading.toString()) }
        val singleState = SingleSampleState(test.testId, points, moistureContent = test.moistureContent, dryDensity = test.dryDensity, isSoaked = test.isSoaked, initialSwellReading = test.initialSwellReading, finalSwellReading = test.finalSwellReading, swellPercent = test.swellPercent, provingRingFactor = test.provingRingFactor, surchargeWeight = test.surchargeWeight, soakingTime = test.soakingTime, loadUnit = LoadUnit.valueOf(test.loadUnit))
        return CbrUiState(boreholeId = test.boreholeId, testInfo = test.testInfo, singleSampleState = singleState)
    }

    fun onSpecimenSelected(index: Int) {
        _uiState.update { it.copy(designState = it.designState.copy(activeSpecimenIndex = index)) }
    }
}
