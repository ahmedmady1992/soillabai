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
import com.example.soillab.data.*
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

data class AggregateSgUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null,
    val isLoading: Boolean = false,
    val selectedTab: Int = 0
)

data class AggregateSgReport(
    val testInfo: TestInfo,
    val testType: AggregateSgTestType,
    val data: AggregateSgData,
    val result: AggregateSgResult
)

@HiltViewModel
class AggregateSgViewModel @Inject constructor(
    private val repository: AggregateUnitWeightRepository,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AggregateSgTest, AggregateSgUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(AggregateSgUiState())
    val uiState: StateFlow<AggregateSgUiState> = _uiState.asStateFlow()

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
                repository.getAggregateSgTest(reportId, currentUserId)?.let { test ->
                    _uiState.update { test.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // Trial Management
    fun addTrial() {
        _uiState.update { state ->
            val newList = state.data.trials.toMutableList().apply { add(AggregateSgTrial()) }
            state.copy(data = state.data.copy(trials = newList))
        }
    }

    fun removeTrial(trialId: String) {
        _uiState.update { state ->
            if (state.data.trials.size <= 1) return@update state
            val newList = state.data.trials.filter { it.id != trialId }
            state.copy(data = state.data.copy(trials = newList))
        }
        calculateSg()
    }

    fun updateTrial(updatedTrial: AggregateSgTrial) {
        _uiState.update { state ->
            val newList = state.data.trials.map { if (it.id == updatedTrial.id) updatedTrial else it }
            state.copy(data = state.data.copy(trials = newList))
        }
        calculateSg()
    }

    fun updateTab(index: Int) { _uiState.update { it.copy(selectedTab = index) } }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onTestTypeChange(type: AggregateSgTestType) {
        _uiState.update { it.copy(testType = type) }
        calculateSg()
    }

    fun onTemperatureChange(temp: String) {
        _uiState.update { it.copy(data = it.data.copy(testTemperature = temp)) }
        calculateSg()
    }

    fun onNmasChange(nmas: String) {
        _uiState.update { it.copy(data = it.data.copy(nmas = nmas)) }
        calculateSg()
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

    fun calculateSg() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        viewModelScope.launch(Dispatchers.Default) {
            val state = _uiState.value
            val result = AggregateSgCalculator.calculate(state.data, state.testType)
            _uiState.update { it.copy(result = result) }
        }
    }

    override fun createSummary(test: AggregateSgTest): ReportSummary {
        val result = test.result
        val summaryText = if (result != null) "Avg Bulk SG: ${String.format(Locale.US, "%.3f", result.avgBulkDryGs)}" else "No results"

        return createReportSummary(
            reportId = test.testId,
            testType = AppScreen.AGGREGATE_SG.name,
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
        val testEntity = state.toEntity(state.testId, state.boreholeId)
        executeSave(testEntity) { report ->
            repository.saveAggregateSgTest(report)
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        val exampleTrials = if (_uiState.value.testType == AggregateSgTestType.COARSE) {
            listOf(
                AggregateSgTrial(dryMass = "5000.0", ssdMass = "5050.0", submergedMass = "3150.0"),
                AggregateSgTrial(dryMass = "5012.0", ssdMass = "5065.0", submergedMass = "3162.0")
            )
        } else {
            listOf(
                AggregateSgTrial(dryMass = "500.0", ssdMass = "505.0", pycWaterMass = "650.0", pycSampleWaterMass = "965.0"),
                AggregateSgTrial(dryMass = "502.0", ssdMass = "508.0", pycWaterMass = "652.0", pycSampleWaterMass = "968.0")
            )
        }
        _uiState.update { it.copy(data = it.data.copy(trials = exampleTrials), testInfo = it.testInfo.copy(sampleNo = "SG-EXP-${Random().nextInt(100)}")) }
        calculateSg()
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

                val report = AggregateSgReport(testInfo = state.testInfo, testType = state.testType, data = state.data, result = state.result!!)
                val tempFile = File(context.cacheDir, "Aggregate_SG_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateAggregateSgReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, context.getString(R.string.file_agg_sg_report, state.testInfo.sampleNo))
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown_occurred)) }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + context.getString(R.string.soil_lab_directory))
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
