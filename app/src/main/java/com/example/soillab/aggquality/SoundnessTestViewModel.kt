package com.example.soillab.aggquality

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
import com.example.soillab.aggquality.repo.AggregateQualityRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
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

data class SoundnessTestUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: SoundnessData = SoundnessData(),
    val result: SoundnessTestResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SoundnessTestViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SoundnessTestUiState())
    val uiState: StateFlow<SoundnessTestUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "",
                        projectName = project?.projectName ?: "",
                        clientName = project?.clientName ?: "",
                        location = project?.location ?: ""
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val reportWithDetails = repository.getSoundnessTest(reportId)
            if (reportWithDetails != null) {
                val report = reportWithDetails.test
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        currentReportId = report.testId,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onFractionDataChange(index: Int, initial: String, final: String) {
        val currentFractions = _uiState.value.data.fractions.toMutableList()
        if (index in currentFractions.indices) {
            currentFractions[index] = currentFractions[index].copy(initialWeight = initial, finalWeight = final)
            _uiState.update { it.copy(data = it.data.copy(fractions = currentFractions), result = null) }
        }
    }
    
    fun onDataChange(newData: SoundnessData) {
        _uiState.update { it.copy(data = newData, result = null) }
    }

    fun onSolutionTypeChange(type: SoundnessSolutionType) {
        _uiState.update { it.copy(data = it.data.copy(solutionType = type)) }
    }

    fun calculate() {
        val result = AggregateQualityCalculator.calculateSoundness(_uiState.value.data)
        _uiState.update { it.copy(result = result) }
        if (result == null) viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || (state.selectedBorehole == null && state.testInfo.boreholeNo.isBlank())) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = SoundnessTest(
                    testId = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole?.boreholeId?.toString() ?: "",
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )
                // Assuming fractions are part of the uiState.data
                val fractions = state.data.fractions.map {
                    SoundnessFractionEntity(
                        testId = report.testId,
                        sieveSize = it.sieveSize,
                        initialWeight = it.initialWeight,
                        finalWeight = it.finalWeight
                    )
                }
                repository.saveSoundnessTest(report, fractions)
                val summary = ReportSummary(
                    reportId = report.testId,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.SOUNDNESS_TEST.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    testDateLong = System.currentTimeMillis(),
                    summaryText = "Weighted Avg. Loss: ${String.format(Locale.US, "%.1f", state.result.weightedAverageLoss)}%"
                )
                reportDao.insertReportSummary(summary)
                _uiState.update { it.copy(currentReportId = report.testId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (_: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                if (state.result == null) throw Exception("Result not available.")
                
                val borehole = state.selectedBorehole ?: if (state.currentReportId != null) {
                     repository.getSoundnessTest(state.currentReportId)?.test?.boreholeId?.let { projectRepository.getBoreholeById(it) }
                } else null

                val report = SoundnessReport(
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )
                val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Soundness_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateSoundnessReport(
                    project = project ?: Project(projectName=state.testInfo.projectName.ifEmpty { "N/A" }, clientName=state.testInfo.clientName.ifEmpty { "N/A" }, location = state.testInfo.location.ifEmpty { null }),
                    borehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, boreholeId = UUID.randomUUID(), projectId = UUID.randomUUID(), depth = null, latitude = null, longitude = null),
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Soundness_Report_${state.testInfo.sampleNo}.pdf")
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

    fun loadExampleData() {
        val example = SoundnessExampleDataGenerator.generate()
        _uiState.update { it.copy(data = example.data, result = null) }
        calculate()
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(borehole.projectId)
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole.boreholeName,
                        projectName = project?.projectName ?: it.testInfo.projectName,
                        clientName = project?.clientName ?: it.testInfo.clientName,
                        location = project?.location ?: it.testInfo.location
                    )
                )
            }
        }
    }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}
