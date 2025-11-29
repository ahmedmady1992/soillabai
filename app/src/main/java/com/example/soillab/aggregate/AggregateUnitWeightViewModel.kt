package com.example.soillab.aggregate

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregateUnitWeightRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.ProjectDao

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

// --- Updated UI State ---
data class AggregateUnitWeightUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var data: UnitWeightDataCore = UnitWeightDataCore(),
    var result: UnitWeightResultCore? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class AggregateUnitWeightViewModel @Inject constructor(
    private val repository: AggregateUnitWeightRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context,
    private val unitWeightProjectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<UnitWeightCore, AggregateUnitWeightUiState>(savedStateHandle, unitWeightProjectDao, reportDao) {

    private val _uiState = MutableStateFlow(AggregateUnitWeightUiState())
    val uiState: StateFlow<AggregateUnitWeightUiState> = _uiState.asStateFlow()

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
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                repository.getUnitWeightTest(reportId)?.let { test ->
                    _uiState.update { 
                        AggregateUnitWeightUiState(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            data = test.data,
                            result = test.result,
                            isCalculated = test.result != null
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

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

    fun onDataChange(newData: UnitWeightDataCore) {
        _uiState.update { it.copy(data = newData, result = null, isCalculated = false) }
    }
    
    fun loadExampleData() {
        val exampleData = UnitWeightDataCore(
            method = UnitWeightMethod.RODDING,
            weightMoldAndSample = "15.45",
            weightMold = "5.20",
            volumeMold = "0.007" // ~7 Liters
        )
        _uiState.update { it.copy(data = exampleData, result = null, isCalculated = false) }
        calculate()
    }
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            val result = UnitWeightCalculator.calculate(state.data)

            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null, isCalculated = false) }
            } else {
                _uiState.update { it.copy(result = result, isCalculated = true) }
            }
        }
    }

    override fun createSummary(report: UnitWeightCore): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "Unit Weight: ${String.format(Locale.US, "%.2f", result.unitWeight)} kg/m³"
        } else "No results"
        
        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.AGGREGATE_UNIT_WEIGHT.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val bId = state.boreholeId
        
        if (bId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = UnitWeightCore(
            testId = state.testId,
            boreholeId = bId,
            testInfo = state.testInfo,
            data = state.data,
            result = state.result
        )

        viewModelScope.launch {
            repository.saveUnitWeightTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = unitWeightProjectDao.getBoreholeById(bhId) ?: throw Exception("Borehole not found")
                val project = unitWeightProjectDao.getProjectById(borehole.projectId) ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val result = state.result ?: throw Exception(context.getString(R.string.error_fill_info_and_compute))
                
                val report = UnitWeightCore(
                    testId = state.testId,
                    boreholeId = bhId,
                    testInfo = state.testInfo,
                    data = state.data,
                    result = result
                )

                val tempFile = File(context.cacheDir, "UnitWeight_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateUnitWeightReport(project, borehole, report, profile, tempFile)

                val fileName = "UnitWeight_${state.testInfo.sampleNo}.pdf"
                val publicUri = saveFileToPublicDownloads(tempFile, fileName)

                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to Downloads") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Unknown Error") }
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
