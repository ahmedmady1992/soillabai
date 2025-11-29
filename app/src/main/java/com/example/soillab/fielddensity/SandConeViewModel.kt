package com.example.soillab.fielddensity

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
import com.example.soillab.fielddensity.repo.SandConeRepository
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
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
data class SandConeUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    var fieldTestData: SandConeFieldData = SandConeFieldData(),
    var selectedProctorId: String? = null,
    var result: SandConeResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val availableProctorTests: List<ProctorTestWithDetails> = emptyList(),
    val selectedProctorTest: ProctorTestWithDetails? = null,
    val manualMdd: String = ""
)

@HiltViewModel
class SandConeViewModel @Inject constructor(
    private val sandConeRepository: SandConeRepository,
    private val proctorRepository: ProctorRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandConeTest, SandConeUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState: StateFlow<SandConeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _messageString = MutableSharedFlow<String>()
    val messageString = _messageString.asSharedFlow()

    init {
        loadProctorTests()
        loadInitialData()
    }

    private fun loadProctorTests() {
        // Find a suitable boreholeId to filter proctor tests, or get all and filter in UI/Repository
        // For simplicity, assuming we want proctor tests from the same borehole if it exists
        viewModelScope.launch {
             // In a real app, you'd filter by boreholeId if possible
             // For now, let\'s observe all proctor tests (implementation depends on ProctorRepository capabilities)
             // ... assuming we can get a flow of tests for the current borehole
             if (boreholeId != "new") {
                 proctorRepository.getTestsForBorehole(boreholeId).collect { tests ->
                     _uiState.update { it.copy(availableProctorTests = tests) }
                 }
             }
        }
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
                sandConeRepository.getTestById(reportId)?.let { test ->
                    _uiState.update { test.toUiState() }
                    
                    // Fetch selected proctor details if ID exists
                    val selectedId = _uiState.value.selectedProctorId
                    if (selectedId != null) {
                        val proctor = proctorRepository.getTestById(selectedId)
                         _uiState.update { it.copy(selectedProctorTest = proctor) }
                    }
                    
                    val manualMdd = if (_uiState.value.selectedProctorTest == null) 
                        test.result?.proctorMDD?.let { String.format(Locale.US, "%.3f", it) } ?: "" else ""
                    _uiState.update { it.copy(manualMdd = manualMdd) }

                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onCalibrationDataChange(newData: SandConeCalibrationData) { _uiState.update { it.copy(calibrationData = newData) }; calculate() }
    fun onFieldDataChange(newData: SandConeFieldData) { _uiState.update { it.copy(fieldTestData = newData) }; calculate() }
    fun onManualMddChange(mdd: String) { _uiState.update { it.copy(manualMdd = mdd, selectedProctorId = null, selectedProctorTest = null) }; calculate() }
    
    fun onProctorTestSelected(proctor: ProctorTestWithDetails?) { 
        _uiState.update { it.copy(selectedProctorTest = proctor, selectedProctorId = proctor?.test?.testId, manualMdd = "") }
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
        // Refresh proctor tests for the newly selected borehole
        loadProctorTests()
    }
    //endregion

    fun calculate() {
        val state = _uiState.value
        val mddToUse = state.selectedProctorTest?.result?.maxDryDensity?.toDouble() ?: state.manualMdd.toDoubleOrNull()
        
        // Use old logic calculator
        val result = SandConeCalculator.calculate(state.calibrationData, state.fieldTestData, mddToUse)
        
        // Map Result (Entity contains the result now)
        _uiState.update { it.copy(result = result) }
    }

    override fun createSummary(test: SandConeTest): ReportSummary {
        val result = _uiState.value.result ?: throw IllegalStateException("Cannot create summary without a result")
        val compaction = result.compactionPercentage?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
        val summaryText = "Compaction: $compaction% (Dry Density: ${String.format(Locale.US, "%.3f", result.dryDensity)})"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.FIELD_DENSITY.name,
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

        viewModelScope.launch {
            sandConeRepository.saveTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val sampleCalibrationData = SandConeCalibrationData(
                sandDensity = "1.45",
                coneWeight = "1650.0"
            )
            val sampleFieldData = SandConeFieldData(
                initialWeight = "8000.0",
                finalWeight = "4200.0",
                wetSoilWeight = "3500.0",
                moistureContent = "8.5",
                requiredCompaction = "95.0"
            )
            val sampleMdd = "2.150"

            _uiState.update {
                it.copy(
                    calibrationData = sampleCalibrationData,
                    fieldTestData = sampleFieldData,
                    manualMdd = sampleMdd,
                    selectedProctorTest = null,
                    selectedProctorId = null,
                    testInfo = it.testInfo.copy(
                        sampleNo = "FDT-001",
                        sampleDescription = "Compacted Subbase Material",
                        depth = "0.0m - 0.3m"
                    ),
                    isLoading = false
                )
            }
            calculate()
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

                val report = SandConeReport(
                    testInfo = state.testInfo,
                    calibrationData = state.calibrationData,
                    fieldTestData = state.fieldTestData,
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "SandCone_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateSandConeReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "SandCone_Report_${state.testInfo.sampleNo}.pdf")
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
