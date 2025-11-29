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
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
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
data class ProctorUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val testType: ProctorTestType = ProctorTestType.STANDARD,
    val moldWeight: String = "",
    val moldVolume: String = "",
    val specificGravity: String = "2.70",
    val dataPoints: List<ProctorDataPointUiModel> = emptyList(),
    val result: ProctorResult? = null,

    // Inputs & Interaction
    val isLoading: Boolean = false,
    val currentWetSoilMold: String = "",
    val currentMoisture: String = "",
    val fieldMoistureInput: String = "",
    val requiredCompactionInput: String = "95",
    val isCalculatorOpen: Boolean = false
)

@HiltViewModel
class ProctorViewModel @Inject constructor(
    private val proctorRepository: ProctorRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ProctorTest, ProctorUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState: StateFlow<ProctorUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            if (isNewReport) {
                // Initialize new test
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
                // Load existing test
                val testDetails = proctorRepository.getTestById(reportId)
                if (testDetails != null) {
                    _uiState.update { testDetails.toUiState() }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }
    
    fun onMoldWeightChange(value: String) = _uiState.update { it.copy(moldWeight = value) }
    fun onMoldVolumeChange(value: String) = _uiState.update { it.copy(moldVolume = value) }
    fun onSpecificGravityChange(value: String) = _uiState.update { it.copy(specificGravity = value) }
    fun onTestTypeChange(type: ProctorTestType) = _uiState.update { it.copy(testType = type) }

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

    fun showMoistureCalculator(show: Boolean) {
        _uiState.update { it.copy(isCalculatorOpen = show) }
    }

    fun onWetSoilMoldChange(input: String) = _uiState.update { it.copy(currentWetSoilMold = input) }
    fun onMoistureChange(input: String) = _uiState.update { it.copy(currentMoisture = input) }
    
    fun onFieldMoistureChange(input: String) {
        _uiState.update { it.copy(fieldMoistureInput = input) }
        updateFieldSimulation()
    }
    
    fun onRequiredCompactionChange(input: String) {
        _uiState.update { it.copy(requiredCompactionInput = input) }
        updateFieldSimulation()
    }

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
        
        // Generate a temporary ID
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
                currentMoisture = "",
                result = null // Invalidate result
            )
        }
    }

    fun removePoint(point: ProctorDataPointUiModel) {
        _uiState.update {
            it.copy(
                dataPoints = it.dataPoints - point,
                result = null // Invalidate result
            )
        }
    }
    //endregion

    fun calculateProctor() {
        val state = _uiState.value
        if (state.dataPoints.size < 3) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_three_points_proctor) }
            return
        }
        
        val pointsForCalc = state.dataPoints.map { 
            com.example.soillab.proctor.ProctorDataPoint(
               moistureContent = it.moistureContent.toDoubleOrNull() ?: 0.0,
               wetDensity = it.wetDensity.toDoubleOrNull() ?: 0.0,
               dryDensity = it.dryDensity
            )
        }
        
        val proctorTestForCalculation = ProctorTest(
            testId = state.testId,
            boreholeId = state.boreholeId ?: UUID.randomUUID().toString(), // Provide a default if null
            testInfo = state.testInfo,
            testType = state.testType,
            moldWeight = state.moldWeight,
            moldVolume = state.moldVolume,
            specificGravity = state.specificGravity
        )
        
        val result = ProctorCalculator.calculate(pointsForCalc, proctorTestForCalculation)
        
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
            return
        }
        
        _uiState.update { it.copy(result = result) }
        updateFieldSimulation()
    }

    private fun updateFieldSimulation() {
        val state = _uiState.value
        val result = state.result ?: return
        val mc = state.fieldMoistureInput.toDoubleOrNull()
        val req = state.requiredCompactionInput.toDoubleOrNull()

        val achievableDensity = mc?.let { ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it) }?.toFloat()
        val compactionBand = req?.let {
            val targetDensity = (result.maxDryDensity * (it / 100.0)).toFloat()
            ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, targetDensity)
        }
        
        _uiState.update {
            it.copy(
                result = result.copy(
                    achievableDryDensity = achievableDensity,
                    compactionBand = compactionBand
                )
            )
        }
    }

    override fun createSummary(test: ProctorTest): ReportSummary {
        val state = _uiState.value
        val result = state.result
        
        val summaryText = if (result != null) {
            "MDD: ${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³, OMC: ${String.format(Locale.US, "%.1f", result.optimumMoistureContent)}%"
        } else {
            "No results"
        }

        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.PROCTOR_TEST.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        
        val testEntity = state.toEntity(state.testId, state.boreholeId!!)
        val pointEntities = state.dataPoints.toEntities(state.testId)
        val resultEntity = state.result!!.copy(testId = state.testId)

        viewModelScope.launch {
            proctorRepository.saveTest(testEntity, pointEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    testType = ProctorTestType.MODIFIED,
                    moldWeight = "4250.0",
                    moldVolume = "944.0",
                    specificGravity = "2.70",
                    dataPoints = listOf(
                        ProctorDataPointUiModel(id = 1, moistureContent = "6.5", wetDensity = "2.05", dryDensity = 1.925),
                        ProctorDataPointUiModel(id = 2, moistureContent = "8.2", wetDensity = "2.22", dryDensity = 2.052),
                        ProctorDataPointUiModel(id = 3, moistureContent = "10.1", wetDensity = "2.35", dryDensity = 2.134),
                        ProctorDataPointUiModel(id = 4, moistureContent = "12.4", wetDensity = "2.32", dryDensity = 2.064),
                        ProctorDataPointUiModel(id = 5, moistureContent = "14.5", wetDensity = "2.28", dryDensity = 1.991)
                    ),
                    testInfo = it.testInfo.copy(
                        sampleNo = "PR-EXP-01",
                        sampleDescription = "Sandy Clay (CL)"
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
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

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
                    achievableDryDensity = state.result?.achievableDryDensity
                )

                val report = ProctorReport(
                    parameters = testEntity,
                    result = reportResult
                )

                val tempFile = File(context.cacheDir, "Proctor_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateProctorReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Proctor_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save PDF to Downloads.") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "An unknown error occurred.") }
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
