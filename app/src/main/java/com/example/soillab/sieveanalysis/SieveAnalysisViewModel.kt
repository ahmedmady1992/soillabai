package com.example.soillab.sieveanalysis

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import com.example.soillab.project.ProjectDao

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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class SieveUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<SieveUiModel> = emptyList(),
    val result: SieveResult? = null,
    val selectedSpecId: String? = null,
    val isLoading: Boolean = false,
    val availableSpecs: List<SieveSpecification> = emptyList(),
    val selectedSpec: SieveSpecification? = null
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val sieveRepository: SieveRepository,
    private val sieveLogic: SieveLogic,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SieveTest, SieveUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState: StateFlow<SieveUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        observeSpecifications()
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                val defaultSieves = sieveLogic.getSievesForType(SampleType.SOIL).map { 
                    SieveUiModel(
                        id = it.id, 
                        name = it.name, 
                        sizeMm = it.sizeMm, 
                        retainedWeight = it.retainedWeight, 
                        isPan = it.isPan
                    )
                }
                
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        sieves = defaultSieves,
                        isLoading = false
                    )
                }
            } else {
                val testDetails = sieveRepository.getTestById(reportId)
                if (testDetails != null) {
                    _uiState.update { testDetails.toUiState() }
                    val spec = _uiState.value.availableSpecs.find { s -> s.id == testDetails.test.selectedSpecId }
                    _uiState.update { it.copy(selectedSpec = spec) }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(context.getString(R.string.error_report_not_found))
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
            val currentId = _uiState.value.selectedSpecId
            if (currentId != null) {
                val spec = specs.find { it.id == currentId }
                _uiState.update { it.copy(selectedSpec = spec) }
            }
        }.launchIn(viewModelScope)
    }

    fun calculate() {
        val state = _uiState.value
        val sieves = state.sieves
        val params = state.parameters
        val spec = state.selectedSpec

        if (sieves.isNotEmpty() && (params.initialWeight.toDoubleOrNull() ?: 0.0) > 0.0) {
            viewModelScope.launch(Dispatchers.Default) {
                val logicSieves = sieves.map { 
                    Sieve(
                        id = it.id, 
                        name = it.name, 
                        sizeMm = it.sizeMm, 
                        retainedWeight = it.retainedWeight, 
                        isPan = it.isPan
                    ) 
                }
                
                val result = sieveLogic.calculate(logicSieves, params, spec)
                
                val mappedResult = SieveResult(
                    testId = state.testId,
                    totalWeightOriginal = result.totalWeightOriginal,
                    totalWeightRetained = result.totalWeightRetained,
                    washLoss = result.washLoss,
                    errorPercent = result.errorPercent,
                    percentGravel = result.percentGravel,
                    percentSand = result.percentSand,
                    percentFines = result.percentFines,
                    d10 = result.d10,
                    d30 = result.d30,
                    d60 = result.d60,
                    cu = result.cu,
                    cc = result.cc,
                    finenessModulus = result.finenessModulus,
                    classification = result.classification,
                    specCheck = result.specCheck
                )
                
                val updatedSieves = result.sieves.map { logicSieve ->
                    SieveUiModel(
                        id = logicSieve.id,
                        name = logicSieve.name,
                        sizeMm = logicSieve.sizeMm,
                        retainedWeight = logicSieve.retainedWeight,
                        isPan = logicSieve.isPan,
                        cumulativeRetained = logicSieve.cumulativeRetained,
                        percentRetained = logicSieve.percentRetained,
                        percentPassing = logicSieve.percentPassing
                    )
                }

                _uiState.update {
                    it.copy(
                        sieves = updatedSieves,
                        result = mappedResult
                    )
                }
            }
        }
    }

    fun onSampleTypeChanged(type: SampleType) {
        val currentParams = _uiState.value.parameters
        if (currentParams.sampleType != type) {
            val newSieves = sieveLogic.getSievesForType(type).map { 
                 SieveUiModel(id = it.id, name = it.name, sizeMm = it.sizeMm, retainedWeight = it.retainedWeight, isPan = it.isPan)
            }
            _uiState.update {
                it.copy(
                    parameters = currentParams.copy(sampleType = type),
                    sieves = newSieves,
                    selectedSpec = null,
                    selectedSpecId = null
                )
            }
        }
    }

    fun onSieveWeightChange(sieveId: String, weight: String) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.map { if (it.id == sieveId) it.copy(retainedWeight = weight) else it }
            state.copy(sieves = updatedSieves)
        }
        calculate()
    }

    fun onParameterChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(parameters = newParams) }
        calculate()
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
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

    fun onSpecSelected(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec, selectedSpecId = spec?.id) }
        calculate()
    }

    fun addSieve(name: String, sizeMm: Double) {
        _uiState.update { state ->
            val newSieve = SieveUiModel(
                id = UUID.randomUUID().toString(),
                name = name,
                sizeMm = sizeMm,
                retainedWeight = ""
            )
            state.copy(sieves = (state.sieves + newSieve).sortedByDescending { it.sizeMm })
        }
        calculate()
    }

    fun removeSieve(sieveId: String) {
        _uiState.update { state ->
            state.copy(sieves = state.sieves.filter { it.id != sieveId })
        }
        calculate()
    }

    fun loadExampleData() {
        val exampleParams = ClassificationParameters(
            initialWeight = "1250.0",
            isWashed = true,
            dryWeightAfterWash = "1180.0",
            sampleType = SampleType.SOIL,
            weighingMethod = WeighingMethod.INDIVIDUAL
        )
        
        val exampleSieves = listOf(
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_1_inch), sizeMm = 25.0, retainedWeight = "0.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_3_4_inch), sizeMm = 19.0, retainedWeight = "45.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_3_8_inch), sizeMm = 9.5, retainedWeight = "120.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_no_4), sizeMm = 4.75, retainedWeight = "210.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_no_10), sizeMm = 2.0, retainedWeight = "180.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_no_40), sizeMm = 0.425, retainedWeight = "250.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_no_200), sizeMm = 0.075, retainedWeight = "300.0"),
            SieveUiModel(id = UUID.randomUUID().toString(), name = context.getString(R.string.sieve_pan), sizeMm = 0.0, retainedWeight = "75.0", isPan = true)
        ).sortedByDescending { it.sizeMm }

        _uiState.update { 
            it.copy(
                parameters = exampleParams,
                sieves = exampleSieves,
                testInfo = it.testInfo.copy(
                    sampleNo = "S-001",
                    sampleDescription = "Well-graded sand with gravel",
                    depth = "1.5m - 2.0m"
                )
            ) 
        }
        calculate()
    }

    override fun createSummary(report: SieveTest): ReportSummary {
        val state = _uiState.value
        val result = state.result
        val summaryText = if (result != null) {
             "USCS: ${result.classification?.uscs?.groupSymbol ?: "N/A"} | Fines: ${String.format(Locale.US, "%.1f", result.percentFines)}%"
        } else "No results"
        
        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.SIEVE_ANALYSIS.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val currentBoreholeId = state.boreholeId
        val currentResult = state.result
        
        if (currentBoreholeId == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_select_borehole)) }
             return
        }
        
        if (currentResult == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
             return
        }

        val testEntity = state.toEntity(state.testId, currentBoreholeId)
        val sieveEntities = state.sieves.toEntities(state.testId)
        val resultEntity = currentResult.copy(testId = state.testId)

        viewModelScope.launch {
            sieveRepository.saveTest(testEntity, sieveEntities, resultEntity)
            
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
                val borehole = projectDao.getBoreholeById(bhId).first() ?: throw Exception("Borehole not found.")
                val project = projectDao.getProjectById(borehole.projectId).first() ?: throw Exception("Project not found.")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                // Recalculate to get full SieveCalculationResult for PDF
                val logicSieves = state.sieves.map { 
                    Sieve(id = it.id, name = it.name, sizeMm = it.sizeMm, retainedWeight = it.retainedWeight, isPan = it.isPan) 
                }
                val calculationResult = sieveLogic.calculate(logicSieves, state.parameters, state.selectedSpec)

                val tempFile = File(context.cacheDir, "Sieve_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateSieveReport(
                    project = project,
                    borehole = borehole,
                    parameters = state.parameters,
                    sieves = calculationResult.sieves,
                    result = calculationResult,
                    profile = profile,
                    testInfo = state.testInfo,
                    selectedSpec = state.selectedSpec,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Sieve_Report_${state.testInfo.sampleNo}.pdf")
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
