package com.example.soillab.specificgravity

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
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.specificgravity.repo.SpecificGravityRepository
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
import kotlin.math.abs

data class SpecificGravityUiState(
    val testInfo: TestInfo = TestInfo(),
    val massDrySoil: String = "",
    val massPycWater: String = "",
    val massPycSoilWater: String = "",
    val temperature: String = "20.0",
    val result: GsResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SpecificGravityViewModel @Inject constructor(
    private val repository: SpecificGravityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState: StateFlow<SpecificGravityUiState> = _uiState.asStateFlow()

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
            val report = repository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        massDrySoil = report.fineData?.massDrySoil.orEmpty(),
                        massPycWater = report.fineData?.massPycnometerWater.orEmpty(),
                        massPycSoilWater = report.fineData?.massPycnometerSoilWater.orEmpty(),
                        temperature = report.fineData?.temperature?.toString().orEmpty(),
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

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onDrySoilMassChange(v: String) { _uiState.update { it.copy(massDrySoil = v, result = null) } }
    fun onPycWaterMassChange(v: String) { _uiState.update { it.copy(massPycWater = v, result = null) } }
    fun onPycSoilWaterMassChange(v: String) { _uiState.update { it.copy(massPycSoilWater = v, result = null) } }
    fun onTempChange(v: String) { _uiState.update { it.copy(temperature = v, result = null) } }

    fun calculate() {
        val s = uiState.value
        val m2 = s.massPycWater.toDoubleOrNull()
        val m3 = s.massPycSoilWater.toDoubleOrNull()
        val mo = s.massDrySoil.toDoubleOrNull()
        val temp = s.temperature.toDoubleOrNull() ?: 20.0

        if (m2 != null && m3 != null && mo != null && mo > 0) {
            val denominator = mo + m2 - m3
            if (abs(denominator) > 1e-9) { // Avoid division by zero
                val gt = mo / denominator
                val k = SpecificGravityCalculator.getCorrectionFactorK(temp)
                val gs = gt * k
                _uiState.update {
                    it.copy(result = GsResult(specificGravity = gs, waterTemp = temp, kFactor = k))
                }
                return
            }
        }
        viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        if (state.selectedBorehole == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_borehole_link_required) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = SpecificGravityReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    testType = GsTestType.FINE_SOIL, 
                    fineData = GsFineSoilData(
                        massDrySoil = state.massDrySoil,
                        massPycnometerWater = state.massPycWater,
                        massPycnometerSoilWater = state.massPycSoilWater,
                        temperature = state.temperature.toDoubleOrNull() ?: 20.0
                    ),
                    coarseData = null,
                    result = state.result
                )
                repository.saveReport(report)
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.SPECIFIC_GRAVITY.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = "Gs: ${String.format(Locale.US, "%.3f", state.result.specificGravity)}"
                )
                reportDao.insertReportSummary(summary)
                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                if (state.result == null || state.selectedBorehole == null) {
                    throw Exception("Result or Borehole not available for export.")
                }
                val report = SpecificGravityReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    testType = GsTestType.FINE_SOIL, 
                    fineData = GsFineSoilData(
                        massDrySoil = state.massDrySoil,
                        massPycnometerWater = state.massPycWater,
                        massPycnometerSoilWater = state.massPycSoilWater,
                        temperature = state.temperature.toDoubleOrNull() ?: 20.0
                    ),
                    coarseData = null,
                    result = state.result
                )
                val project = projectRepository.getProjectById(state.selectedBorehole.projectId)
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Gs_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSpecificGravityReport(
                    project = project ?: Project(projectName = "N/A", clientName = "N/A", location = "N/A"),
                    borehole = state.selectedBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                val publicUri = saveFileToPublicDownloads(tempFile, "Specific_Gravity_Report_${state.testInfo.sampleNo}.pdf")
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
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/SoilLab"
                )
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }

    fun clearData() { _uiState.update { SpecificGravityUiState(testInfo = it.testInfo, selectedBorehole = it.selectedBorehole) } }
    fun loadExampleData() { _uiState.update { it.copy(massDrySoil = "150.0", massPycWater = "850.5", massPycSoilWater = "945.2", temperature = "24.5") } }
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
