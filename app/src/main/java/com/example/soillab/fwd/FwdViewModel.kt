package com.example.soillab.fwd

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
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.fwd.repo.FwdRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.pow

data class FwdUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    val readings: List<FwdSensorReading> = listOf(
        FwdSensorReading("0", ""),
        FwdSensorReading("300", ""),
        FwdSensorReading("600", ""),
        FwdSensorReading("900", ""),
        FwdSensorReading("1200", ""),
        FwdSensorReading("1500", "")
    ),
    val result: FwdResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val boreholeIdArg: String = savedStateHandle["boreholeId"] ?: ""

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeIdArg.isNotEmpty()) projectRepository.getBoreholeById(boreholeIdArg) else null
            val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "",
                        projectName = project?.projectName ?: "",
                        clientName = project?.clientName ?: "",
                        location = project?.location ?: ""
                    ),
                    selectedBorehole = borehole
                )
            }
        }
    }

    fun loadReport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getFwdReportById(id)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        readings = report.readings,
                        result = report.result,
                        currentReportId = report.id,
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

    fun onTestInfoChange(info: TestInfo) {
        _uiState.update { it.copy(testInfo = info) }
    }

    fun onRadiusChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(plateRadius = v), result = null) }
    }

    fun onLoadChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(appliedLoad = v), result = null) }
    }

    fun updateReading(index: Int, value: String) {
        _uiState.update { state ->
            val newReadings = state.readings.toMutableList()
            if (index in newReadings.indices) {
                newReadings[index] = newReadings[index].copy(deflectionMicrons = value)
            }
            state.copy(readings = newReadings, result = null)
        }
    }

    fun calculate() {
        val state = _uiState.value
        val loadKn = state.data.appliedLoad.toDoubleOrNull()
        val radiusMm = state.data.plateRadius.toDoubleOrNull()
        val centerDeflectionMicrons = state.readings.firstOrNull { it.offsetMm == "0" }?.deflectionMicrons?.toDoubleOrNull()

        if (loadKn != null && radiusMm != null && centerDeflectionMicrons != null && centerDeflectionMicrons > 0) {
            val poisson = 0.35
            val loadN = loadKn * 1000.0
            val deflectionMm = centerDeflectionMicrons / 1000.0
            val modulusMpa = (2 * (1 - poisson.pow(2)) * loadN) / (Math.PI * radiusMm * deflectionMm)

            val result = FwdResult(elasticModulus = modulusMpa)
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val currentBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeIdArg

        viewModelScope.launch(Dispatchers.IO) {
            val updatedTestInfo = state.testInfo.copy(
                projectId = "Default_Project"
            )

            val report = FwdReport(
                id = state.currentReportId ?: UUID.randomUUID().toString(),
                boreholeId = currentBoreholeId,
                testInfo = updatedTestInfo,
                data = state.data,
                readings = state.readings,
                result = state.result
            )
            repository.saveFwdReport(report)

            if (currentBoreholeId.isNotBlank()) {
                val summaryText = "E0: ${String.format(Locale.US, "%.1f", state.result.elasticModulus)} MPa"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = currentBoreholeId,
                    testType = AppScreen.FWD.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)
            }

            _uiState.update { it.copy(currentReportId = report.id) }
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                if (state.result == null || state.selectedBorehole == null) {
                    throw Exception("Result or Borehole not available for export.")
                }
                
                val report = FwdReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    data = state.data,
                    readings = state.readings,
                    result = state.result
                )
                val project = projectRepository.getProjectById(state.selectedBorehole.projectId)
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "FWD_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateFwdReport(
                    project = project ?: Project(projectName="N/A", clientName="N/A", location = "N/A"), 
                    borehole = state.selectedBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "FWD_Report_${state.testInfo.sampleNo}.pdf")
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
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = _uiState.value.testInfo.copy(boreholeNo = "")) } }
}