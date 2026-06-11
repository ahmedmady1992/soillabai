package com.example.soillab.hydrometer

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
import com.example.soillab.hydrometer.repo.HydrometerRepository
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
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
data class HydrometerUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data - Main Fields
    val testInfo: TestInfo = TestInfo(),
    var hydrometerType: HydrometerType = HydrometerType.H152,
    var soilWeight: String = "",
    var specificGravity: String = "2.65",
    var hygroscopicMoisture: String = "0.0",
    var dispersingAgentCorrection: String = "0.0",
    var meniscusCorrection: String = "0.0",
    var zeroCorrection: String = "0.0",
    var testTemperature: String = "20.0",

    // Data - Readings & Result
    val readings: List<HydrometerReading> = emptyList(),
    val result: HydrometerResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

@HiltViewModel
class HydrometerViewModel @Inject constructor(
    private val hydrometerRepository: HydrometerRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<HydrometerTest, HydrometerUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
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
                hydrometerRepository.getTestById(reportId, currentUserId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }
    fun onHydrometerTypeChange(type: HydrometerType) { _uiState.update { it.copy(hydrometerType = type) }; calculateResults() }
    fun onSoilWeightChange(value: String) { _uiState.update { it.copy(soilWeight = value) }; calculateResults() }
    fun onSpecificGravityChange(value: String) { _uiState.update { it.copy(specificGravity = value) }; calculateResults() }
    fun onHygroscopicMoistureChange(value: String) { _uiState.update { it.copy(hygroscopicMoisture = value) }; calculateResults() }
    fun onDispersingAgentCorrectionChange(value: String) { _uiState.update { it.copy(dispersingAgentCorrection = value) }; calculateResults() }
    fun onMeniscusCorrectionChange(value: String) { _uiState.update { it.copy(meniscusCorrection = value) }; calculateResults() }
    fun onZeroCorrectionChange(value: String) { _uiState.update { it.copy(zeroCorrection = value) }; calculateResults() }
    fun onTestTemperatureChange(value: String) { _uiState.update { it.copy(testTemperature = value) }; calculateResults() }

    fun addReading() {
        _uiState.update { state ->
            val newList = state.readings.toMutableList()
            newList.add(HydrometerReading())
            state.copy(readings = newList)
        }
        calculateResults()
    }

    fun removeReading(id: String) {
        _uiState.update { state ->
            val newList = state.readings.filterNot { it.id == id }
            state.copy(readings = newList)
        }
        calculateResults()
    }

    fun onReadingChanged(id: String, time: String, reading: String, temp: String) {
        _uiState.update { state ->
            val newList = state.readings.map { r ->
                if (r.id == id) r.copy(elapsedTime = time, hydrometerReading = reading, temperature = temp) else r
            }
            state.copy(readings = newList)
        }
        calculateResults()
        autoSaveReport()
    }

    fun addStandardProtocolReadings() {
        val standardTimes = listOf("0.5", "1.0", "2.0", "5.0", "15.0", "30.0", "60.0", "240.0", "1440.0")
        _uiState.update { state ->
            val existingTimes = state.readings.map { it.elapsedTime }
            val newReadings = standardTimes.filter { it !in existingTimes }.map { time ->
                HydrometerReading(elapsedTime = time, temperature = state.testTemperature)
            }
            state.copy(readings = (state.readings + newReadings).sortedBy { it.elapsedTime.toDoubleOrNull() ?: 0.0 })
        }
        calculateResults()
        autoSaveReport()
    }

    private var autoSaveJob: kotlinx.coroutines.Job? = null
    private fun autoSaveReport() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            kotlinx.coroutines.delay(2000) // 2 second debounce for auto-save
            saveReport(silent = true)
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
    //endregion

    fun calculateResults() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val logicData = HydrometerData(
                hydrometerType = state.hydrometerType,
                soilWeight = state.soilWeight,
                specificGravity = state.specificGravity,
                hygroscopicMoisture = state.hygroscopicMoisture,
                dispersingAgentCorrection = state.dispersingAgentCorrection,
                meniscusCorrection = state.meniscusCorrection,
                zeroCorrection = state.zeroCorrection,
                testTemperature = state.testTemperature,
                hydrometerReadings = state.readings.map { 
                    HydrometerReadingPoint(elapsedTime = it.elapsedTime, hydrometerReading = it.hydrometerReading, temperature = it.temperature) 
                }
            )
            
            val calculationResult = HydrometerCalculator.calculate(logicData)
            
            if (calculationResult != null) {
                val mappedResult = HydrometerResult(
                    testId = state.testId,
                    resultPoints = calculationResult.calculatedPoints.map {
                        HydrometerResultPoint(
                            reading = it.reading,
                            correctedReading = it.correctedReading,
                            effectiveDepth = it.effectiveDepth,
                            particleDiameter = it.particleDiameter,
                            percentFiner = it.percentFiner,
                            K = it.K
                        )
                    }
                )
                _uiState.update { it.copy(result = mappedResult) }
            }
        }
    }

    override fun createSummary(report: HydrometerTest): ReportSummary {
        val result = _uiState.value.result
        val lastPoint = result?.resultPoints?.lastOrNull()
        val summaryText = if (lastPoint != null) "Finer: ${String.format(Locale.US, "%.1f", lastPoint.percentFiner)}% @ ${String.format(Locale.US, "%.4f", lastPoint.particleDiameter)}mm" else "Hydrometer Analysis Complete"
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.HYDROMETER.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport(silent: Boolean = false) {
        val state = _uiState.value
        
        if (state.result == null && !silent) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId).copy(userId = currentUserId)
        val readingEntities = state.readings.toEntities(state.testId)
        val resultEntity = (state.result ?: HydrometerResult(testId = state.testId, resultPoints = emptyList())).copy(testId = state.testId)

        viewModelScope.launch {
            try {
                hydrometerRepository.saveTest(testEntity, readingEntities, resultEntity)
                val summary = createSummary(testEntity)
                reportDao.insertReportSummary(summary)
                if (!silent) _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) { }
        }
    }

    fun loadExampleData() {
        val exampleReadings = listOf(
            HydrometerReading(elapsedTime = "0.5", hydrometerReading = "35", temperature = "21.5"),
            HydrometerReading(elapsedTime = "1", hydrometerReading = "32", temperature = "21.5"),
            HydrometerReading(elapsedTime = "2", hydrometerReading = "29", temperature = "21.6"),
            HydrometerReading(elapsedTime = "5", hydrometerReading = "25", temperature = "21.6"),
            HydrometerReading(elapsedTime = "15", hydrometerReading = "20", temperature = "21.7"),
            HydrometerReading(elapsedTime = "30", hydrometerReading = "17", temperature = "21.7"),
            HydrometerReading(elapsedTime = "60", hydrometerReading = "14", temperature = "21.8"),
            HydrometerReading(elapsedTime = "240", hydrometerReading = "10", temperature = "21.8"),
            HydrometerReading(elapsedTime = "1440", hydrometerReading = "5", temperature = "21.9")
        )
        _uiState.update {
            it.copy(
                soilWeight = "50.0",
                specificGravity = "2.70",
                hygroscopicMoisture = "1.2",
                dispersingAgentCorrection = "1.5",
                meniscusCorrection = "0.5",
                zeroCorrection = "0.0",
                testTemperature = "21.7",
                readings = exampleReadings,
                testInfo = it.testInfo.copy(
                    sampleNo = "HYD-EXP-${kotlin.random.Random.nextInt(100)}",
                    sampleDescription = "Gray Clayey Silt (Example)"
                )
            )
        }
        calculateResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val reportData = HydrometerReport(
                    testInfo = state.testInfo,
                    hydrometerType = state.hydrometerType,
                    soilWeight = state.soilWeight.toDoubleOrNull() ?: 0.0,
                    specificGravity = state.specificGravity.toDoubleOrNull() ?: 0.0,
                    dispersingAgentCorrection = state.dispersingAgentCorrection.toDoubleOrNull() ?: 0.0,
                    meniscusCorrection = state.meniscusCorrection.toDoubleOrNull() ?: 0.0,
                    zeroCorrection = state.zeroCorrection.toDoubleOrNull() ?: 0.0,
                    testTemperature = state.testTemperature.toDoubleOrNull() ?: 0.0,
                    readings = state.readings,
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "Hydrometer_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateHydrometerReport(project, borehole, reportData, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "Hydrometer_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Unknown Error") }
            }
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
