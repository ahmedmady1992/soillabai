package com.example.soillab.fielddensity

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.fielddensity.repo.SandConeRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class SandConeUiState(
    val testInfo: TestInfo = TestInfo(),
    val calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    val fieldTestData: SandConeFieldData = SandConeFieldData(),
    val availableProctorReports: List<ProctorReport> = emptyList(),
    val selectedProctorReport: ProctorReport? = null,
    val manualMdd: String = "",
    val result: SandConeResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SandConeViewModel @Inject constructor(
    private val sandConeRepository: SandConeRepository,
    private val proctorRepository: ProctorRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState: StateFlow<SandConeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadProctorReports()
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun loadProctorReports() {
        viewModelScope.launch {
            proctorRepository.allReports.collect { reports ->
                _uiState.update { it.copy(availableProctorReports = reports) }
            }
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
        if(reportId.isNullOrEmpty() || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = sandConeRepository.getReportById(reportId)
            if (report != null) {
                val proctorReport = report.selectedProctorId?.let { pId -> proctorRepository.getReportById(pId) }
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                val manualMdd = if (proctorReport == null) report.result?.proctorMDD?.let { String.format(Locale.US, "%.3f", it) } ?: "" else ""
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        calibrationData = report.calibrationData,
                        fieldTestData = report.fieldTestData,
                        result = report.result,
                        selectedProctorReport = proctorReport,
                        manualMdd = manualMdd,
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

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onCalibrationDataChange(newData: SandConeCalibrationData) { _uiState.update { it.copy(calibrationData = newData) }; calculate() }
    fun onFieldDataChange(newData: SandConeFieldData) { _uiState.update { it.copy(fieldTestData = newData) }; calculate() }
    fun onManualMddChange(mdd: String) { _uiState.update { it.copy(manualMdd = mdd) }; calculate() }
    fun onProctorReportSelected(report: ProctorReport?) { _uiState.update { it.copy(selectedProctorReport = report, manualMdd = "") }; calculate() }

    fun calculate() {
        val state = _uiState.value
        val mddToUse = state.selectedProctorReport?.result?.maxDryDensity?.toDouble() ?: state.manualMdd.toDoubleOrNull()
        val result = SandConeCalculator.calculate(state.calibrationData, state.fieldTestData, mddToUse)
        _uiState.update { it.copy(result = result) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || state.selectedBorehole == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = SandConeReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    calibrationData = state.calibrationData,
                    fieldTestData = state.fieldTestData,
                    selectedProctorId = state.selectedProctorReport?.id,
                    result = state.result
                )
                sandConeRepository.saveReport(report)
                val compaction = state.result.compactionPercentage?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
                val summaryText = "Compaction: $compaction% (Dry Density: ${String.format(Locale.US, "%.3f", state.result.dryDensity)})"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.FIELD_DENSITY.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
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
                val report = SandConeReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    calibrationData = state.calibrationData,
                    fieldTestData = state.fieldTestData,
                    selectedProctorId = state.selectedProctorReport?.id,
                    result = state.result
                )
                val project = projectRepository.getProjectById(state.selectedBorehole.projectId)
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "SandCone_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSandConeReport(
                    project = project ?: Project(projectName = "N/A", clientName = "N/A", location = "N/A"),
                    borehole = state.selectedBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                val publicUri = saveFileToPublicDownloads(tempFile, "Sand_Cone_Report_${state.testInfo.sampleNo}.pdf")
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

    fun loadExampleData() {
        viewModelScope.launch {
            val example = SandConeExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    calibrationData = example.calibrationData,
                    fieldTestData = example.fieldTestData,
                    testInfo = it.testInfo.copy(sampleDescription = "Example Data"),
                    result = null,
                    selectedProctorReport = null,
                    manualMdd = "2.150" // Example MDD
                )
            }
            calculate()
        }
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

    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}
