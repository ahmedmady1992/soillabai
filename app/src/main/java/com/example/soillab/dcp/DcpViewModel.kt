package com.example.soillab.dcp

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
import com.example.soillab.dcp.repo.DcpRepository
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
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class DcpUiState(
    val testInfo: TestInfo = TestInfo(),
    val readings: List<DcpReadingPoint> = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0")),
    val result: DcpResult? = null,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class DcpViewModel @Inject constructor(
    private val dcpRepository: DcpRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(DcpUiState())
    val uiState: StateFlow<DcpUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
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

    fun loadReport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            dcpRepository.getReportById(id)?.let { report ->
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        readings = report.readings,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false,
                        isCalculated = report.result != null
                    )
                }
            } ?: run {
                _userMessage.emit(context.getString(R.string.error_loading_report))
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun addReading() {
        _uiState.update { it.copy(readings = it.readings + DcpReadingPoint(), isCalculated = false) }
    }

    fun removeReading(index: Int) {
        if (index > 0 && index < _uiState.value.readings.size) { 
            _uiState.update { it.copy(readings = it.readings.toMutableList().apply { removeAt(index) }, isCalculated = false) }
        }
    }
    
    fun updateReading(index: Int, cumBlows: String, cumPenetration: String) {
        if (index >= 0 && index < _uiState.value.readings.size) {
            _uiState.update { state ->
                val newList = state.readings.toMutableList()
                newList[index] = newList[index].copy(cumulativeBlows = cumBlows, cumulativePenetration = cumPenetration)
                state.copy(readings = newList, isCalculated = false)
            }
        }
    }

    fun calculateResults() {
        viewModelScope.launch {
            val readings = _uiState.value.readings
            val layerResults = DcpCalculator.calculateDcpAndCbr(readings)
            if (layerResults.isEmpty()) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                return@launch
            }
            val totalDepth = layerResults.lastOrNull()?.depthEnd ?: 0.0
            val result = DcpResult(layers = layerResults, totalDepth = totalDepth)
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (!state.isCalculated || state.result == null) {
                _userMessage.emit(context.getString(R.string.error_fill_info_and_compute))
                return@launch
            }
            if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                _userMessage.emit(context.getString(R.string.error_borehole_link_required))
                _onRequestBoreholeLink.emit(Unit)
                return@launch
            }
            
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = DcpReport(state.currentReportId ?: UUID.randomUUID().toString(), state.selectedBorehole?.boreholeId?.toString() ?: boreholeId, state.testInfo, state.readings, state.result)
                dcpRepository.saveReport(report)
                
                val avgCbr = state.result.layers.map { it.estimatedCbr }.average()
                val summaryText = "Avg CBR: ${String.format(Locale.US, "%.1f", avgCbr)}%, Depth: ${String.format(Locale.US, "%.0f", state.result.totalDepth)}mm"
                val summary = ReportSummary(report.id, report.boreholeId, AppScreen.DCP.name, report.testInfo.sampleNo, report.testInfo.testDate, summaryText)
                reportDao.insertReportSummary(summary)
                
                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit(context.getString(R.string.error_saving_report) + ": ${e.message}")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
    
     fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val result = state.result ?: throw IllegalStateException("Result not calculated yet")
                
                val borehole = state.selectedBorehole ?: if(boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
                val finalBorehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, projectId = UUID.fromString("00000000-0000-0000-0000-000000000000"), depth = 0.0, latitude = 0.0, longitude = 0.0) 
                val fetchedProject = borehole?.let { projectRepository.getProjectById(it.projectId) }
                val finalProject = fetchedProject ?: Project(projectName = "General Project", clientName = "Client", location = null)
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                
                val tempFile = File(context.cacheDir, "DCP_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateDcpReport(finalProject, finalBorehole, state.testInfo, state.readings, result, profile, tempFile)
                
                saveFileToPublicDownloads(tempFile, "DCP_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")?.let {
                    launch(Dispatchers.Main) { onComplete(it) }
                } ?: launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }

            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.localizedMessage ?: context.getString(R.string.export_failed_generic)) }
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
            context.contentResolver.openOutputStream(it)?.use { output -> FileInputStream(tempFile).use { input -> input.copyTo(output) } }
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
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}