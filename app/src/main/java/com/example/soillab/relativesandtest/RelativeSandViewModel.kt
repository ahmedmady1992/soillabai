package com.example.soillab.relativesandtest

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
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.relativesandtest.repo.RelativeDensityRepository
import com.example.soillab.reports.BaseReportViewModel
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

data class RelativeSandUiState(
    val report: RelativeDensityReport = RelativeDensityReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class RelativeSandViewModel @Inject constructor(
    private val repository: RelativeDensityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao, // For BaseReportViewModel
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<RelativeDensityReport, RelativeSandUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(RelativeSandUiState())
    val uiState: StateFlow<RelativeSandUiState> = _uiState.asStateFlow()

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
                        report = RelativeDensityReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getReportById(reportId)?.let { report ->
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onDataChange(newData: RelativeDensityData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName,
                        projectName = project.projectName,
                        clientName = project.clientName ?: "",
                        location = project.location ?: ""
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
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName
                    )
                )
            )
        }
    }

    fun calculate() {
        val data = _uiState.value.report.data
        
        val WwContainer = data.wetSoilContainer.toDoubleOrNull()
        val WContainer = data.containerWeight.toDoubleOrNull()
        val Wdry = data.drySoilWeight.toDoubleOrNull()
        val vol = data.volume.toDoubleOrNull()
        val gammaMax = data.maxDensity.toDoubleOrNull()
        val gammaMin = data.minDensity.toDoubleOrNull()
        val reqCompaction = data.requiredCompaction.toDoubleOrNull() ?: 95.0

        if (WwContainer == null || WContainer == null || Wdry == null || vol == null || gammaMax == null || gammaMin == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }
        if (vol <= 0 || Wdry <= 0 || gammaMax <= gammaMin) {
             viewModelScope.launch { _userMessage.emit(R.string.error_invalid_values) }
            return
        }


        val Wwet = WwContainer - WContainer
        val moistureContent = ((Wwet - Wdry) / Wdry) * 100
        val wetDensity = Wwet / vol
        val dryDensity = Wdry / vol // In-place dry density
        
        val relativeDensity = ((dryDensity - gammaMin) / (gammaMax - gammaMin)) * (gammaMax / dryDensity) * 100
        
        val isPass = relativeDensity >= reqCompaction

        val result = RelativeDensityResult(
            wetDensity = wetDensity,
            dryDensity = dryDensity,
            moistureContent = moistureContent,
            relativeDensity = relativeDensity,
            isPass = isPass
        )

        _uiState.update { 
            it.copy(
                report = it.report.copy(result = result),
                isCalculated = true
            ) 
        }
    }

    override fun createSummary(report: RelativeDensityReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Result is null")
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.RELATIVE_DENSITY.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = "Dr: ${String.format(Locale.US, "%.1f", result.relativeDensity)}%"
        )
    }

    fun saveReport() {
        val report = _uiState.value.report
        if (report.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        executeSave(report) {
            repository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val exampleData = RelativeDensityData(
                wetSoilContainer = "2250.5",
                containerWeight = "250.0",
                drySoilWeight = "1850.0",
                volume = "1000.0",
                maxDensity = "1.95",
                minDensity = "1.55",
                requiredCompaction = "95"
            )
            _uiState.update {
                it.copy(
                    report = it.report.copy(data = exampleData),
                    isCalculated = false
                )
            }
            _userMessage.emit(R.string.example_data_loaded)
        }
    }
    
    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
         viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val report = state.report
                if (state.report.result == null) {
                    throw IllegalStateException(context.getString(R.string.no_results_available_error))
                }

                val borehole = if (report.boreholeId != null) projectDao.getBoreholeById(report.boreholeId!!) else null
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, 
                    latitude = null, 
                    longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID(),
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Relative_Density_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateRelativeDensityReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Relative_Density_Report_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.export_failed_generic)) }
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
