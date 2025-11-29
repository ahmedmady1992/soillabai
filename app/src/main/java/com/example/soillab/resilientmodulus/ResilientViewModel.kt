package com.example.soillab.resilientmodulus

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
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.resilientmodulus.repo.ResilientModulusRepository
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

data class ResilientModulusUiState(
    val testInfo: TestInfo = TestInfo(),
    val sampleHeight: String = "",
    val sampleDiameter: String = "",
    val testType: ModulusTestType = ModulusTestType.SUBGRADE,
    val sequences: List<ModulusTestPoint> = emptyList(),
    val result: ResilientModulusResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class ResilientViewModel @Inject constructor(
    private val repository: ResilientModulusRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(ResilientModulusUiState())
    val uiState: StateFlow<ResilientModulusUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        _uiState.update { it.copy(sequences = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE)) }

        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.boreholeName ?: ""),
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
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        sequences = report.data,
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
        val updatedInfo = if (_uiState.value.selectedBorehole != null) {
            newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)
        } else newInfo
        _uiState.update { it.copy(testInfo = updatedInfo) }
    }

    fun onDimsChange(sampleHeight: String, sampleDiameter: String) {
        _uiState.update { it.copy(sampleHeight = sampleHeight, sampleDiameter = sampleDiameter) }
    }

    fun onTestTypeChange(type: ModulusTestType) {
        val newSequences = ResilientModulusExampleDataGenerator.getStandardSequences(type)
        _uiState.update { it.copy(testType = type, sequences = newSequences) }
    }

    fun onSequenceUpdate(index: Int, deformation: String) {
        val currentSequences = _uiState.value.sequences.toMutableList()
        if (index in currentSequences.indices) {
            currentSequences[index] = currentSequences[index].copy(resilientDeformation_mm = deformation)
            _uiState.update { it.copy(sequences = currentSequences, result = null) }
        }
    }

    fun calculate() {
        val state = _uiState.value
        val h = state.sampleHeight.toDoubleOrNull() ?: 0.0
        val d = state.sampleDiameter.toDoubleOrNull() ?: 0.0

        val result = ResilientModulusCalculator.calculate(state.sequences, h, d)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null) }
        } else {
            _uiState.update { it.copy(result = result) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = ResilientModulusReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.sequences,
                    result = state.result
                )
                repository.saveReport(report)

                val summaryText = "Mr: ${String.format(Locale.US, "K1=%.0f, K2=%.2f", state.result.k1, state.result.k2)}"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.RESILIENT_MODULUS.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("MrVM", "Error saving", e)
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
                
                val report = ResilientModulusReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.sequences,
                    result = state.result
                )
                val project = projectRepository.getProjectById(state.selectedBorehole.projectId)
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Mr_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateResilientModulusReport(
                    project = project ?: Project(projectName="N/A", clientName="N/A", location="N/A"),
                    borehole = state.selectedBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Resilient_Modulus_Report_${state.testInfo.sampleNo}.pdf")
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
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Subgrade Soil"),
                    sampleHeight = "150.0",
                    sampleDiameter = "70.0",
                    sequences = ResilientModulusExampleDataGenerator.generate(ModulusTestType.SUBGRADE)
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}
