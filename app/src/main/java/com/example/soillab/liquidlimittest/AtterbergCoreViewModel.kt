package com.example.soillab.liquidlimittest

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import androidx.core.content.FileProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

// --- حالة واجهة أتربرج (تم إعادة هيكلتها) ---
data class AtterbergUiState(
    val report: AtterbergReport = AtterbergReport(),
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(), // For UI input binding
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(), // For UI input binding
    val isLoading: Boolean = false,
)

// ... (AtterbergExampleDataGenerator remains the same)

@HiltViewModel
class AtterbergCoreViewModel @Inject constructor(
    private val atterbergRepository: AtterbergRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AtterbergReport, AtterbergUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState: StateFlow<AtterbergUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                // Initialize a new report with context from the borehole
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = AtterbergReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId == "new") null else boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                // Load an existing report
                atterbergRepository.getReportById(reportId)?.let { report ->
                    _uiState.update {
                        it.copy(report = report, isLoading = false)
                    }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onLLBlowsChange(blows: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(blows = blows)) }
    }

    fun onLLWaterContentChange(wc: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(waterContent = wc)) }
    }

    fun onPLWaterContentChange(wc: String) {
        _uiState.update { it.copy(plSampleInput = it.plSampleInput.copy(waterContent = wc)) }
    }

    fun addLLSample() {
        val input = _uiState.value.llSampleInput
        if (input.blows.toIntOrNull() != null && input.waterContent.toDoubleOrNull() != null) {
            _uiState.update { state ->
                val newId = (state.report.llSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = state.report.llSamples + input.copy(id = newId)
                state.copy(
                    report = state.report.copy(
                        llSamples = newList.sortedBy { s -> s.blows.toIntOrNull() ?: Int.MAX_VALUE }
                    ),
                    llSampleInput = LiquidLimitSample() // Clear input
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removeLLSample(sample: LiquidLimitSample) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(
                llSamples = state.report.llSamples - sample,
                calculationResult = null // Invalidate result
            ))
        }
    }

    fun addPLSample() {
        val input = _uiState.value.plSampleInput
        if (input.waterContent.toDoubleOrNull() != null) {
            _uiState.update { state ->
                val newId = (state.report.plSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = state.report.plSamples + input.copy(id = newId)
                state.copy(
                    report = state.report.copy(plSamples = newList),
                    plSampleInput = PlasticLimitSample() // Clear input
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removePLSample(sample: PlasticLimitSample) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(
                plSamples = state.report.plSamples - sample,
                calculationResult = null // Invalidate result
            ))
        }
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName,
                        projectName = project.projectName,
                        clientName = project.clientName ?: "",
                        location = project.location ?: ""
                    )
                )
            )
        }
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeId = borehole.boreholeId.toString(),
                        boreholeNo = borehole.boreholeName
                    )
                )
            )
        }
    }
    //endregion

    fun computeResults() {
        val report = _uiState.value.report
        AtterbergCalculator.calculate(report.llSamples, report.plSamples)
            .onSuccess { (calculationResult, warnings) ->
                _uiState.update {
                    it.copy(report = it.report.copy(calculationResult = calculationResult))
                }
                warnings.forEach { msgId -> viewModelScope.launch { _userMessage.emit(msgId) } }
            }
            .onFailure { throwable ->
                _uiState.update { it.copy(report = it.report.copy(calculationResult = null)) }
                val errorMsgId = (throwable as? AtterbergCalculator.CalculationException)?.messageResId ?: R.string.error_calculation_failed
                viewModelScope.launch { _userMessage.emit(errorMsgId) }
            }
    }

    override fun createSummary(report: AtterbergReport): ReportSummary {
        val result = report.calculationResult ?: throw IllegalStateException("Cannot create summary without a calculation result.")
        val summaryText = "LL: %.1f, PL: %.1f, PI: %.1f".format(
            Locale.US,
            result.liquidLimit ?: 0f,
            result.plasticLimit ?: 0f,
            result.plasticityIndex ?: 0f
        )
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.ATTERBERG_LIMITS_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.calculationResult == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // Use the centralized save function from the base class
        executeSave(reportToSave) {
            atterbergRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(R.string.success_report_saved) }
        }
    }

    fun loadExampleData() {
        val exampleLL = listOf(
            LiquidLimitSample(id = 1, blows = "34", waterContent = "38.2"),
            LiquidLimitSample(id = 2, blows = "28", waterContent = "36.5"),
            LiquidLimitSample(id = 3, blows = "22", waterContent = "34.1"),
            LiquidLimitSample(id = 4, blows = "16", waterContent = "31.8")
        )
        val examplePL = listOf(
            PlasticLimitSample(id = 1, waterContent = "21.5"),
            PlasticLimitSample(id = 2, waterContent = "21.8"),
            PlasticLimitSample(id = 3, waterContent = "21.2")
        )
        _uiState.update { 
            it.copy(
                report = it.report.copy(
                    llSamples = exampleLL,
                    plSamples = examplePL,
                    testInfo = it.report.testInfo.copy(
                        sampleNo = "EXP-001",
                        sampleDescription = "Brown Silty Clay"
                    )
                )
            )
        }
        computeResults()
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        val report = _uiState.value.report
        if (report.calculationResult == null) {
            onError("Cannot export report without calculation results.")
            return
        }
        
        viewModelScope.launch {
            try {
                // Fetch required data
                val borehole = report.boreholeId?.let { projectDao.getBoreholeById(it) }
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }
                val profile = profileDao.getProfile()
                    ?: throw IllegalStateException("Organization profile not found.")

                // Create fallback project/borehole if null (for unlinked reports)
                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = finalBorehole.projectId,
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )
                    
                val fileName = "Atterberg_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf"
                val file = File(context.cacheDir, fileName)
                
                pdfEngine.generateAtterbergReport(finalProject, finalBorehole, report, profile, file)
                
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file
                )
                
                onComplete(uri)
            } catch (e: Exception) {
                onError(e.message ?: "Unknown error during PDF export")
            }
        }
    }
}
