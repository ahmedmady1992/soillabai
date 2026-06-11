package com.example.soillab.proctor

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
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.proctor.repo.ProctorRepository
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

data class ProctorUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val moldType: MoldType = MoldType.FOUR_INCH,
    val compactionMethod: CompactionMethod = CompactionMethod.METHOD_A,
    val moldWeight: String = "4250.0",
    val moldVolume: String = "944.0",
    val specificGravity: String = "2.70",
    val oversizePercentage: String = "0.0",
    val oversizeGs: String = "2.65",
    val oversizeAbsorption: String = "1.0",
    val testType: ProctorTestType = ProctorTestType.STANDARD,
    val dataPoints: List<ProctorDataPointUiModel> = emptyList(),
    val result: ProctorResult? = null,
    val isLoading: Boolean = false,
    val isCalculatorOpen: Boolean = false,
    val currentWetSoilMold: String = "",
    val currentMoisture: String = ""
)

@HiltViewModel
class ProctorViewModel @Inject constructor(
    private val proctorRepository: ProctorRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ProctorTest, ProctorUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState: StateFlow<ProctorUiState> = _uiState.asStateFlow()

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
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = safeBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                val testDetails = proctorRepository.getTestById(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update { testDetails.toUiState() }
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

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }
    
    fun onMoldTypeChange(type: MoldType) {
        _uiState.update { it.copy(moldType = type, moldVolume = type.volumeCm3.toString()) }
        calculateProctor()
    }

    fun onCompactionMethodChange(method: CompactionMethod) {
        _uiState.update { it.copy(compactionMethod = method) }
        calculateProctor()
    }

    fun onMoldWeightChange(value: String) {
        _uiState.update { it.copy(moldWeight = value) }
        calculateProctor()
    }
    fun onMoldVolumeChange(value: String) {
        _uiState.update { it.copy(moldVolume = value) }
        calculateProctor()
    }
    fun onSpecificGravityChange(value: String) {
        _uiState.update { it.copy(specificGravity = value) }
        calculateProctor()
    }
    fun onTestTypeChange(type: ProctorTestType) {
        _uiState.update { it.copy(testType = type) }
        calculateProctor()
    }

    fun onOversizePercentageChange(value: String) {
        _uiState.update { it.copy(oversizePercentage = value) }
        calculateProctor()
    }
    fun onOversizeGsChange(value: String) {
        _uiState.update { it.copy(oversizeGs = value) }
        calculateProctor()
    }
    fun onOversizeAbsorptionChange(value: String) {
        _uiState.update { it.copy(oversizeAbsorption = value) }
        calculateProctor()
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId,
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId,
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }

    fun showMoistureCalculator(show: Boolean) {
        _uiState.update { it.copy(isCalculatorOpen = show) }
    }

    fun onWetSoilMoldChange(input: String) = _uiState.update { it.copy(currentWetSoilMold = input) }
    fun onMoistureChange(input: String) = _uiState.update { it.copy(currentMoisture = input) }
    
    fun addPoint() {
        val state = _uiState.value
        val moldWeight = state.moldWeight.toDoubleOrNull()
        val moldVolume = state.moldVolume.toDoubleOrNull()
        val wetSoilMold = state.currentWetSoilMold.toDoubleOrNull()
        val moisture = state.currentMoisture.toDoubleOrNull()

        if (moldWeight == null || moldVolume == null || moldVolume == 0.0 || wetSoilMold == null || moisture == null || (wetSoilMold - moldWeight) <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val wetSoil = wetSoilMold - moldWeight
        val wetDensity = wetSoil / moldVolume
        val dryDensity = wetDensity / (1 + moisture / 100.0)
        
        val newId = (state.dataPoints.maxOfOrNull { it.id } ?: 0) + 1
        
        val newPoint = ProctorDataPointUiModel(
            id = newId,
            moistureContent = moisture.toString(),
            wetDensity = wetDensity.toString(),
            dryDensity = dryDensity
        )

        _uiState.update {
            it.copy(
                dataPoints = (it.dataPoints + newPoint).sortedBy { p -> p.moistureContent.toDoubleOrNull() ?: 0.0 },
                currentWetSoilMold = "",
                currentMoisture = ""
            )
        }
        calculateProctor()
    }

    fun removePoint(point: ProctorDataPointUiModel) {
        _uiState.update {
            it.copy(dataPoints = it.dataPoints - point)
        }
        calculateProctor()
    }

    fun calculateProctor() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        if (state.dataPoints.size < 3) return
        
        val pointsForCalc = state.dataPoints.map { 
            com.example.soillab.proctor.ProctorDataPoint(
               moistureContent = it.moistureContent.toDoubleOrNull() ?: 0.0,
               wetDensity = it.wetDensity.toDoubleOrNull() ?: 0.0,
               dryDensity = it.dryDensity
            )
        }
        
        val proctorTestForCalculation = state.toEntity(state.testId, state.boreholeId)
        
        val result = ProctorCalculator.calculate(pointsForCalc, proctorTestForCalculation)
        
        if (result != null) {
            _uiState.update { it.copy(result = result) }
        }
    }

    override fun createSummary(test: ProctorTest): ReportSummary {
        val state = _uiState.value
        val result = state.result
        
        val summaryText = if (result != null) {
            val mdd = if (result.isOversizeCorrectionApplied) result.correctedMDD ?: result.maxDryDensity else result.maxDryDensity
            val omc = if (result.isOversizeCorrectionApplied) result.correctedOMC ?: result.optimumMoistureContent else result.optimumMoistureContent
            "MDD: ${String.format(Locale.US, "%.3f", mdd)} g/cm³, OMC: ${String.format(Locale.US, "%.1f", omc)}%"
        } else {
            "No results"
        }

        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.PROCTOR_TEST.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = test.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        
        val testEntity = state.toEntity(state.testId, state.boreholeId).copy(userId = currentUserId)
        val pointEntities = state.dataPoints.toEntities(state.testId)
        val resultEntity = state.result.copy(testId = state.testId)

        executeSave(testEntity) { report ->
            proctorRepository.saveTest(report, pointEntities, resultEntity)
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = com.example.soillab.util.ExampleDataGenerator.generateProctorExample()
            val moldVol = if (example.testType == ProctorTestType.STANDARD) 944.0 else 2124.0
            val moldWeight = 4250.0
            
            val uiPoints = example.points.mapIndexed { idx, p ->
                val wetDensity = p.dd * (1 + p.mc / 100.0)
                ProctorDataPointUiModel(
                    id = idx + 1,
                    moistureContent = String.format(Locale.US, "%.1f", p.mc),
                    wetDensity = String.format(Locale.US, "%.3f", wetDensity),
                    dryDensity = p.dd.toDouble()
                )
            }

            _uiState.update { 
                it.copy(
                    testType = example.testType,
                    moldType = if (example.testType == ProctorTestType.STANDARD) MoldType.FOUR_INCH else MoldType.SIX_INCH,
                    compactionMethod = if (example.testType == ProctorTestType.STANDARD) CompactionMethod.METHOD_A else CompactionMethod.MODIFIED_C,
                    moldWeight = moldWeight.toString(),
                    moldVolume = moldVol.toString(),
                    specificGravity = "2.70",
                    oversizePercentage = "0.0",
                    dataPoints = uiPoints,
                    testInfo = it.testInfo.copy(
                        sampleNo = "PR-EXP-${Random().nextInt(100)}",
                        sampleDescription = example.description
                    )
                )
            }
            calculateProctor()
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val testEntity = state.toEntity(state.testId, bhId)
                val reportResult = ProctorReportResult(
                    maxDryDensity = state.result?.maxDryDensity ?: 0f,
                    optimumMoistureContent = state.result?.optimumMoistureContent ?: 0f,
                    fittedCurvePoints = state.result?.fittedCurvePoints ?: emptyList(),
                    zavCurvePoints = state.result?.zavCurvePoints ?: emptyList(),
                    points = state.dataPoints.map { 
                        com.example.soillab.proctor.ProctorDataPoint(
                            it.moistureContent.toDoubleOrNull() ?: 0.0,
                            it.wetDensity.toDoubleOrNull() ?: 0.0,
                            it.dryDensity
                        )
                    },
                    achievableDryDensity = state.result?.achievableDryDensity,
                    correctedMDD = state.result?.correctedMDD,
                    correctedOMC = state.result?.correctedOMC,
                    isCorrectionApplied = state.result?.isOversizeCorrectionApplied ?: false
                )

                val report = ProctorReport(parameters = testEntity, result = reportResult)
                val tempFile = File(context.cacheDir, "Proctor_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateProctorReport(project, borehole, report, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "Proctor_Report_${state.testInfo.sampleNo}.pdf")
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
