package com.example.soillab.directshear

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
import com.example.soillab.directshear.repo.DirectShearRepository
import com.example.soillab.project.Borehole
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
import java.util.*
import javax.inject.Inject

// --- Updated UI State ---
data class DirectShearUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    val sampleType: String = "Undisturbed",
    val sampleDiameter: String = "63.5",
    val sampleHeight: String = "25.4",
    val specimens: List<DirectShearSpecimen> = emptyList(), 
    val result: DirectShearResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

@HiltViewModel
class DirectShearViewModel @Inject constructor(
    private val repository: DirectShearRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<DirectShearTest, DirectShearUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(DirectShearUiState())
    val uiState: StateFlow<DirectShearUiState> = _uiState.asStateFlow()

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
                        specimens = listOf(
                            DirectShearSpecimen(id = 1),
                            DirectShearSpecimen(id = 2),
                            DirectShearSpecimen(id = 3)
                        ),
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChanged(newTestInfo: TestInfo) = _uiState.update { it.copy(testInfo = newTestInfo) }
    fun onSampleTypeChange(value: String) = _uiState.update { it.copy(sampleType = value) }
    fun onSampleDiameterChange(value: String) = _uiState.update { it.copy(sampleDiameter = value) }
    fun onSampleHeightChange(value: String) = _uiState.update { it.copy(sampleHeight = value) }

    fun onSpecimenChanged(id: Int, normalStress: String, peakShear: String, residualShear: String) {
        _uiState.update { state ->
            val updatedSpecimens = state.specimens.map { 
                if (it.id == id) it.copy(normalStress = normalStress, peakShearStress = peakShear, residualShearStress = residualShear) else it
            }
            state.copy(specimens = updatedSpecimens, result = null)
        }
    }

    fun addSpecimen() {
        _uiState.update { state ->
            val newId = (state.specimens.maxOfOrNull { it.id } ?: 0) + 1
            state.copy(specimens = state.specimens + DirectShearSpecimen(id = newId), result = null)
        }
    }

    fun removeSpecimen(id: Int) {
        if (_uiState.value.specimens.size > 1) {
            _uiState.update { state ->
                state.copy(specimens = state.specimens.filterNot { it.id == id }, result = null)
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_one_point) }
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
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }
    //endregion

    fun calculate() {
        val state = _uiState.value
        
        // Map UI state to logic data object
        val logicData = DirectShearData(
            sampleType = state.sampleType,
            sampleDiameter = state.sampleDiameter,
            sampleHeight = state.sampleHeight,
            specimens = state.specimens.map { 
                com.example.soillab.directshear.DirectShearSpecimenPoint(
                    specimenNumber = it.id,
                    normalStress = it.normalStress,
                    peakShearStress = it.peakShearStress,
                    residualShearStress = it.residualShearStress
                )
            }
        )
        
        val result = DirectShearCalculator.calculate(
            logicData, state.testId)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null) }
        } else {
            // Map Logic result to Entity result
            val mappedResult = DirectShearResult(
                testId = state.testId,
                peakFrictionAngle = result.peakFrictionAngle,
                peakCohesion = result.peakCohesion,
                residualFrictionAngle = result.residualFrictionAngle,
                residualCohesion = result.residualCohesion,
                peakRegressionPoints = result.peakRegressionPoints,
                residualRegressionPoints = result.residualRegressionPoints
            )
            _uiState.update { it.copy(result = mappedResult) }
        }
    }

    override fun createSummary(test: DirectShearTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "C: ${String.format(Locale.US, "%.1f", result.peakCohesion)} kPa, Phi: ${String.format(Locale.US, "%.1f", result.peakFrictionAngle)}°"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.DIRECT_SHEAR.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)
        val specimenEntities = state.specimens.toEntities(testId = state.testId)
        val resultEntity = state.result!!

        viewModelScope.launch {
            repository.saveTest(testEntity, specimenEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun loadExampleData() {
        val exampleSpecimens = listOf(
            DirectShearSpecimen(id = 1, normalStress = "50.0", peakShearStress = "42.5", residualShearStress = "38.0"),
            DirectShearSpecimen(id = 2, normalStress = "100.0", peakShearStress = "75.8", residualShearStress = "65.5"),
            DirectShearSpecimen(id = 3, normalStress = "200.0", peakShearStress = "142.3", residualShearStress = "120.0")
        )
        _uiState.update { 
            it.copy(
                specimens = exampleSpecimens,
                testInfo = it.testInfo.copy(
                    sampleNo = "DS-EXP-01",
                    sampleDescription = "Stiff Sandy Clay"
                )
            ) 
        }
        calculate()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: OrganizationProfile()

                val report = DirectShearReport(
                    testInfo = state.testInfo,
                    data = DirectShearData(
                        sampleType = state.sampleType,
                        sampleDiameter = state.sampleDiameter,
                        sampleHeight = state.sampleHeight,
                        specimens = state.specimens.map { 
                            com.example.soillab.directshear.DirectShearSpecimenPoint(
                                specimenNumber = it.id,
                                normalStress = it.normalStress,
                                peakShearStress = it.peakShearStress,
                                residualShearStress = it.residualShearStress
                            )
                        }
                    ),
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "DirectShear_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateDirectShearReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "DirectShear_Report_${state.testInfo.sampleNo}.pdf")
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
