package com.example.soillab.permeability

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.ProjectDao

import com.example.soillab.permeability.repo.PermeabilityRepository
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
import kotlin.math.log10

// --- Updated UI State ---
data class PermeabilityUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    var data: PermeabilityData = PermeabilityData(),
    var result: PermeabilityResult? = null,

    // Interaction
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class PermeabilityViewModel @Inject constructor(
    private val permeabilityRepository: PermeabilityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<PermeabilityTest, PermeabilityUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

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
                permeabilityRepository.getTestById(reportId)?.let { test ->
                    val loadedState = test.toUiState()
                    val borehole = loadedState.boreholeId?.let { projectDao.getBoreholeById(it).first() }
                    _uiState.update {
                        loadedState.copy(
                            isCalculated = loadedState.result != null,
                            selectedBorehole = borehole
                        )
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(testType = type, result = null, isCalculated = false) }
    }

    fun onConstHeadInputChanged(l: String = _uiState.value.data.constHeadSampleLength, a: String = _uiState.value.data.constHeadSampleArea, h: String = _uiState.value.data.constHeadHeadDiff, t: String = _uiState.value.data.constHeadTime, q: String = _uiState.value.data.constHeadQuantity) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(constHeadSampleLength = l, constHeadSampleArea = a, constHeadHeadDiff = h, constHeadTime = t, constHeadQuantity = q), result = null, isCalculated = false)
        }
    }

    fun onFallHeadInputChanged(sampleLength: String = _uiState.value.data.fallHeadSampleLength, sampleArea: String = _uiState.value.data.fallHeadSampleArea, standpipeArea: String = _uiState.value.data.fallHeadStandpipeArea, initialHead: String = _uiState.value.data.fallHeadInitialHead, finalHead: String = _uiState.value.data.fallHeadFinalHead, time: String = _uiState.value.data.fallHeadTime) {
        _uiState.update { state ->
            state.copy(data = state.data.copy(fallHeadSampleLength = sampleLength, fallHeadSampleArea = sampleArea, fallHeadStandpipeArea = standpipeArea, fallHeadInitialHead = initialHead, fallHeadFinalHead = finalHead, fallHeadTime = time), result = null, isCalculated = false)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update { 
            it.copy(
                selectedBorehole = borehole,
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update { 
            it.copy(
                selectedBorehole = null,
                boreholeId = null,
                testInfo = it.testInfo.copy(
                    boreholeNo = ""
                )
            )
        }
    }
    //endregion

    fun calculatePermeability() {
        val state = _uiState.value
        val resultK = if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            val q = state.data.constHeadQuantity.toDoubleOrNull()
            val l = state.data.constHeadSampleLength.toDoubleOrNull()
            val a = state.data.constHeadSampleArea.toDoubleOrNull()
            val h = state.data.constHeadHeadDiff.toDoubleOrNull()
            val t = state.data.constHeadTime.toDoubleOrNull()
            if (listOf(q, l, a, h, t).all { it != null } && a!! > 0 && h!! > 0 && t!! > 0) (q!! * l!!) / (a * h * t) else null
        } else {
            val a_sp = state.data.fallHeadStandpipeArea.toDoubleOrNull()
            val l = state.data.fallHeadSampleLength.toDoubleOrNull()
            val a_s = state.data.fallHeadSampleArea.toDoubleOrNull()
            val t = state.data.fallHeadTime.toDoubleOrNull()
            val h1 = state.data.fallHeadInitialHead.toDoubleOrNull()
            val h2 = state.data.fallHeadFinalHead.toDoubleOrNull()

            if (listOf(a_sp, l, a_s, t, h1, h2).all { it != null } && a_s!! > 0 && t!! > 0 && h2!! > 0 && h1!! > h2) {
                2.303 * (a_sp!! * l!!) / (a_s * t) * log10(h1 / h2)
            } else {
                null
            }
        }

        viewModelScope.launch {
            if (resultK != null) {
                _uiState.update { it.copy(result = PermeabilityResult(resultK), isCalculated = true) }
            } else {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
                _uiState.update {
                    it.copy(
                        data = it.data.copy(
                            constHeadSampleLength = "15.0",
                            constHeadSampleArea = "30.0",
                            constHeadHeadDiff = "20.0",
                            constHeadTime = "60.0",
                            constHeadQuantity = "100.0"
                        ),
                        testInfo = it.testInfo.copy(
                            sampleNo = "CH-001",
                            sampleDescription = "Clean Sand (SP)",
                            depth = "2.0m"
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        data = it.data.copy(
                            fallHeadSampleLength = "12.0",
                            fallHeadSampleArea = "25.0",
                            fallHeadStandpipeArea = "1.5",
                            fallHeadInitialHead = "100.0",
                            fallHeadFinalHead = "80.0",
                            fallHeadTime = "120.0"
                        ),
                        testInfo = it.testInfo.copy(
                            sampleNo = "FH-001",
                            sampleDescription = "Silty Sand (SM)",
                            depth = "5.0m"
                        )
                    )
                }
            }
            calculatePermeability()
        }
    }

    override fun createSummary(test: PermeabilityTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "K: ${String.format(Locale.US, "%.2E", result.permeability)} cm/s"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.PERMEABILITY.name,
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
            permeabilityRepository.saveTest(testEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val report = PermeabilityReport(
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.data,
                    result = state.result!!
                )

                val tempFile = File(context.cacheDir, "Permeability_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generatePermeabilityReport(
                    project = project,
                    borehole = borehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Permeability_Report_${state.testInfo.sampleNo}.pdf")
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
