package com.example.soillab.aggregate

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregateUnitWeightRepository
import com.example.soillab.aggquality.AggregateQualityCalculator
import com.example.soillab.data.*
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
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

data class AggregateUnitWeightUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    var nmas: String = "12.5 mm (1/2 in.)",
    var method: UnitWeightMethod = UnitWeightMethod.RODDING,
    var bulkSpecificGravity: String = "",
    var calibrationTrials: List<UnitWeightCalibrationTrial> = listOf(UnitWeightCalibrationTrial()),
    var massTrials: List<UnitWeightMassTrial> = listOf(UnitWeightMassTrial()),
    val result: UnitWeightResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedTab: Int = 0
)

@HiltViewModel
class AggregateUnitWeightViewModel @Inject constructor(
    private val repository: AggregateUnitWeightRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<UnitWeightTest, AggregateUnitWeightUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(AggregateUnitWeightUiState())
    val uiState: StateFlow<AggregateUnitWeightUiState> = _uiState.asStateFlow()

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
                val testDetails = repository.getUnitWeightTest(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update { 
                        it.copy(
                            testId = testDetails.testId,
                            boreholeId = testDetails.boreholeId,
                            testInfo = testDetails.testInfo,
                            nmas = testDetails.nmas,
                            method = testDetails.method,
                            bulkSpecificGravity = testDetails.bulkSpecificGravity,
                            calibrationTrials = testDetails.calibrationTrials,
                            massTrials = testDetails.massTrials,
                            result = testDetails.result,
                            isCalculated = testDetails.result != null,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    fun updateTab(index: Int) { _uiState.update { it.copy(selectedTab = index) } }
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

    // Trial Management
    fun addCalibrationTrial() {
        _uiState.update { it.copy(calibrationTrials = it.calibrationTrials + UnitWeightCalibrationTrial()) }
    }

    fun updateCalibration(trial: UnitWeightCalibrationTrial) {
        _uiState.update { state ->
            val newList = state.calibrationTrials.map { if (it.id == trial.id) trial else it }
            state.copy(calibrationTrials = newList)
        }
        calculate()
    }

    fun addMassTrial() {
        _uiState.update { it.copy(massTrials = it.massTrials + UnitWeightMassTrial()) }
    }

    fun updateMassTrial(trial: UnitWeightMassTrial) {
        _uiState.update { state ->
            val newList = state.massTrials.map { if (it.id == trial.id) trial else it }
            state.copy(massTrials = newList)
        }
        calculate()
    }

    fun onGsChange(gs: String) {
        _uiState.update { it.copy(bulkSpecificGravity = gs) }
        calculate()
    }

    fun onSettingsChange(nmas: String, method: UnitWeightMethod) {
        _uiState.update { it.copy(nmas = nmas, method = method) }
        calculate()
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val testEntity = UnitWeightTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            nmas = state.nmas,
            method = state.method,
            bulkSpecificGravity = state.bulkSpecificGravity,
            calibrationTrials = state.calibrationTrials,
            massTrials = state.massTrials
        )
        val res = AggregateQualityCalculator.calculateUnitWeight(testEntity)
        _uiState.update { it.copy(result = res, isCalculated = res != null) }
    }

    override fun createSummary(report: UnitWeightTest): ReportSummary {
        val res = report.result ?: UnitWeightResult(0.0)
        val summaryText = "Unit Wt: ${String.format(Locale.US, "%.1f", res.unitWeight)} kg/m³"

        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.AGGREGATE_UNIT_WEIGHT.name,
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
        val testEntity = UnitWeightTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            nmas = state.nmas,
            method = state.method,
            bulkSpecificGravity = state.bulkSpecificGravity,
            calibrationTrials = state.calibrationTrials,
            massTrials = state.massTrials,
            result = state.result,
            updatedAt = System.currentTimeMillis(),
            isSynced = false
        )

        executeSave(testEntity) { report ->
            repository.saveUnitWeightTest(report)
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun loadExampleData() {
        val random = Random()
        val baseMeasureMass = 4500.0 + random.nextInt(1500) // 4500-6000g
        val temp = 18.0 + random.nextInt(10) // 18-28°C
        
        // Realistic Volume for a standard measure (around 0.0093 m3)
        val targetVolume = 0.00932 
        val waterDensity = 997.0 // kg/m3
        val netWaterMass = targetVolume * waterDensity * 1000.0 // g
        
        val calTrials = (1..2).map { 
            val variance = random.nextDouble() * 5.0 - 2.5 // +/- 2.5g
            UnitWeightCalibrationTrial(
                massMeasureAndWater = String.format(Locale.US, "%.0f", baseMeasureMass + netWaterMass + variance),
                massEmptyMeasure = String.format(Locale.US, "%.0f", baseMeasureMass),
                testTemperature = temp
            )
        }

        val targetUnitMass = 1550.0 + random.nextInt(200) // 1550-1750 kg/m3
        val netSampleMass = targetUnitMass * targetVolume * 1000.0 // g
        
        val massTrials = (1..3).map {
            val variance = random.nextDouble() * 20.0 - 10.0 // +/- 10g
            UnitWeightMassTrial(
                massMeasureAndSample = String.format(Locale.US, "%.0f", baseMeasureMass + netSampleMass + variance),
                massEmptyMeasure = String.format(Locale.US, "%.0f", baseMeasureMass)
            )
        }
        
        _uiState.update {
            it.copy(
                nmas = "19.0 mm (3/4 in.)",
                method = UnitWeightMethod.RODDING,
                bulkSpecificGravity = String.format(Locale.US, "%.2f", 2.60 + random.nextDouble() * 0.15),
                calibrationTrials = calTrials,
                massTrials = massTrials,
                testInfo = it.testInfo.copy(
                    sampleNo = "UW-EXP-${random.nextInt(100)}",
                    sampleDescription = "Crushed Stone Base",
                    depth = "Chainage 1+250"
                )
            )
        }
        calculate()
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

                val profile = profileDao.getProfile() ?: OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = UnitWeightTest(
                    testId = state.testId,
                    userId = currentUserId,
                    boreholeId = bhId,
                    testInfo = state.testInfo,
                    nmas = state.nmas,
                    method = state.method,
                    bulkSpecificGravity = state.bulkSpecificGravity,
                    calibrationTrials = state.calibrationTrials,
                    massTrials = state.massTrials,
                    result = state.result
                )
                val tempFile = File(context.cacheDir, "UnitWeight_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateUnitWeightReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "UW_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) withContext(Dispatchers.Main) { onComplete(publicUri) }
                else withContext(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { withContext(Dispatchers.Main) { onError(e.message ?: "Error") } }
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
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
