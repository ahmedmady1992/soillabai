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
    val manualMdd: String = "",
    val showProctorSelector: Boolean = false
)

@HiltViewModel
class SandConeViewModel @Inject constructor(
    private val sandConeRepository: SandConeRepository,
    private val proctorRepository: ProctorRepository,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandConeTest, SandConeUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState: StateFlow<SandConeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _calculationTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loadProctorTests()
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

    private fun loadProctorTests() {
        viewModelScope.launch {
             if (boreholeId != "new") {
                 proctorRepository.getTestsForBorehole(boreholeId, currentUserId).collect { tests ->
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
                sandConeRepository.getTestById(reportId, currentUserId)?.let { test ->
                    _uiState.update { test.toUiState() }
                    
                    val selectedId = _uiState.value.selectedProctorId
                    if (selectedId != null) {
                        val proctor = proctorRepository.getTestById(selectedId, currentUserId)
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
    
    fun toggleProctorSelector(show: Boolean) {
        _uiState.update { it.copy(showProctorSelector = show) }
        if (show) fetchProctorReports()
    }

    fun fetchProctorReports() {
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

    fun onProctorReportSelected(proctor: ProctorTestWithDetails?) { 
        val mdd = proctor?.result?.maxDryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: ""
        _uiState.update { 
            it.copy(
                selectedProctorTest = proctor, 
                selectedProctorId = proctor?.test?.testId, 
                manualMdd = mdd,
                showProctorSelector = false
            ) 
        }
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
        loadProctorTests()
    }
    //endregion

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val mddToUse = state.selectedProctorTest?.result?.maxDryDensity?.toDouble() ?: state.manualMdd.toDoubleOrNull()
        val result = SandConeCalculator.calculate(state.calibrationData, state.fieldTestData, mddToUse)
        _uiState.update { it.copy(result = result) }
    }

    override fun createSummary(test: SandConeTest): ReportSummary {
        val result = _uiState.value.result ?: throw IllegalStateException("No result")
        val compaction = result.compactionPercentage?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
        val summaryText = "Compaction: $compaction% (DD: ${String.format(Locale.US, "%.3f", result.dryDensity)})"
        
        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.FIELD_DENSITY.name,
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
            val example = com.example.soillab.util.ExampleDataGenerator.generateSandConeExample()
            _uiState.update {
                it.copy(
                    calibrationData = example.first,
                    fieldTestData = example.second,
                    manualMdd = "2.150",
                    selectedProctorTest = null,
                    selectedProctorId = null,
                    testInfo = it.testInfo.copy(
                        sampleNo = "FDT-EXP-${Random().nextInt(100)}",
                        sampleDescription = "Compacted Base (Example)",
                        depth = "0.15m"
                    )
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
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = SandConeReport(state.testInfo, state.calibrationData, state.fieldTestData, state.result)
                val tempFile = File(context.cacheDir, "SandCone_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSandConeReport(project, borehole, report, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "SandCone_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Unknown Error") } }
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
