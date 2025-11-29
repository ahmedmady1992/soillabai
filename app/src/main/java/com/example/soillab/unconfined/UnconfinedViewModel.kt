package com.example.soillab.unconfined

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.unconfined.repo.UnconfinedRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class UnconfinedUiState(
    val report: UnconfinedTestReport = UnconfinedTestReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class UnconfinedViewModel @Inject constructor(
    private val repository: UnconfinedRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<UnconfinedTestReport, UnconfinedUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(UnconfinedUiState())
    val uiState: StateFlow<UnconfinedUiState> = _uiState.asStateFlow()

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
                        report = UnconfinedTestReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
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

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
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

    fun onDataChange(newData: UnconfinedTestData) {
        _uiState.update { it.copy(report = it.report.copy(data = newData, result = null), isCalculated = false) }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = UnconfinedTestCalculator.calculate(report.data)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: UnconfinedTestReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Qu: ${String.format(Locale.US, "%.1f", result.unconfinedCompressiveStrength)} kPa"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.UNCONFINED_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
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

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val sampleData = UnconfinedTestData(
                sampleDiameter = "71.1",
                sampleHeight = "142.2",
                sampleMass = "1150",
                maxLoad = "450",
                axialDeformation = "5.2"
            )
            val result = UnconfinedTestCalculator.calculate(sampleData)
            val report = UnconfinedTestReport(
                id = UUID.randomUUID().toString(),
                boreholeId = boreholeId,
                testInfo = createNewTestInfo().copy(sampleNo = "UC-SAMPLE", testedBy = "Auto-Generator"),
                data = sampleData,
                result = result
            )
            executeSave(report) {
                repository.saveReport(it)
                _uiState.update { state -> state.copy(report = it, isCalculated = true) }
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

                val borehole = if (report.boreholeId.isNotBlank()) projectDao.getBoreholeById(report.boreholeId) else null
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID(),
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Unconfined_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateUnconfinedTestReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Unconfined_Report_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to downloads") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Export failed") }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                 if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
                }
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
