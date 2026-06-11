package com.example.soillab.consolidation

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.consolidation.repo.ConsolidationRepository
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

data class ConsolidationViewModelUiState(
    val report: ConsolidationTestWithDetails = ConsolidationTestWithDetails(ConsolidationTest("", "", "", TestInfo(), ConsolidationData()), emptyList(), null),
    val isLoading: Boolean = false
)

@HiltViewModel
class ConsolidationViewModel @Inject constructor(
    private val repository: ConsolidationRepository,
    private val projectRepository: ProjectRepository,
    private val reportSummaryDao: ReportSummaryDao,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val userManager: UserManager,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val currentUserId: String get() = userManager.userId ?: ""

    private val _uiState = MutableStateFlow(ConsolidationViewModelUiState())
    val uiState: StateFlow<ConsolidationViewModelUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage = _userMessage.asSharedFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: "new"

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
            if (reportId == null || reportId == "new") {
                val initialBoreholeId = if (boreholeId == "new") "" else boreholeId
                val newReport = ConsolidationTestWithDetails(
                    test = ConsolidationTest(
                        testId = UUID.randomUUID().toString(),
                        userId = currentUserId,
                        boreholeId = initialBoreholeId,
                        testInfo = TestInfo(boreholeId = initialBoreholeId),
                        data = ConsolidationData()
                    ),
                    readings = listOf(ConsolidationReadingEntity(UUID.randomUUID().toString(), "", "")),
                    result = null
                )
                _uiState.update { it.copy(report = newReport, isLoading = false) }
            } else {
                val existing = repository.getTestById(reportId, currentUserId)
                if (existing != null) {
                    _uiState.update { it.copy(report = existing, isLoading = false) }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_report_not_found)
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(test = it.report.test.copy(testInfo = newInfo))) }
    }

    fun onDataChange(diameter: String, height: String, gs: String, initialMoisture: String, finalMoisture: String) {
        _uiState.update { 
            it.copy(report = it.report.copy(test = it.report.test.copy(data = it.report.test.data.copy(
                sampleDiameter = diameter, sampleHeight = height, specificGravity = gs, initialMoisture = initialMoisture, finalMoisture = finalMoisture
            ))))
        }
        calculate()
    }

    fun addReading() {
        _uiState.update {
            it.copy(report = it.report.copy(readings = it.report.readings + ConsolidationReadingEntity(it.report.test.testId, "", "")))
        }
        calculate()
    }

    fun removeReading(index: Int) {
        _uiState.update {
            if (it.report.readings.size > 1) {
                val newList = it.report.readings.toMutableList().apply { removeAt(index) }
                it.copy(report = it.report.copy(readings = newList))
            } else it
        }
        calculate()
    }

    fun updateReading(index: Int, pressure: String, dial: String) {
        _uiState.update {
            val updated = it.report.readings.toMutableList().apply { 
                this[index] = this[index].copy(pressure = pressure, finalDialReading = dial)
            }
            it.copy(report = it.report.copy(readings = updated))
        }
        calculate()
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(report = it.report.copy(test = it.report.test.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.report.test.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName)
            )))
        }
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        viewModelScope.launch(Dispatchers.Default) {
            val result = calculateConsolidation(state.report)
            _uiState.update { it.copy(report = it.report.copy(result = result)) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.report.test.boreholeId.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
            return
        }
        val result = state.report.result ?: return
        viewModelScope.launch {
            repository.saveTest(state.report.test, state.report.readings, result)
            val summary = ReportSummary(
                reportId = state.report.test.testId,
                userId = currentUserId,
                boreholeId = state.report.test.boreholeId,
                testType = AppScreen.CONSOLIDATION_TEST.name,
                sampleNo = state.report.test.testInfo.sampleNo,
                testDate = state.report.test.testInfo.testDate,
                testDateLong = System.currentTimeMillis(),
                summaryText = "Cc: ${String.format(Locale.US, "%.3f", result.compressionIndex)}"
            )
            reportSummaryDao.insertReportSummary(summary)
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = state.report.test.boreholeId.ifEmpty { throw Exception("Select Borehole") }
                val borehole = projectRepository.getBoreholeById(bhId, currentUserId) ?: throw Exception("Borehole not found")
                val project = projectRepository.getProjectById(borehole.projectId, currentUserId) ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val tempFile = File(context.cacheDir, "Consolidation_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateConsolidationReport(project, borehole, state.report, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "Consolidation_${state.report.test.testInfo.sampleNo}.pdf")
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

    fun loadExampleData() {
        val testId = _uiState.value.report.test.testId
        val exampleReadings = com.example.soillab.util.ExampleDataGenerator.generateConsolidationExample(testId)
        _uiState.update { 
            it.copy(report = it.report.copy(
                test = it.report.test.copy(
                    data = ConsolidationData(
                        sampleDiameter = "50.0",
                        sampleHeight = "20.0",
                        specificGravity = "2.70",
                        initialMoisture = "18.5"
                    ),
                    testInfo = it.report.test.testInfo.copy(
                        sampleNo = "CON-EXP-${kotlin.random.Random.nextInt(100)}",
                        sampleDescription = "Soft to Medium Clay (Example)"
                    )
                ),
                readings = exampleReadings
            ))
        }
        calculate()
    }
}
