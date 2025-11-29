package com.example.soillab.liquidlimittest

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// --- حالة واجهة أتربرج ---
data class AtterbergUiState(
    val llSamples: List<LiquidLimitSample> = emptyList(),
    val plSamples: List<PlasticLimitSample> = emptyList(),
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(),
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(),
    val testInfo: TestInfo = TestInfo(),
    val calculationResult: CalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

object AtterbergExampleDataGenerator {
    fun generate(): ExampleAtterbergData {
        return ExampleAtterbergData(
            descriptionResId = R.string.example_desc_cl,
            llSamples = listOf(
                LiquidLimitSample(id = 1, blows = "33", waterContent = "38.5"),
                LiquidLimitSample(id = 2, blows = "26", waterContent = "40.8"),
                LiquidLimitSample(id = 3, blows = "20", waterContent = "42.7"),
                LiquidLimitSample(id = 4, blows = "15", waterContent = "44.5")
            ),
            plSamples = listOf(
                PlasticLimitSample(id = 1, waterContent = "22.1"),
                PlasticLimitSample(id = 2, waterContent = "22.5")
            )
        )
    }
}

@HiltViewModel
class AtterbergCoreViewModel @Inject constructor(
    private val atterbergRepository: AtterbergRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState: StateFlow<AtterbergUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            val project = borehole?.let { projectRepository.getProjectById(it.projectId) }

            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "",
                        projectName = project?.projectName ?: "",
                        clientName = project?.clientName ?: "",
                        location = project?.location ?: ""
                    )
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId.isNullOrBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = atterbergRepository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        llSamples = report.llSamples,
                        plSamples = report.plSamples,
                        calculationResult = report.calculationResult,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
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
        val blows = input.blows.toIntOrNull()
        val wc = input.waterContent.toDoubleOrNull()

        if (blows != null && wc != null && blows > 0 && wc > 0) {
            _uiState.update {
                val newId = (it.llSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.llSamples + it.llSampleInput.copy(id = newId)
                it.copy(
                    llSamples = newList.sortedBy { s -> s.blows.toIntOrNull() ?: Int.MAX_VALUE },
                    llSampleInput = LiquidLimitSample()
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removeLLSample(sample: LiquidLimitSample) {
        _uiState.update { it.copy(llSamples = it.llSamples - sample, calculationResult = null) }
    }

    fun addPLSample() {
        val input = _uiState.value.plSampleInput
        val wc = input.waterContent.toDoubleOrNull()

        if (wc != null && wc > 0) {
            _uiState.update {
                val newId = (it.plSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.plSamples + it.plSampleInput.copy(id = newId)
                it.copy(plSamples = newList, plSampleInput = PlasticLimitSample())
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removePLSample(sample: PlasticLimitSample) {
        _uiState.update { it.copy(plSamples = it.plSamples - sample, calculationResult = null) }
    }

    fun computeResults() {
        val llData = _uiState.value.llSamples
        val plData = _uiState.value.plSamples

        val result = AtterbergCalculator.calculate(llData, plData)

        result.onSuccess { (calculationResult, warnings) ->
            _uiState.update {
                it.copy(calculationResult = calculationResult)
            }
            viewModelScope.launch {
                warnings.forEach { messageResId ->
                    _userMessage.emit(messageResId)
                }
            }
        }.onFailure { throwable ->
            _uiState.update { it.copy(calculationResult = null) }
            viewModelScope.launch {
                val messageResId = (throwable as? AtterbergCalculator.CalculationException)?.messageResId ?: R.string.error_regression_failed
                _userMessage.emit(messageResId)
            }
        }
    }

    fun saveReport() {
        val state = _uiState.value

        if (state.calculationResult == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = AtterbergReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    llSamples = state.llSamples,
                    plSamples = state.plSamples,
                    calculationResult = state.calculationResult
                )

                atterbergRepository.saveReport(report)

                val result = state.calculationResult!!
                val summaryText = "LL: %.1f%%, PL: %.1f%%, PI: %.1f%%".format(
                    Locale.US,
                    result.liquidLimit,
                    result.plasticLimit,
                    result.plasticityIndex
                )

                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.ATTERBERG_LIMITS_TEST.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (_: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val borehole = state.selectedBorehole ?: if(boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
                val project = if(borehole != null) projectRepository.getProjectById(borehole.projectId) else null
                
                val finalBorehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, projectId = UUID.fromString("00000000-0000-0000-0000-000000000000"), depth = 0.0, latitude = 0.0, longitude = 0.0)
                val finalProject = project ?: Project(id = UUID.fromString("00000000-0000-0000-0000-000000000000"), projectName = "General Project", clientName = "Client", location = null)

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Atterberg_Report_${System.currentTimeMillis()}.pdf")

                val report = AtterbergReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = finalBorehole.boreholeId.toString(),
                    testInfo = state.testInfo,
                    llSamples = state.llSamples,
                    plSamples = state.plSamples,
                    calculationResult = state.calculationResult
                )

                pdfEngine.generateAtterbergReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    report = report,
                    profile = profile,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Atterberg_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError("Failed to save to downloads") }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Export Failed") }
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
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also {
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { inputStream -> inputStream.copyTo(outputStream) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = AtterbergExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    llSamples = example.llSamples,
                    plSamples = example.plSamples,
                    testInfo = it.testInfo.copy(sampleDescription = "Example: ${context.getString(example.descriptionResId)}"),
                    calculationResult = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(borehole.projectId)
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole.boreholeName,
                        projectName = project?.projectName ?: it.testInfo.projectName,
                        clientName = project?.clientName ?: it.testInfo.clientName,
                        location = project?.location ?: it.testInfo.location
                    )
                )
            }
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "")
            )
        }
    }
}
