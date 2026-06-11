package com.example.soillab.permeability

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
import com.example.soillab.permeability.repo.PermeabilityRepository
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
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
import kotlin.math.log10

// --- Updated UI State ---
data class PermeabilityUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    var data: PermeabilityData = PermeabilityData(),
    var result: PermeabilityResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class PermeabilityViewModel @Inject constructor(
    private val permeabilityRepository: PermeabilityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<PermeabilityTest, PermeabilityUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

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
                permeabilityRepository.getTestById(reportId, currentUserId)?.let { test ->
                    val loadedState = test.toUiState()
                    val borehole = loadedState.boreholeId?.let { projectDao.getBoreholeById(it, currentUserId).first() }
                    _uiState.update {
                        loadedState.copy(
                            isCalculated = loadedState.result != null,
                            selectedBorehole = borehole
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(testType = type) }
        calculatePermeability()
    }

    fun onConstHeadInputChanged(l: String = _uiState.value.data.constHeadSampleLength, a: String = _uiState.value.data.constHeadSampleArea, h: String = _uiState.value.data.constHeadHeadDiff, t: String = _uiState.value.data.constHeadTime, q: String = _uiState.value.data.constHeadQuantity) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(constHeadSampleLength = l, constHeadSampleArea = a, constHeadHeadDiff = h, constHeadTime = t, constHeadQuantity = q))
        }
        calculatePermeability()
    }

    fun onFallHeadInputChanged(sampleLength: String = _uiState.value.data.fallHeadSampleLength, sampleArea: String = _uiState.value.data.fallHeadSampleArea, standpipeArea: String = _uiState.value.data.fallHeadStandpipeArea, initialHead: String = _uiState.value.data.fallHeadInitialHead, finalHead: String = _uiState.value.data.fallHeadFinalHead, time: String = _uiState.value.data.fallHeadTime) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(fallHeadSampleLength = sampleLength, fallHeadSampleArea = sampleArea, fallHeadStandpipeArea = standpipeArea, fallHeadInitialHead = initialHead, fallHeadFinalHead = finalHead, fallHeadTime = time))
        }
        calculatePermeability()
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update { 
            it.copy(
                selectedBorehole = borehole,
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update { 
            it.copy(
                selectedBorehole = null,
                boreholeId = null,
                testInfo = it.testInfo.copy(
                    boreholeNo = ""
                )
            )
        }
    }
    //endregion

    fun calculatePermeability() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val resultK = if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            val q = state.data.constHeadQuantity.toDoubleOrNull()
            val l = state.data.constHeadSampleLength.toDoubleOrNull()
            val a = state.data.constHeadSampleArea.toDoubleOrNull()
            val h = state.data.constHeadHeadDiff.toDoubleOrNull()
            val t = state.data.constHeadTime.toDoubleOrNull()
            if (listOf(q, l, a, h, t).all { it != null } && a!! > 0 && h!! > 0 && t!! > 0) (q!! * l!!) / (a * h * t) else null
        } else {
            val a_sp = state.data.fallHeadStandpipeArea.toDoubleOrNull()
            val l = state.data.fallHeadSampleLength.toDoubleOrNull()
            val a_s = state.data.fallHeadSampleArea.toDoubleOrNull()
            val t = state.data.fallHeadTime.toDoubleOrNull()
            val h1 = state.data.fallHeadInitialHead.toDoubleOrNull()
            val h2 = state.data.fallHeadFinalHead.toDoubleOrNull()

            if (listOf(a_sp, l, a_s, t, h1, h2).all { it != null } && a_s!! > 0 && t!! > 0 && h2!! > 0 && h1!! > h2) {
                2.303 * (a_sp!! * l!!) / (a_s * t) * log10(h1 / h2)
            } else {
                null
            }
        }
        _uiState.update { it.copy(result = resultK?.let { PermeabilityResult(it) }, isCalculated = resultK != null) }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
                _uiState.update {
                    it.copy(
                        data = it.data.copy(
                            constHeadSampleLength = "15.0",
                            constHeadSampleArea = "30.0",
                            constHeadHeadDiff = "20.0",
                            constHeadTime = "60.0",
                            constHeadQuantity = String.format(Locale.US, "%.1f", kotlin.random.Random.nextDouble(100.0, 150.0))
                        ),
                        testInfo = it.testInfo.copy(
                            sampleNo = "CH-EXP-${kotlin.random.Random.nextInt(100)}",
                            sampleDescription = "Clean Sand (SP) - Example",
                            depth = "2.0m"
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        data = it.data.copy(
                            fallHeadSampleLength = "12.0",
                            fallHeadSampleArea = "25.0",
                            fallHeadStandpipeArea = "1.5",
                            fallHeadInitialHead = "100.0",
                            fallHeadFinalHead = String.format(Locale.US, "%.1f", kotlin.random.Random.nextDouble(60.0, 85.0)),
                            fallHeadTime = "120.0"
                        ),
                        testInfo = it.testInfo.copy(
                            sampleNo = "FH-EXP-${kotlin.random.Random.nextInt(100)}",
                            sampleDescription = "Silty Sand (SM) - Example",
                            depth = "5.0m"
                        )
                    )
                }
            }
            calculatePermeability()
        }
    }

    override fun createSummary(test: PermeabilityTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "K: ${String.format(Locale.US, "%.2E", result.permeability)} cm/s"
        } else "No results"
        
        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.PERMEABILITY.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = test.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = PermeabilityTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            testType = state.testType,
            data = state.data,
            result = state.result
        )

        viewModelScope.launch {
            permeabilityRepository.saveTest(testEntity)
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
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

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = PermeabilityReport(testInfo = state.testInfo, testType = state.testType, data = state.data, result = state.result!!)
                val tempFile = File(context.cacheDir, "Permeability_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generatePermeabilityReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "Permeability_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Error") } }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
