package com.example.soillab.proctor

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
import com.example.soillab.proctor.repo.ProctorRepository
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

// --- Proctor UI State ---
data class ProctorUiState(
    val parameters: ProctorTestParameters = ProctorTestParameters(),
    val points: List<ProctorDataPoint> = emptyList(),
    val result: ProctorResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    // Current point input data
    val currentWetSoilMold: String = "",
    val currentMoisture: String = "",
    // Field compaction simulator data
    val fieldMoistureInput: String = "",
    val requiredCompactionInput: String = "95", // Default to 95%
    // Calculator popup state
    val isCalculatorOpen: Boolean = false,
    // Selected borehole
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class ProctorViewModel @Inject constructor(
    private val proctorRepository: ProctorRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Receiving parameters from Navigation
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState: StateFlow<ProctorUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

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
                    parameters = it.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            boreholeNo = borehole?.boreholeName ?: "",
                            projectName = project?.projectName ?: "",
                            clientName = project?.clientName ?: "",
                            location = project?.location ?: ""
                        )
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        loadReport(reportId)
    }

    private fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = proctorRepository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update {
                    it.copy(
                        parameters = report.parameters,
                        points = report.result?.points ?: emptyList(),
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

    fun onParamsChange(newParams: ProctorTestParameters) {
        _uiState.update { it.copy(parameters = newParams) }
        if (_uiState.value.result != null) calculateProctor()
    }

    fun onTestTypeChange(testType: ProctorTestType) {
        _uiState.update { it.copy(parameters = it.parameters.copy(testType = testType)) }
    }

    fun onWetSoilMoldChange(input: String) {
        _uiState.update { it.copy(currentWetSoilMold = input) }
    }

    fun onMoistureChange(input: String) {
        _uiState.update { it.copy(currentMoisture = input) }
    }

    fun onFieldMoistureChange(input: String) {
        _uiState.update { it.copy(fieldMoistureInput = input) }
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, input, currentState.requiredCompactionInput)
    }

    fun onRequiredCompactionChange(input: String) {
        _uiState.update { it.copy(requiredCompactionInput = input) }
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, currentState.fieldMoistureInput, input)
    }

    fun showMoistureCalculator(show: Boolean) {
        _uiState.update { it.copy(isCalculatorOpen = show) }
    }

    fun addPoint() {
        val state = _uiState.value
        val moldWeight = state.parameters.moldWeight.toDoubleOrNull()
        val moldVolume = state.parameters.moldVolume.toDoubleOrNull()
        val wetSoilMold = state.currentWetSoilMold.toDoubleOrNull()
        val moisture = state.currentMoisture.toDoubleOrNull()

        if (moldWeight == null || moldVolume == null || moldVolume == 0.0 || wetSoilMold == null || moisture == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }
        val wetSoil = wetSoilMold - moldWeight
        if (wetSoil <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val wetDensity = wetSoil / moldVolume
        val dryDensity = wetDensity / (1 + moisture / 100.0)
        val newPoint = ProctorDataPoint(moistureContent = moisture, wetDensity = wetDensity, dryDensity = dryDensity)
        _uiState.update {
            it.copy(
                points = (it.points + newPoint).sortedBy { p -> p.moistureContent },
                currentWetSoilMold = "",
                currentMoisture = "",
                result = null
            )
        }
    }

    fun removePoint(point: ProctorDataPoint) {
        _uiState.update {
            it.copy(points = it.points - point, result = null)
        }
    }

    fun calculateProctor() {
        val state = _uiState.value
        if (state.points.size < 3) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_three_points_proctor) }
            return
        }
        val result = ProctorCalculator.calculate(state.points, state.parameters)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
            return
        }
        _uiState.update { it.copy(result = result) }
        updateFieldSimulation(result, state.fieldMoistureInput, state.requiredCompactionInput)
    }

    private fun updateFieldSimulation(result: ProctorResult?, fieldMc: String, reqComp: String) {
        if (result == null) return
        val mc = fieldMc.toDoubleOrNull()
        val req = reqComp.toDoubleOrNull()
        val achievableDensity = mc?.let { ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it) }?.toFloat()
        val compactionBand = req?.let {
            val targetDensity = (result.maxDryDensity * (it / 100.0)).toFloat()
            ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, targetDensity)
        }
        _uiState.update {
            it.copy(result = it.result?.copy(achievableDryDensity = achievableDensity, compactionBand = compactionBand))
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = ProctorExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    parameters = example.parameters.copy(testInfo = it.parameters.testInfo.copy(sampleDescription = "Example Data Loaded")),
                    points = example.points,
                    result = null,
                    currentWetSoilMold = "",
                    currentMoisture = ""
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        if (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_borehole_link_required) }
            return
        }
        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = ProctorReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    parameters = state.parameters,
                    result = state.result
                )
                proctorRepository.saveReport(report)
                val summaryText = "MDD: ${String.format(Locale.US, "%.3f", state.result.maxDryDensity)} g/cm³, OMC: ${String.format(Locale.US, "%.1f", state.result.optimumMoistureContent)}%"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.PROCTOR_TEST.name,
                    sampleNo = report.parameters.testInfo.sampleNo,
                    testDate = report.parameters.testInfo.testDate,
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
                val result = state.result ?: throw Exception("No results to export.")
                
                val fullReport = ProctorReport(
                    id = state.currentReportId ?: "N/A",
                    boreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId,
                    parameters = state.parameters,
                    result = result
                )

                val borehole = state.selectedBorehole ?: projectRepository.getBoreholeById(fullReport.boreholeId)
                val project = borehole?.let { projectRepository.getProjectById(it.projectId) }

                val finalBorehole = borehole ?: Borehole(boreholeName = state.parameters.testInfo.boreholeNo, boreholeId = UUID.randomUUID(), projectId = UUID.randomUUID(), depth = null, latitude = null, longitude = null)
                val finalProject = project ?: Project(projectName = "N/A", clientName = "N/A", location = null)

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Proctor_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateProctorReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = fullReport,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Proctor_Report_${state.parameters.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save PDF to Downloads.") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "An unknown error occurred during PDF export.") }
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
                FileInputStream(tempFile).use { inputStream -> inputStream.copyTo(outputStream) }
            }
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(borehole.projectId)
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    parameters = it.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            boreholeNo = borehole.boreholeName,
                            projectName = project?.projectName ?: it.parameters.testInfo.projectName,
                            clientName = project?.clientName ?: it.parameters.testInfo.clientName,
                            location = project?.location ?: it.parameters.testInfo.location
                        )
                    )
                )
            }
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                parameters = it.parameters.copy(testInfo = it.parameters.testInfo.copy(boreholeNo = ""))
            )
        }
    }
}