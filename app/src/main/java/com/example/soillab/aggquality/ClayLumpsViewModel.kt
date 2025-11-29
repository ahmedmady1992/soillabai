package com.example.soillab.aggquality

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.repo.AggQualityRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ClayLumpsViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClayLumpsUiState())
    val uiState: StateFlow<ClayLumpsUiState> = _uiState.asStateFlow()

    private val _uiEvents = Channel<UiEvent>()
    val uiEvents = _uiEvents.receiveAsFlow()

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onDataChange(newData: ClayLumpsData) {
        _uiState.update { it.copy(data = newData) }
    }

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

    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) }
    }

    fun calculate() {
        val data = _uiState.value.data
        val result = AggregateQualityCalculator.calculateClayLumps(data)

        if (result != null) {
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _uiEvents.send(UiEvent.ShowSnackbar("Please enter valid numeric values. Final weight cannot be greater than initial weight.")) }
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentState = _uiState.value
            val selectedBorehole = currentState.selectedBorehole
            if (selectedBorehole == null && currentState.testInfo.boreholeNo.isBlank()) {
                _uiEvents.send(UiEvent.ShowSnackbar("Please link a borehole to this test."))
                _uiEvents.send(UiEvent.RequestBoreholeLink)
                return@launch
            }
            if(currentState.result == null){
                _uiEvents.send(UiEvent.ShowSnackbar("Please calculate the results before saving."))
                return@launch
            }

            val report = ClayLumpsReport(
                id = currentState.reportId ?: UUID.randomUUID().toString(),
                boreholeId = selectedBorehole?.boreholeId?.toString() ?: "",
                testInfo = currentState.testInfo,
                data = currentState.data,
                result = currentState.result
            )

            try {
                repository.saveClayLumpsReport(report)
                
                val summaryText = "Loss: ${String.format(Locale.US, "%.1f", currentState.result.percentLoss)}%"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.CLAY_LUMPS_TEST.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(reportId = report.id) }
                _uiEvents.send(UiEvent.ShowSnackbar("Report saved successfully."))
            } catch (e: Exception) {
                _uiEvents.send(UiEvent.ShowSnackbar("Error saving report: ${e.message}"))
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getClayLumpsReport(reportId)

            if (report != null) {
                val borehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        reportId = report.id,
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        selectedBorehole = borehole,
                        isLoading = false
                    )
                }
            } else {
                 _uiState.update { it.copy(isLoading = false) }
                 _uiEvents.send(UiEvent.ShowSnackbar("Error loading report data."))
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                if (state.result == null) {
                    throw Exception("Result not available for export.")
                }
                
                val borehole = state.selectedBorehole ?: if (state.reportId != null) {
                    repository.getClayLumpsReport(state.reportId)?.boreholeId?.let { projectRepository.getBoreholeById(it) }
                } else null
                
                val report = ClayLumpsReport(
                    id = state.reportId ?: UUID.randomUUID().toString(),
                    boreholeId = borehole?.boreholeId?.toString() ?: "",
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )
                
                val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "ClayLumps_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateClayLumpsReport(
                    project = project ?: Project(projectName=state.testInfo.projectName.ifEmpty { "N/A" }, clientName=state.testInfo.clientName.ifEmpty { "N/A" }, location = state.testInfo.location.ifEmpty { null }),
                    borehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, boreholeId = UUID.randomUUID(), projectId = UUID.randomUUID(), depth = null, latitude = null, longitude = null),
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Clay_Lumps_Report_${state.testInfo.sampleNo}.pdf")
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
        _uiState.update {
            it.copy(
                data = ClayLumpsData(
                    initialWeight = "1250.5",
                    finalWeight = "1241.0",
                    specLimit = "1.0"
                ),
                result = null
            )
        }
        viewModelScope.launch { _uiEvents.send(UiEvent.ShowSnackbar("Example data loaded. Press Calculate to view results.")) }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        data class ShowToast(val message: String): UiEvent()
        object RequestBoreholeLink : UiEvent()
    }
}

data class ClayLumpsUiState(
    val reportId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: ClayLumpsData = ClayLumpsData(),
    val result: ClayLumpsResult? = null,
    val selectedBorehole: Borehole? = null,
    val isLoading: Boolean = false,
)
