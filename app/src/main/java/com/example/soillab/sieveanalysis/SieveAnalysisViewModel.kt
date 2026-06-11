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
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.ui.auth.UserManager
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
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<SieveTest, SieveUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState: StateFlow<SieveUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _calculationTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        observeSpecifications()
        loadInitialData()
        setupCalculationDebounce()
    }

    @OptIn(FlowPreview::class)
    private fun setupCalculationDebounce() {
        _calculationTrigger
            .debounce(300)
            .onEach { performCalculation() }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            if (isNewReport) {
                val newInfo = createNewTestInfo()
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
                        boreholeId = safeBoreholeId,
                        testInfo = newInfo,
                        sieves = defaultSieves,
                        isLoading = false
                    )
                }
            } else {
                val testDetails = sieveRepository.getTestById(reportId, currentUserId)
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

        // Update borehole info when it's loaded from BaseReportViewModel
        viewModelScope.launch {
            borehole.collect { bh ->
                if (bh != null) {
                    val project = projectDao.getProjectById(bh.projectId, currentUserId).firstOrNull()
                    _uiState.update { it.copy(
                        boreholeId = bh.boreholeId,
                        testInfo = it.testInfo.copy(
                            boreholeId = bh.boreholeId,
                            boreholeNo = bh.boreholeName,
                            projectName = project?.projectName ?: it.testInfo.projectName,
                            clientName = project?.clientName ?: it.testInfo.clientName,
                            location = project?.location ?: it.testInfo.location
                        )
                    ) }
                }
            }
        }
    }

    private fun observeSpecifications() {
        val testTypeFlow = _uiState.map { it.parameters.sampleType }.distinctUntilChanged()

        combine(
            flowOf(sieveLogic.getStandardSpecifications()),
            sieveRepository.getAllCustomSpecs(currentUserId),
            sieveRepository.getPredefinedSpecs(),
            testTypeFlow
        ) { std, custom, predefined, currentType ->
            val mappedPredefined = predefined.map { spec -> 
                SieveSpecification(
                    id = spec.id,
                    name = if (spec.nameResId != 0) context.getString(spec.nameResId) else spec.name,
                    limits = spec.limits.map { SpecLimit(it.sieveOpening, it.minPassing.toDouble(), it.maxPassing.toDouble()) },
                    isCustom = false,
                    type = spec.type
                )
            }
            val mappedCustom = custom.map { spec -> SieveSpecification(
                    id = spec.id, 
                    name = if (spec.nameResId != 0) context.getString(spec.nameResId) else spec.name,
                    limits = spec.limits.map { SpecLimit(it.sieveOpening, it.minPassing.toDouble(), it.maxPassing.toDouble()) },
                    isCustom = true,
                    type = spec.type
                )
            }
            (std + mappedPredefined + mappedCustom).filter { it.type == currentType }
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
        viewModelScope.launch {
            _calculationTrigger.emit(Unit)
        }
    }

    private fun performCalculation() {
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
                
                // Stage 6: Persistent Autosave after successful calculation
                autoSaveReport()
            }
        }
    }

    private fun autoSaveReport() {
        val state = _uiState.value
        val currentResult = state.result ?: return
        
        val testEntity = state.toEntity(state.testId, state.boreholeId).copy(userId = currentUserId)
        val sieveEntities = state.sieves.toEntities(state.testId)
        val resultEntity = currentResult.copy(testId = state.testId)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                sieveRepository.saveTest(testEntity, sieveEntities, resultEntity)
                val summary = createSummary(testEntity).copy(status = "DRAFT")
                reportSummaryDao.insertReportSummary(summary)
            } catch (e: Exception) {
                // Background autosave failure - fail silently to not disturb UX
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
        if (sizeMm <= 0 && name.lowercase() != "pan") return
        
        // Prevent duplicate sizes (vulnerability fix)
        if (_uiState.value.sieves.any { kotlin.math.abs(it.sizeMm - sizeMm) < 0.0001 }) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.sieve_size_exists)) }
            return
        }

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
        val example = com.example.soillab.util.ExampleDataGenerator.generateSieveExample()
        _uiState.update { 
            it.copy(
                parameters = example.first,
                sieves = example.second,
                testInfo = it.testInfo.copy(
                    sampleNo = "S-EXP-${Random().nextInt(100)}",
                    sampleDescription = example.third,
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
        
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.SIEVE_ANALYSIS.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val currentBoreholeId = state.boreholeId
        val currentResult = state.result
        
        // Remove the hard return if boreholeId is null to allow unlinked saves
        // But keep the result check
        if (currentResult == null) {
             viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
             return
        }

        val testEntity = state.toEntity(state.testId, currentBoreholeId).copy(userId = currentUserId)
        val sieveEntities = state.sieves.toEntities(state.testId)
        val resultEntity = currentResult.copy(testId = state.testId)

        executeSave(testEntity) { report ->
            sieveRepository.saveTest(report, sieveEntities, resultEntity)
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                
                // Result check
                if (state.result == null) {
                    launch(Dispatchers.Main) { 
                        _userMessage.emit(context.getString(R.string.error_fill_info_and_compute))
                        onError(context.getString(R.string.error_fill_info_and_compute_short))
                    }
                    return@launch
                }

                val bhId = safeBoreholeId ?: state.boreholeId
                
                val borehole = if (bhId != null) projectDao.getBoreholeById(bhId, currentUserId).first() else null
                val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).first() }

                // Safe fallback for unlinked reports
                val finalBorehole = borehole ?: Borehole(
                    boreholeId = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    projectId = UUID.randomUUID().toString(),
                    boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" },
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    projectName = state.testInfo.projectName.ifEmpty { "General Project" },
                    clientName = state.testInfo.clientName.ifEmpty { "Client Name" },
                    location = state.testInfo.location.ifEmpty { null }
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                // Recalculate to get full SieveCalculationResult for PDF
                val logicSieves = state.sieves.map { 
                    Sieve(id = it.id, name = it.name, sizeMm = it.sizeMm, retainedWeight = it.retainedWeight, isPan = it.isPan) 
                }
                val calculationResult = sieveLogic.calculate(logicSieves, state.parameters, state.selectedSpec)

                val tempFile = File(context.cacheDir, "Sieve_Report_${System.currentTimeMillis()}.pdf")
                
                pdfEngine.generateSieveReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    parameters = state.parameters,
                    sieves = calculationResult.sieves,
                    result = calculationResult,
                    profile = profile,
                    userProfile = userProfile,
                    testInfo = state.testInfo,
                    selectedSpec = state.selectedSpec,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Sieve_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_pdf)) }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown)) }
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
