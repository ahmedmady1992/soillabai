package com.example.soillab.specificgravity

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
import com.example.soillab.project.ProjectDao

import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.specificgravity.repo.SpecificGravityRepository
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
data class SpecificGravityUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    // Removed testType as this screen will now only handle FINE_SOIL
    val fineData: GsFineSoilData = GsFineSoilData(),
    // Removed coarseData
    val result: GsResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

@HiltViewModel
class SpecificGravityViewModel @Inject constructor(
    private val repository: SpecificGravityRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SpecificGravityTest, SpecificGravityUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState: StateFlow<SpecificGravityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String?>()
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
                repository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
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

    fun onFineDataChange(newData: GsFineSoilData) { _uiState.update { it.copy(fineData = newData, result = null) } }
    // Removed onCoarseDataChange
    // Removed onTestTypeChange
    //endregion

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            // Always calculate for FINE_SOIL
            val result = SpecificGravityCalculator.calculate(
                w1 = state.fineData.massPycnometer.toDoubleOrNull(),
                w2 = state.fineData.massPycnometerSoil.toDoubleOrNull(),
                w3 = state.fineData.massPycnometerSoilWater.toDoubleOrNull(),
                w4 = state.fineData.massPycnometerWater.toDoubleOrNull(),
                temp = state.fineData.temperature
            )

            if (result == null) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                return@launch
            }

            _uiState.update { it.copy(result = result) }
            if (result.warnings.isNotEmpty()) {
                _userMessage.emit(result.warnings.joinToString(separator = "\n"))
            }
        }
    }

    override fun createSummary(test: SpecificGravityTest): ReportSummary {
        val result = test.result
        // Summary text now always reflects specific gravity for fine soil
        val summaryText = if (result != null) "Gs: ${String.format(Locale.US, "%.3f", result.specificGravityAt20C)}" else "No results"

        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.SPECIFIC_GRAVITY.name,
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
            repository.saveTest(testEntity)

            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)

            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            // Always load example data for FINE_SOIL
            _uiState.update {
                it.copy(
                    fineData = GsFineSoilData(
                        massPycnometer = "150.0",
                        massPycnometerSoil = "200.0",
                        massPycnometerSoilWater = "300.0",
                        massPycnometerWater = "270.0",
                        temperature = 24.5
                    ),
                    testInfo = it.testInfo.copy(
                        sampleNo = "S-002",
                        sampleDescription = "Silty Clay (CL)",
                        depth = "3.0m - 3.5m"
                    )
                )
            }
            calculate()
        }
    }

    fun clearData() {
        // Clears only fine soil data
        _uiState.update { it.copy(fineData = GsFineSoilData(), result = null) }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val report = SpecificGravityReport(
                    testInfo = state.testInfo,
                    testType = GsTestType.FINE_SOIL, // Assuming FINE for this ViewModel
                    fineSoilData = state.fineData,
                    coarseSoilData = GsCoarseSoilData(), // Provide a default empty coarse data
                    result = state.result!!
                )

                val tempFile = File(context.cacheDir, "Specific_Gravity_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateSpecificGravityReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Specific_Gravity_Report_${state.testInfo.sampleNo}.pdf")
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
