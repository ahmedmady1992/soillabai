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
import com.example.soillab.project.Project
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

data class ParticleShapeUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    var data: ParticleShapeData = ParticleShapeData(),
    var result: ParticleShapeResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class ParticleShapeViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    override val projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ParticleShapeTest, ParticleShapeUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(ParticleShapeUiState())
    val uiState: StateFlow<ParticleShapeUiState> = _uiState.asStateFlow()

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
                repository.getParticleShapeTest(reportId)?.let { test ->
                    _uiState.update { test.toUiState() }
                    _uiState.update { it.copy(isCalculated = test.result != null) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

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

    fun onDataChange(newData: ParticleShapeData) {
        _uiState.update { it.copy(data = newData, result = null, isCalculated = false) }
    }

    fun calculate() {
        val state = _uiState.value
        val result = AggregateQualityCalculator.calculateParticleShape(state.data)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers)) }
            _uiState.update { it.copy(result = null, isCalculated = false) }
        } else {
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    fun loadExampleData() {
        val exampleData = ParticleShapeData(
            particleType = ParticleShapeType.FLAT_AND_ELONGATED,
            ratio = context.getString(R.string.example_ratio),
            initialWeight = context.getString(R.string.example_initial_weight_ps),
            weightExceedingRatio = context.getString(R.string.example_weight_exceeding_ratio),
            specLimit = context.getString(R.string.example_spec_limit_ps)
        )
        _uiState.update {
            it.copy(
                data = exampleData,
                testInfo = it.testInfo.copy(
                    sampleNo = context.getString(R.string.example_sample_no),
                    sampleDescription = context.getString(R.string.example_sample_description),
                    depth = context.getString(R.string.example_depth)
                )
            )
        }
        calculate()
    }

    override fun createSummary(test: ParticleShapeTest): ReportSummary {
        val result = test.result ?: throw IllegalStateException(context.getString(R.string.error_summary_no_result))
        val summaryText = context.getString(R.string.particle_shape_summary_text, test.data.particleType.name, String.format(Locale.US, "%.1f", result.percentExceedingRatio))
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.PARTICLE_SHAPE_TEST.name,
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

        viewModelScope.launch {
            repository.saveParticleShapeTest(testEntity)
            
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

                val testEntity = state.toEntity(state.testId, bhId)

                val tempFile = File(context.cacheDir, context.getString(R.string.particle_shape_report_temp_filename, System.currentTimeMillis()))
                pdfEngine.generateParticleShapeReport(project, borehole, testEntity, profile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, context.getString(R.string.particle_shape_report_public_filename, state.testInfo.sampleNo))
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