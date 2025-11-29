package com.example.soillab.aggquality

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggquality.repo.AggQualityRepository
import com.example.soillab.data.*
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
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class SoundnessScreenUiState(
    val report: SoundnessReport = SoundnessReport(data = SoundnessData(fractions = SoundnessData.standardFractions())),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class SoundnessViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SoundnessReport, SoundnessScreenUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SoundnessScreenUiState())
    val uiState: StateFlow<SoundnessScreenUiState> = _uiState.asStateFlow()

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
                        report = SoundnessReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo,
                            data = SoundnessData(fractions = SoundnessData.standardFractions())
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getSoundnessReport(reportId)?.let { report ->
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

    fun onSolutionTypeChange(type: SoundnessSolutionType) {
        _uiState.update { it.copy(report = it.report.copy(data = it.report.data.copy(solutionType = type), result = null), isCalculated = false) }
    }

    fun onSpecLimitChange(limit: String) {
        _uiState.update { it.copy(report = it.report.copy(data = it.report.data.copy(specLimit = limit), result = null), isCalculated = false) }
    }

    fun onFractionWeightChange(index: Int, initial: String, final: String) {
        _uiState.update { state ->
            val updatedFractions = state.report.data.fractions.toMutableList().apply {
                if (index in indices) {
                    this[index] = this[index].copy(initialWeight = initial, finalWeight = final)
                }
            }
            state.copy(report = state.report.copy(data = state.report.data.copy(fractions = updatedFractions), result = null), isCalculated = false)
        }
    }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val report = _uiState.value.report
            val result = AggregateQualityCalculator.calculateSoundness(report.data)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            } else {
                _uiState.update { it.copy(report = it.report.copy(result = result), isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: SoundnessReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "Avg Loss: ${String.format(Locale.US, "%.1f", result.weightedAverageLoss)}% (${report.data.solutionType.name})"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.SOUNDNESS_TEST.name,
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
            repository.saveSoundnessReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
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
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { context.getString(R.string.not_available_abbr) },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = finalBorehole.projectId,
                    projectName = report.testInfo.projectName.ifEmpty { context.getString(R.string.app_name) },
                    clientName = report.testInfo.clientName.ifEmpty { context.getString(R.string.client_name) },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Soundness_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateSoundnessReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Soundness_Report_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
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
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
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
