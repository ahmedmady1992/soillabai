package com.example.soillab.aggregate

import android.app.Application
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
import com.example.soillab.reports.settings.OrganizationProfile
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
data class AggregateSgUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    var data: AggregateSgData = AggregateSgData(),
    var result: AggregateSgResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

// Data class for PDF report
data class AggregateSgReport(
    val testInfo: TestInfo,
    val testType: AggregateSgTestType,
    val data: AggregateSgData,
    val result: AggregateSgResult
)


@HiltViewModel
class AggregateSgViewModel @Inject constructor(
    private val repository: AggregateUnitWeightRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AggregateSgTest, AggregateSgUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(AggregateSgUiState())
    val uiState: StateFlow<AggregateSgUiState> = _uiState.asStateFlow()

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
                repository.getAggregateSgTest(reportId)?.let { test ->
                    _uiState.update { test.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onTestTypeChange(type: AggregateSgTestType) {
        _uiState.update { it.copy(testType = type, result = null) }
        calculateSg()
    }

    fun onCoarseInputChanged(dry: String, ssd: String, sub: String) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(coarseDryMass = dry, coarseSsdMass = ssd, coarseSubmergedMass = sub), result = null)
        }
        calculateSg()
    }

    fun onFineInputChanged(dry: String, pycWater: String, pycSoilWater: String, ssd: String) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(fineDryMass = dry, pycnometerWaterMass = pycWater, pycnometerSampleWaterMass = pycSoilWater, fineSsdMass = ssd), result = null)
        }
        calculateSg()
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
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }
    //endregion

    fun calculateSg() {
        viewModelScope.launch {
            val state = _uiState.value
            val result = AggregateSgCalculator.calculate(state.data, state.testType)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    override fun createSummary(test: AggregateSgTest): ReportSummary {
        val result = test.result
        val summaryText = if (result != null) "Bulk SG: ${String.format(Locale.US, "%.3f", result.bulkDryGs)}" else "No results"

        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.AGGREGATE_SG.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val currentBoreholeId = state.boreholeId
        val currentResult = state.result
        
        if (currentBoreholeId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }
        
        if (currentResult == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
             return
        }

        val testEntity = state.toEntity(state.testId, currentBoreholeId)

        viewModelScope.launch {
            repository.saveAggregateSgTest(testEntity)

            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)

            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        val exampleData = if (_uiState.value.testType == AggregateSgTestType.COARSE) {
            AggregateSgData(coarseDryMass = "5000.0", coarseSsdMass = "5050.0", coarseSubmergedMass = "3150.0")
        } else {
            AggregateSgData(fineDryMass = "500.0", pycnometerWaterMass = "650.0", pycnometerSampleWaterMass = "965.0", fineSsdMass = "505.0")
        }
        _uiState.update { it.copy(data = exampleData) }
        calculateSg()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId) ?: throw Exception(context.getString(R.string.error_borehole_not_found))
                val project = projectDao.getProjectById(borehole.projectId) ?: throw Exception(context.getString(R.string.error_project_not_found))
                val profile = profileDao.getProfile() ?: OrganizationProfile()

                val report = AggregateSgReport(
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.data,
                    result = state.result!!
                )

                val tempFile = File(context.cacheDir, "Aggregate_SG_Report_${System.currentTimeMillis()}.pdf")

                // Assuming pdfEngine has a method for Aggregate SG report
                // This method will need to be implemented in PdfReportEngine.
                pdfEngine.generateAggregateSgReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, context.getString(R.string.file_agg_sg_report, state.testInfo.sampleNo))
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown_occurred)) }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + context.getString(R.string.soil_lab_directory))
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
