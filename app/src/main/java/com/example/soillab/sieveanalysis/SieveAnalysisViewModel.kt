package com.example.soillab.sieveanalysis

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
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class SieveUiState(
    val report: SieveAnalysisReport = SieveAnalysisReport(),
    val result: SieveCalculationResult? = null,
    val isLoading: Boolean = false,
    val availableSpecs: List<SieveSpecification> = emptyList(),
    val selectedSpec: SieveSpecification? = null
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val sieveRepository: SieveRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    private val sieveLogic: SieveLogic,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SieveAnalysisReport, SieveUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState: StateFlow<SieveUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        observeSpecifications()
        setupReactiveCalculation()
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val newSieves = sieveLogic.getSievesForType(SampleType.SOIL)
                _uiState.update {
                    it.copy(
                        report = SieveAnalysisReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = if (boreholeId.isNotBlank()) boreholeId else null, // Handle nullable boreholeId
                            testInfo = newInfo,
                            sieves = newSieves
                        )
                    )
                }
            } else {
                sieveRepository.getReportById(reportId)?.let { report ->
                    _uiState.update {
                        it.copy(
                            report = report,
                            result = report.result,
                            selectedSpec = it.availableSpecs.find { s -> s.id == report.selectedSpecId }
                        )
                    }
                }
            }
        }
    }

    private fun observeSpecifications() {
        combine(
            flowOf(sieveLogic.getStandardSpecifications()),
            sieveRepository.getAllCustomSpecs()
        ) { std, custom ->
            val mappedCustom = custom.map { spec -> SieveSpecification(
                    id = spec.id, name = spec.name,
                    limits = spec.limits.map { SpecLimit(it.sieveOpening, it.minPassing.toDouble(), it.maxPassing.toDouble()) },
                    isCustom = true
                )
            }
            std + mappedCustom
        }.onEach { specs ->
            _uiState.update { it.copy(availableSpecs = specs) }
        }.launchIn(viewModelScope)
    }

    @OptIn(FlowPreview::class)
    private fun setupReactiveCalculation() {
        _uiState.map { it.report }
            .debounce(200L)
            .onEach { report ->
                if (report.sieves.isNotEmpty() && (report.parameters.initialWeight.toDoubleOrNull() ?: 0.0) > 0.0) {
                    calculateInBackground(report.sieves, report.parameters, _uiState.value.selectedSpec)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun calculateInBackground(sieves: List<Sieve>, params: ClassificationParameters, spec: SieveSpecification?) {
        viewModelScope.launch(Dispatchers.Default) {
            val result = sieveLogic.calculate(sieves, params, spec)
            _uiState.update {
                it.copy(
                    report = it.report.copy(sieves = result.sieves),
                    result = result
                )
            }
        }
    }

    //region UI Event Handlers
    fun onSampleTypeChanged(type: SampleType) {
        val currentReport = _uiState.value.report
        if (currentReport.parameters.sampleType != type) {
            val newSieves = sieveLogic.getSievesForType(type)
            _uiState.update {
                it.copy(
                    report = currentReport.copy(
                        parameters = currentReport.parameters.copy(sampleType = type),
                        sieves = newSieves
                    ),
                    selectedSpec = null
                )
            }
        }
    }

    fun onSieveWeightChange(sieveId: String, weight: String) {
        _uiState.update { state ->
            val updatedSieves = state.report.sieves.map { if (it.id == sieveId) it.copy(retainedWeight = weight) else it }
            state.copy(report = state.report.copy(sieves = updatedSieves))
        }
    }

    fun onParameterChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(report = it.report.copy(parameters = newParams)) }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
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

    fun onSpecSelected(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    fun addSieve(name: String, sizeMm: Double) {
        _uiState.update { state ->
            val newSieve = Sieve(id = UUID.randomUUID().toString(), name = name, sizeMm = sizeMm)
            val updatedSieves = (state.report.sieves + newSieve).sortedByDescending { it.sizeMm }
            state.copy(report = state.report.copy(sieves = updatedSieves))
        }
    }

    fun removeSieve(sieveId: String) {
        _uiState.update { state ->
            val updatedSieves = state.report.sieves.filter { it.id != sieveId }
            state.copy(report = state.report.copy(sieves = updatedSieves))
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val exampleTestInfo = TestInfo(
                sampleNo = "EX-001",
                testDate = "2024-01-01",
                testedBy = "AI Assistant",
                projectName = "Example Project",
                clientName = "Example Client",
                boreholeNo = "BH-EX",
            )

            val exampleParams = ClassificationParameters(
                sampleType = SampleType.SOIL,
                initialWeight = "1000.0", // Example initial weight in grams
                isWashed = false,
                dryWeightAfterWash = "",
                weighingMethod = WeighingMethod.INDIVIDUAL,
                liquidLimit = "35",
                plasticLimit = "20"
            )

            val exampleSieves = sieveLogic.getSievesForType(SampleType.SOIL).map { sieve ->
                when (sieve.sizeMm) {
                    25.0 -> sieve.copy(retainedWeight = "0.0")
                    19.0 -> sieve.copy(retainedWeight = "0.0")
                    9.5 -> sieve.copy(retainedWeight = "0.0")
                    4.75 -> sieve.copy(retainedWeight = "50.0")
                    2.00 -> sieve.copy(retainedWeight = "150.0")
                    0.85 -> sieve.copy(retainedWeight = "200.0")
                    0.425 -> sieve.copy(retainedWeight = "250.0")
                    0.25 -> sieve.copy(retainedWeight = "150.0")
                    0.15 -> sieve.copy(retainedWeight = "100.0")
                    0.075 -> sieve.copy(retainedWeight = "50.0")
                    0.0 -> sieve.copy(retainedWeight = "50.0") // Pan
                    else -> sieve.copy(retainedWeight = "0.0")
                }
            }

            _uiState.update {
                it.copy(
                    report = it.report.copy(
                        id = UUID.randomUUID().toString(),
                        boreholeId = null, // Set to null for example data
                        testInfo = exampleTestInfo,
                        parameters = exampleParams,
                        sieves = exampleSieves,
                        createdAt = System.currentTimeMillis()
                    ),
                    selectedSpec = null // Reset selected spec when loading example data
                )
            }
            _userMessage.emit(context.getString(R.string.example_data_loaded))
        }
    }
    //endregion

    override fun createSummary(report: SieveAnalysisReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a calculation result.")
        val summaryText = "USCS: ${result.classification?.uscs?.groupSymbol ?: "N/A"} | Fines: ${String.format("%.1f", result.percentFines)}%"
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId ?: "", // boreholeId is now nullable
            testType = AppScreen.SIEVE_ANALYSIS.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report.copy(
            result = _uiState.value.result,
            selectedSpecId = _uiState.value.selectedSpec?.id,
            updatedAt = System.currentTimeMillis()
        )
        executeSave(reportToSave) {
            sieveRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.report_saved_success)) }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val report = state.report
                if (state.result == null) {
                    throw IllegalStateException(context.getString(R.string.no_results_available_error))
                }

                val borehole = if (report.boreholeId != null) projectDao.getBoreholeById(report.boreholeId!!) else null // Handle nullable boreholeId
                val project = borehole?.projectId?.let { projectDao.getProjectById(it) }

                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID(),
                    projectId = UUID.randomUUID(),
                    boreholeName = report.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID(),
                    projectName = report.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = report.testInfo.clientName.ifEmpty { "Client Name" },
                    location = report.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Sieve_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateSieveReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    parameters = report.parameters,
                    sieves = report.sieves,
                    result = state.result,
                    profile = profile,
                    testInfo = report.testInfo,
                    selectedSpec = state.selectedSpec,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Sieve_Report_${report.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.export_failed_generic)) }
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
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
