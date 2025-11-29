package com.example.soillab.proctor

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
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
    val report: ProctorReport = ProctorReport(),
    val points: List<ProctorDataPoint> = emptyList(), 
    val isLoading: Boolean = false,
    val currentWetSoilMold: String = "",
    val currentMoisture: String = "",
    val fieldMoistureInput: String = "",
    val requiredCompactionInput: String = "95",
    val isCalculatorOpen: Boolean = false
)

@HiltViewModel
class ProctorViewModel @Inject constructor(
    private val proctorRepository: ProctorRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ProctorReport, ProctorUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState: StateFlow<ProctorUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = ProctorReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            parameters = ProctorTestParameters(testInfo = newInfo)
                        ),
                        isLoading = false
                    )
                }
            } else {
                proctorRepository.getReportById(reportId)?.let { report ->
                    _uiState.update {
                        it.copy(
                            report = report,
                            points = report.result?.points ?: emptyList(),
                            isLoading = false
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onParamsChange(newParams: ProctorTestParameters) {
        _uiState.update { it.copy(report = it.report.copy(parameters = newParams)) }
        if (_uiState.value.report.result != null) calculateProctor()
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { state ->
            val updatedParams = state.report.parameters.copy(testInfo = newInfo)
            state.copy(report = state.report.copy(parameters = updatedParams))
        }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    parameters = it.report.parameters.copy(
                        testInfo = it.report.parameters.testInfo.copy(
                            boreholeId = borehole.boreholeId.toString(),
                            boreholeNo = borehole.boreholeName,
                            projectName = project.projectName,
                            clientName = project.clientName ?: "",
                            location = project.location ?: ""
                        )
                    )
                )
            )
        }
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    parameters = it.report.parameters.copy(
                        testInfo = it.report.parameters.testInfo.copy(
                            boreholeId = borehole.boreholeId.toString(),
                            boreholeNo = borehole.boreholeName
                        )
                    )
                )
            )
        }
    }

    fun showMoistureCalculator(show: Boolean) {
        _uiState.update { it.copy(isCalculatorOpen = show) }
    }

    fun onWetSoilMoldChange(input: String) = _uiState.update { it.copy(currentWetSoilMold = input) }
    fun onMoistureChange(input: String) = _uiState.update { it.copy(currentMoisture = input) }
    fun onFieldMoistureChange(input: String) {
        _uiState.update { it.copy(fieldMoistureInput = input) }
        updateFieldSimulation()
    }
    fun onRequiredCompactionChange(input: String) {
        _uiState.update { it.copy(requiredCompactionInput = input) }
        updateFieldSimulation()
    }

    fun addPoint() {
        val state = _uiState.value
        val params = state.report.parameters
        val moldWeight = params.moldWeight.toDoubleOrNull()
        val moldVolume = params.moldVolume.toDoubleOrNull()
        val wetSoilMold = state.currentWetSoilMold.toDoubleOrNull()
        val moisture = state.currentMoisture.toDoubleOrNull()

        if (moldWeight == null || moldVolume == null || moldVolume == 0.0 || wetSoilMold == null || moisture == null || (wetSoilMold - moldWeight) <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val wetSoil = wetSoilMold - moldWeight
        val wetDensity = wetSoil / moldVolume
        val dryDensity = wetDensity / (1 + moisture / 100.0)
        val newPoint = ProctorDataPoint(moisture, wetDensity, dryDensity)

        _uiState.update {
            it.copy(
                points = (it.points + newPoint).sortedBy(ProctorDataPoint::moistureContent),
                currentWetSoilMold = "",
                currentMoisture = "",
                report = it.report.copy(result = null) 
            )
        }
    }

    fun removePoint(point: ProctorDataPoint) {
        _uiState.update {
            it.copy(
                points = it.points - point,
                report = it.report.copy(result = null) 
            )
        }
    }
    //endregion

    fun calculateProctor() {
        val state = _uiState.value
        if (state.points.size < 3) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_three_points_proctor) }
            return
        }
        val result = ProctorCalculator.calculate(state.points, state.report.parameters)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
            return
        }
        _uiState.update { it.copy(report = it.report.copy(result = result)) }
        updateFieldSimulation()
    }

    private fun updateFieldSimulation() {
        val state = _uiState.value
        val result = state.report.result ?: return
        val mc = state.fieldMoistureInput.toDoubleOrNull()
        val req = state.requiredCompactionInput.toDoubleOrNull()

        val achievableDensity = mc?.let { ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it) }?.toFloat()
        val compactionBand = req?.let {
            val targetDensity = (result.maxDryDensity * (it / 100.0)).toFloat()
            ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, targetDensity)
        }
        _uiState.update {
            it.copy(report = it.report.copy(
                result = result.copy(
                    achievableDryDensity = achievableDensity,
                    compactionBand = compactionBand
                )
            ))
        }
    }

    override fun createSummary(report: ProctorReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without result")
        val summaryText = "MDD: ${String.format(Locale.US, "%.3f", result.maxDryDensity)} g/cm³, OMC: ${String.format(Locale.US, "%.1f", result.optimumMoistureContent)}%"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.PROCTOR_TEST.name,
            sampleNo = report.parameters.testInfo.sampleNo,
            testDate = report.parameters.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.report.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        val reportToSave = state.report.copy(result = state.report.result?.copy(points = state.points))
        executeSave(reportToSave) {
            proctorRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val sampleParams = ProctorTestParameters(
                testInfo = createNewTestInfo().copy(sampleNo = "PROC-SAMPLE", testedBy = "Auto-Generator"),
                moldWeight = "2100",
                moldVolume = "944"
            )
            val samplePoints = listOf(
                ProctorDataPoint(8.0, 1.98, 1.83),
                ProctorDataPoint(10.0, 2.12, 1.93),
                ProctorDataPoint(12.0, 2.20, 1.96),
                ProctorDataPoint(14.0, 2.15, 1.89),
                ProctorDataPoint(16.0, 2.08, 1.79)
            )
            val result = ProctorCalculator.calculate(samplePoints, sampleParams)
            val report = ProctorReport(
                id = UUID.randomUUID().toString(),
                boreholeId = if (boreholeId == "new") null else boreholeId,
                parameters = sampleParams,
                result = result?.copy(points = samplePoints)
            )
            executeSave(report) {
                proctorRepository.saveReport(it)
                _uiState.update { state -> state.copy(report = it, points = it.result?.points ?: emptyList()) }
                _userMessage.emit(R.string.success_report_saved)
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val report = state.report
                if (report.result == null) {
                    throw IllegalStateException(context.getString(R.string.error_fill_info_and_compute))
                }

                val borehole = report.boreholeId?.let { projectDao.getBoreholeById(it) }
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.parameters.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = finalBorehole.projectId,
                    projectName = report.parameters.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.parameters.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.parameters.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Proctor_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateProctorReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Proctor_Report_${report.parameters.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to Downloads") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Export Failed") }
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
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
