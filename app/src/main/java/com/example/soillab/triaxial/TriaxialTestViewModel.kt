package com.example.soillab.triaxial

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.*
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.triaxial.repo.TriaxialRepository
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
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class TriaxialTestUiState(
    val report: TriaxialTestReport = TriaxialTestReport(
        data = TriaxialTestData(
            specimens = listOf(
                TriaxialSpecimenPoint(id = 1),
                TriaxialSpecimenPoint(id = 2),
                TriaxialSpecimenPoint(id = 3)
            )
        )
    ),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class TriaxialTestViewModel @Inject constructor(
    private val repository: TriaxialRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    userManager: UserManager,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<TriaxialTestReport, TriaxialTestUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(TriaxialTestUiState())
    val uiState: StateFlow<TriaxialTestUiState> = _uiState.asStateFlow()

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
                        report = TriaxialTestReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo,
                            data = TriaxialTestData(specimens = listOf(
                                TriaxialSpecimenPoint(id = 1),
                                TriaxialSpecimenPoint(id = 2),
                                TriaxialSpecimenPoint(id = 3)
                            ))
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getReportById(reportId, currentUserId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onSampleDimensionsChange(diameter: String, height: String) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(data = state.report.data.copy(sampleDiameter = diameter, sampleHeight = height)))
        }
        calculate()
    }

    fun onSpecimenPointChange(id: Int, confiningStress: String, deviatorStress: String) {
        _uiState.update { state ->
            val updatedSpecimens = state.report.data.specimens.map {
                if (it.id == id) it.copy(confiningStress = confiningStress, deviatorStress = deviatorStress) else it
            }
            state.copy(report = state.report.copy(data = state.report.data.copy(specimens = updatedSpecimens)))
        }
        calculate()
    }

    fun addSpecimen() {
        _uiState.update { state ->
            val currentSpecimens = state.report.data.specimens.toMutableList()
            val nextId = (currentSpecimens.maxOfOrNull { it.id } ?: 0) + 1
            val updatedData = state.report.data.copy(specimens = currentSpecimens + TriaxialSpecimenPoint(id = nextId))
            state.copy(report = state.report.copy(data = updatedData))
        }
        calculate()
    }

    fun removeSpecimen(id: Int) {
        _uiState.update { state ->
            val currentSpecimens = state.report.data.specimens.toMutableList()
            if (currentSpecimens.size > 2) {
                val updatedData = state.report.data.copy(specimens = currentSpecimens.filter { it.id != id })
                state.copy(report = state.report.copy(data = updatedData))
            } else {
                viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
                state
            }
        }
        calculate()
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName
                    )
                )
            )
        }
    }
    //endregion

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        viewModelScope.launch(Dispatchers.Default) {
            val report = _uiState.value.report
            val result = TriaxialTestCalculator.calculate(report.data)
            _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = result != null) }
        }
    }

    override fun createSummary(report: TriaxialTestReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("No result")
        val summaryText = "C: ${String.format(Locale.US, "%.1f", result.cohesion)} kPa, Phi: ${String.format(Locale.US, "%.1f", result.frictionAngle)}°"
        
        return createReportSummary(
            reportId = report.id,
            testType = AppScreen.TRIAXIAL_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        executeSave(reportToSave) {
            repository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val exampleSpecimens = com.example.soillab.util.ExampleDataGenerator.generateTriaxialExample()
            val exampleData = TriaxialTestData(sampleDiameter = "38.0", sampleHeight = "76.0", specimens = exampleSpecimens)
            _uiState.update { it.copy(report = it.report.copy(data = exampleData, testInfo = it.report.testInfo.copy(sampleNo = "TX-EXP-${kotlin.random.Random.nextInt(100)}", sampleDescription = "Firm Clayey Silt (Example)"))) }
            calculate()
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val report = state.report
                if (report.result == null) throw IllegalStateException(context.getString(R.string.error_fill_info_and_compute))

                val borehole = if (!report.boreholeId.isNullOrBlank()) projectDao.getBoreholeById(report.boreholeId!!, currentUserId).first() else null
                val project = borehole?.projectId?.let { projectDao.getProjectById(it, currentUserId).first() }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    projectId = UUID.randomUUID().toString(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: OrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                val tempFile = File(context.cacheDir, "Triaxial_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateTriaxialReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "Triaxial_Report_${report.testInfo.sampleNo}.pdf")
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
