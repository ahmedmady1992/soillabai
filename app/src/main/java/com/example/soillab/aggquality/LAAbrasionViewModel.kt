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
import com.example.soillab.project.Borehole
import com.example.soillab.project.ProjectDao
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
data class LAAbrasionUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var data: LAAbrasionData = LAAbrasionData(),
    var result: LAAbrasionResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class LAAbrasionViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context,
    override val projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<LaAbrasionTest, LAAbrasionUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(LAAbrasionUiState())
    val uiState: StateFlow<LAAbrasionUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            val initialBorehole = if (boreholeId.isNotEmpty() && boreholeId != "new") {
                 projectDao.getBoreholeById(boreholeId).firstOrNull()
             } else null
             
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        selectedBorehole = initialBorehole,
                        isLoading = false
                    )
                }
            } else {
                repository.getLaAbrasionTest(reportId)?.let { test ->
                    _uiState.update { test.toUiState() }
                    _uiState.update { state ->
                        val reportBorehole = state.boreholeId?.let { projectDao.getBoreholeById(it).firstOrNull() } ?: initialBorehole
                        state.copy(selectedBorehole = reportBorehole, isCalculated = test.result != null)
                    }
                } ?: _uiState.update { it.copy(isLoading = false, selectedBorehole = initialBorehole) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onDataChange(newData: LAAbrasionData) { _uiState.update { it.copy(data = newData, result = null, isCalculated = false) } }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }

    fun onBoreholeSelected(borehole: Borehole) {
         _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.boreholeName,
                    boreholeId = borehole.boreholeId.toString()
                )
            )
        }
    }
    
    fun loadExampleData() {
        val exampleData = LAAbrasionData(grading = context.getString(R.string.example_grading_b), initialWeight = context.getString(R.string.example_initial_weight), finalWeight = context.getString(R.string.example_final_weight), specLimit = context.getString(R.string.example_spec_limit))
        _uiState.update { it.copy(data = exampleData, result = null, isCalculated = false) }
        calculate()
    }
    //endregion

    fun calculate() {
        val state = _uiState.value
        val result = AggregateQualityCalculator.calculateLAAbrasion(state.data)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null, isCalculated = false) }
        } else {
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    override fun createSummary(report: LaAbrasionTest): ReportSummary {
        val result = report.result ?: throw IllegalStateException(context.getString(R.string.error_summary_no_result))
        val summaryText = context.getString(R.string.la_abrasion_summary_loss, String.format(Locale.US, "%.1f", result.percentLoss), report.data.grading)
        
        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.LA_ABRASION_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val bhId = state.boreholeId
        
        if (bhId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = state.toEntity(state.testId, bhId)

        viewModelScope.launch {
            repository.saveLaAbrasionTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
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

                val testEntity = state.toEntity(state.testId, bhId)
                
                val tempFile = File(context.cacheDir, context.getString(R.string.la_abrasion_report_temp_filename, System.currentTimeMillis()))
                
                pdfEngine.generateLAAbrasionReport(
                    project = project,
                    borehole = borehole,
                    report = testEntity.toCore(),
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, context.getString(R.string.la_abrasion_report_public_filename, state.testInfo.sampleNo))
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_pdf)) }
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