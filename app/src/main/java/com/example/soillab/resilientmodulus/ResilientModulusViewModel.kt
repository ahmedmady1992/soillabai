package com.example.soillab.resilientmodulus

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
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.resilientmodulus.repo.ResilientModulusRepository
import com.example.soillab.ui.auth.UserManager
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
data class ResilientModulusUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var testType: ModulusTestType = ModulusTestType.SUBGRADE,
    val points: List<ModulusTestPoint> = emptyList(),
    val result: ResilientModulusResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val sampleHeightInput: String = "140",
    val sampleDiameterInput: String = "71"
)

@HiltViewModel
class ResilientModulusViewModel @Inject constructor(
    private val repository: ResilientModulusRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ResilientModulusTest, ResilientModulusUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ResilientModulusUiState())
    val uiState: StateFlow<ResilientModulusUiState> = _uiState.asStateFlow()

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
                val defaultPoints = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE).map { 
                    ModulusTestPoint(it.sequenceNo, it.confiningStress, it.cyclicStress)
                }
                
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        points = defaultPoints,
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId, currentUserId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                    _uiState.update { it.copy(isCalculated = testDetails.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onTestTypeChange(type: ModulusTestType) {
        _uiState.update { state ->
            val defaultPoints = ResilientModulusExampleDataGenerator.getStandardSequences(type).map { 
                ModulusTestPoint(it.sequenceNo, it.confiningStress, it.cyclicStress)
            }
            state.copy(testType = type, points = defaultPoints, result = null, isCalculated = false)
        }
    }

    fun onSampleDimensionsChange(height: String, diameter: String) {
        _uiState.update { it.copy(sampleHeightInput = height, sampleDiameterInput = diameter, result = null, isCalculated = false) }
    }

    fun onDeformationChange(sequenceNo: Int, deformation: String) {
        _uiState.update { state ->
            val updatedPoints = state.points.map {
                if (it.sequenceNo == sequenceNo) it.copy(resilientDeformation_mm = deformation) else it
            }
            state.copy(points = updatedPoints)
        }
        calculateResults()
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
        viewModelScope.launch {
            val state = _uiState.value
            val sampleHeight = state.sampleHeightInput.toDoubleOrNull()
            val sampleDiameter = state.sampleDiameterInput.toDoubleOrNull()

            if (sampleHeight == null || sampleDiameter == null || sampleHeight <= 0 || sampleDiameter <= 0) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null, isCalculated = false) }
                return@launch
            }

            // Map UI points to Logic models
            val logicPoints = state.points.map { 
                com.example.soillab.resilientmodulus.ModulusTestPoint(it.sequenceNo, it.confiningStress, it.cyclicStress, it.resilientDeformation_mm)
            }
            
            val calculationResult = ResilientModulusCalculator.calculate(state.testId, logicPoints, sampleHeight, sampleDiameter)

            if (calculationResult == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null, isCalculated = false) }
            } else {
                // Map Logic result to Entity result
                val mappedResult = ResilientModulusResult(
                    testId = state.testId,
                    calculatedPoints = calculationResult.calculatedPoints,
                    k1 = calculationResult.k1,
                    k2 = calculationResult.k2,
                    rSquared = calculationResult.rSquared
                )
                _uiState.update { it.copy(result = mappedResult, isCalculated = true) }
            }
        }
    }

    override fun createSummary(test: ResilientModulusTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "K1: ${String.format(Locale.US, "%.1f", result.k1)}, K2: ${String.format(Locale.US, "%.1f", result.k2)} (R²: ${String.format(Locale.US, "%.2f", result.rSquared)})"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.RESILIENT_MODULUS.name,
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
        val pointEntities = state.points.toEntities(state.testId)
        val resultEntity = state.result!!.copy(testId = state.testId)

        viewModelScope.launch {
            repository.saveTest(testEntity, pointEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun loadExampleData() {
        val sequences = ResilientModulusExampleDataGenerator.generate(uiState.value.testType)
        _uiState.update { it.copy(points = sequences) }
        calculateResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() ?: throw Exception("Borehole not found")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).firstOrNull() ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val result = state.result ?: throw Exception(context.getString(R.string.error_fill_info_and_compute))
                
                val report = ResilientModulusReport(
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.points,
                    result = result
                )

                val tempFile = File(context.cacheDir, "ResilientModulus_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateResilientModulusReport(project, borehole, report, profile, userProfile, tempFile)

                val fileName = "ResilientModulus_${state.testInfo.sampleNo}.pdf"
                val publicUri = saveFileToPublicDownloads(tempFile, fileName)

                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to Downloads") }
                }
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
