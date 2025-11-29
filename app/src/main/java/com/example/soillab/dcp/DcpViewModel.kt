package com.example.soillab.dcp

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.ProjectDao

import com.example.soillab.data.*
import com.example.soillab.dcp.repo.DcpRepository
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

// --- Updated UI State ---
data class DcpUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val readings: List<DcpReading> = listOf(DcpReading(readingNumber = 1, cumulativeBlows = "0", cumulativePenetration = "0")),
    val result: DcpResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class DcpViewModel @Inject constructor(
    private val dcpRepository: DcpRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<DcpTest, DcpUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(DcpUiState())
    val uiState: StateFlow<DcpUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        readings = listOf(DcpReading(readingNumber = 1, cumulativeBlows = "0", cumulativePenetration = "0")),
                        isLoading = false
                    )
                }
            } else {
                dcpRepository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun addReading() {
        _uiState.update { state ->
            val newReadingNumber = (state.readings.mapNotNull { it.readingNumber }.maxOfOrNull { it } ?: 0) + 1
            state.copy(readings = state.readings + DcpReading(readingNumber = newReadingNumber), result = null, isCalculated = false)
        }
    }

    fun removeReading(id: String) {
        // Don't remove the first reading (base point)
        if (_uiState.value.readings.size > 1 && _uiState.value.readings.first().id != id) {
            _uiState.update { state ->
                val newList = state.readings.filterNot { it.id == id }
                state.copy(readings = newList, result = null, isCalculated = false)
            }
        }
    }

    fun updateReading(id: String, cumBlows: String, cumPenetration: String) {
        _uiState.update { state ->
            val newList = state.readings.map { r ->
                if (r.id == id) r.copy(cumulativeBlows = cumBlows, cumulativePenetration = cumPenetration) else r
            }
            state.copy(readings = newList, result = null, isCalculated = false)
        }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = "", // New borehole won't have project info instantly, or it's implicitly part of current project
                    clientName = "",
                    location = ""
                )
            )
        }
    }
    //endregion

    fun calculateResults() {
        viewModelScope.launch {
            val state = _uiState.value
            // Map UI readings to Logic readings (expected DcpReadingPoint)
            val logicReadings = state.readings.map { 
                DcpReadingPoint(readingNumber = it.readingNumber, cumulativeBlows = it.cumulativeBlows, cumulativePenetration = it.cumulativePenetration)
            }
            
            val layerResults = DcpCalculator.calculateDcpAndCbr(logicReadings)
            if (layerResults.isEmpty()) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
                return@launch
            }
            val totalDepth = layerResults.lastOrNull()?.depthEnd ?: 0.0
            
            // Map Logic result to Entity result
            val mappedResult = DcpResult(
                testId = state.testId,
                layers = layerResults.map { 
                    com.example.soillab.dcp.DcpLayerResult(
                        depthStart = it.depthStart,
                        depthEnd = it.depthEnd,
                        avgDcpIndex = it.avgDcpIndex,
                        estimatedCbr = it.estimatedCbr
                    )
                },
                totalDepth = totalDepth
            )
            
            _uiState.update { it.copy(result = mappedResult, isCalculated = true) }
        }
    }

    override fun createSummary(test: DcpTest): ReportSummary {
        val result = _uiState.value.result
        val avgCbr = result?.layers?.map { it.estimatedCbr }?.average() ?: 0.0
        val summaryText = if (result != null) {
            "Avg CBR: ${String.format(Locale.US, "%.1f", avgCbr)}%, Depth: ${String.format(Locale.US, "%.0f", result.totalDepth)}mm"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.DCP.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_select_borehole)) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)
        val readingEntities = state.readings.toEntities(state.testId)
        val resultEntity = state.result!!.copy(testId = state.testId)

        viewModelScope.launch {
            dcpRepository.saveTest(testEntity, readingEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun loadExampleData() {
        // Create realistic DCP data: Layer 1 (Weak) -> Layer 2 (Strong)
        val exampleReadings = listOf(
            DcpReading(readingNumber = 1, cumulativeBlows = "0", cumulativePenetration = "0"),
            DcpReading(readingNumber = 2, cumulativeBlows = "3", cumulativePenetration = "75"),  // 25 mm/blow
            DcpReading(readingNumber = 3, cumulativeBlows = "6", cumulativePenetration = "150"), // 25 mm/blow (Layer 1 end)
            DcpReading(readingNumber = 4, cumulativeBlows = "16", cumulativePenetration = "200"),// 5 mm/blow
            DcpReading(readingNumber = 5, cumulativeBlows = "36", cumulativePenetration = "300"),// 5 mm/blow
            DcpReading(readingNumber = 6, cumulativeBlows = "56", cumulativePenetration = "400") // 5 mm/blow (Layer 2 end)
        )

        _uiState.update {
            it.copy(
                readings = exampleReadings,
                testInfo = it.testInfo.copy(
                    sampleNo = "DCP-001",
                    sampleDescription = "Natural Subgrade",
                    depth = "0.0m - 0.4m"
                ),
                result = null,
                isCalculated = false
            )
        }
        calculateResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val readingsPoints = state.readings.map { 
                    DcpReadingPoint(readingNumber = it.readingNumber, cumulativeBlows = it.cumulativeBlows, cumulativePenetration = it.cumulativePenetration)
                }

                val tempFile = File(context.cacheDir, "DCP_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateDcpReport(
                    project = project,
                    borehole = borehole,
                    testInfo = state.testInfo,
                    readings = readingsPoints,
                    result = state.result!!,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "DCP_Report_${state.testInfo.sampleNo}.pdf")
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
}
