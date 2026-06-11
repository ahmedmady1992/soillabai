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
import com.example.soillab.aggregate.repo.AggregateUnitWeightRepository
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

data class AggregateUnitWeightUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: UnitWeightDataCore = UnitWeightDataCore(),
    val result: UnitWeightResultCore? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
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
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<UnitWeightCore, AggregateUnitWeightUiState>(savedStateHandle, userManager, projectDao, reportDao) {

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
                    _uiState.update { testDetails.toUiState() }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    // UI Event Handlers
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

    fun onDataChange(newData: UnitWeightDataCore) {
        _uiState.update { it.copy(data = newData) }
        calculate()
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val data = state.data
        val wSampleMold = data.weightMoldAndSample.toDoubleOrNull() ?: 0.0
        val wMold = data.weightMold.toDoubleOrNull() ?: 0.0
        val vMold = data.volumeMold.toDoubleOrNull() ?: 1.0
        
        if (wSampleMold > 0 && vMold > 0) {
            val uw = (wSampleMold - wMold) / vMold
            _uiState.update { it.copy(result = UnitWeightResultCore(unitWeight = uw), isCalculated = true) }
        }
    }

    override fun createSummary(report: UnitWeightCore): ReportSummary {
        val res = report.result
        val summaryText = if (res != null) {
            "Unit Weight: ${String.format(Locale.US, "%.1f", res.unitWeight)} kg/m³"
        } else "No results"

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
        val testEntity = state.toEntity(state.testId, state.boreholeId)

        viewModelScope.launch {
            repository.saveUnitWeightTest(testEntity)
            reportDao.insertReportSummary(createSummary(testEntity))
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun loadExampleData() {
        _uiState.update {
            it.copy(
                data = UnitWeightDataCore(
                    volumeMold = "0.014",
                    weightMold = "5200.0",
                    weightMoldAndSample = "24500.0",
                    method = UnitWeightMethod.RODDING
                ),
                testInfo = it.testInfo.copy(sampleNo = "UW-EXP-${Random().nextInt(100)}", depth = "Surface")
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

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val report = state.toEntity(state.testId, bhId)
                val tempFile = File(context.cacheDir, "UnitWeight_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateUnitWeightReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "UW_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save PDF") }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: "Error") } }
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
