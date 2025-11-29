package com.example.soillab.aggquality

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggquality.repo.AggregateQualityRepository
import com.example.soillab.data.*
import com.example.soillab.project.ProjectDao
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
import kotlin.math.ceil

data class SandEquivalentUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    var specLimit: String = "75",
    val readings: List<SandEquivalentReading> = listOf(SandEquivalentReading(id = 1)),
    val result: SandEquivalentResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class SandEquivalentViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    override val projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SandEquivalentTest, SandEquivalentUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SandEquivalentUiState())
    val uiState: StateFlow<SandEquivalentUiState> = _uiState.asStateFlow()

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
                        isLoading = false
                    )
                }
            } else {
                repository.getSandEquivalentTest(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                    _uiState.update { it.copy(isCalculated = testDetails.test.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onSpecLimitChange(value: String) = _uiState.update { it.copy(specLimit = value, result = null, isCalculated = false) }

    fun addReading() {
        _uiState.update { state ->
            if (state.readings.size < 3) {
                val nextId = (state.readings.maxOfOrNull { it.id } ?: 0) + 1
                state.copy(readings = state.readings + SandEquivalentReading(id = nextId), result = null, isCalculated = false)
            } else state
        }
    }

    fun removeReading(id: Int) {
        if (_uiState.value.readings.size > 1) {
            _uiState.update { state ->
                state.copy(readings = state.readings.filterNot { it.id == id }, result = null, isCalculated = false)
            }
        }
    }

    fun onReadingChange(id: Int, clay: String, sand: String) {
        _uiState.update { state ->
            val updatedReadings = state.readings.map {
                if (it.id == id) it.copy(clayReading = clay, sandReading = sand) else it
            }
            state.copy(readings = updatedReadings, result = null, isCalculated = false)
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

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            val logicData = com.example.soillab.aggquality.SandEquivalentData(
                readings = state.readings.map { 
                    com.example.soillab.aggquality.SandEquivalentReading(id = it.id, clayReading = it.clayReading, sandReading = it.sandReading)
                },
                specLimit = state.specLimit
            )
            
            val result = AggregateQualityCalculator.calculateSandEquivalent(logicData)
            if (result == null) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
            } else {
                val mappedResult = SandEquivalentResult(averageResult = result.averageResult)
                _uiState.update { it.copy(result = mappedResult, isCalculated = true) }
            }
        }
    }

    fun loadExampleData() {
        val exampleReadings = listOf(
            SandEquivalentReading(id = 1, clayReading = "11.2", sandReading = "8.4"),
            SandEquivalentReading(id = 2, clayReading = "11.4", sandReading = "8.6")
        )
        _uiState.update { 
            it.copy(
                readings = exampleReadings,
                specLimit = "75",
                testInfo = it.testInfo.copy(
                    sampleNo = "SE-Ex-001",
                    sampleDescription = "Clean Sand",
                    depth = "2.0m"
                )
            ) 
        }
        calculate()
    }

    override fun createSummary(test: SandEquivalentTest): ReportSummary {
        val result = _uiState.value.result
        val reportedValue = if (result != null) ceil(result.averageResult).toInt() else 0
        val summaryText = if (result != null) "SE Value: $reportedValue%" else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.SAND_EQUIVALENT_TEST.name,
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
        val readingEntities = state.readings.toSandEqEntities(state.testId)

        viewModelScope.launch {
            repository.saveSandEquivalentTest(testEntity, readingEntities)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).firstOrNull() ?: throw Exception(context.getString(R.string.error_borehole_not_found))
                val project = projectDao.getProjectById(borehole.projectId).firstOrNull() ?: throw Exception(context.getString(R.string.error_project_not_found))
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val testWithDetails = SandEquivalentTestWithDetails(
                    test = state.toEntity(state.testId, bhId),
                    readings = state.readings.toSandEqEntities(state.testId)
                )

                val tempFile = File(context.cacheDir, "SandEquivalent_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSandEquivalentReport(project, borehole, testWithDetails, profile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, context.getString(R.string.file_sand_eq_report, state.testInfo.sampleNo))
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
            put(MediaStore.MediaColumns.MIME_TYPE, context.getString(R.string.mime_type_pdf))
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