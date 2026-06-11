package com.example.soillab.asphalt.sieving

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.reporting.ExtractionPdfRenderer
import com.example.soillab.asphalt.repo.AsphaltRepository
import com.example.soillab.sieveanalysis.ClassificationParameters
import com.example.soillab.sieveanalysis.SieveLogic
import com.example.soillab.sieveanalysis.SieveSpecification
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class AsphaltSieveUiModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val sizeMm: Double = 0.0,
    val retainedWeight: String = "",
    
    // Calculated
    val percentPassing: Double = 100.0,
    val targetPassing: Double? = null,
    val minLimit: Double? = null,
    val maxLimit: Double? = null
)

data class AsphaltSieveUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val availableExtractions: List<AsphaltExtractionTest> = emptyList(),
    val selectedExtraction: AsphaltExtractionTest? = null,
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val availableSpecs: List<SieveSpecification> = emptyList(),
    val selectedSpec: SieveSpecification? = null,
    
    val initialDryWeight: String = "0.0",
    val washingLoss: String = "0.0",
    
    val sieves: List<AsphaltSieveUiModel> = emptyList(),
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

@HiltViewModel
class AsphaltSieveViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val sieveRepository: SieveRepository,
    private val sieveLogic: SieveLogic,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: ExtractionPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltExtractionSievingTest, AsphaltSieveUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(AsphaltSieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadLinks()
        observeSpecifications()
        loadInitialData()
    }

    private fun observeSpecifications() {
        combine(
            flowOf(sieveLogic.getStandardSpecifications()),
            sieveRepository.getAllCustomSpecs(currentUserId),
            sieveRepository.getPredefinedSpecs()
        ) { std, custom, predefined ->
            val mappedPredefined = predefined.map { spec -> 
                SieveSpecification(
                    id = spec.id,
                    name = if (spec.nameResId != 0) context.getString(spec.nameResId) else spec.name,
                    limits = spec.limits.map { com.example.soillab.sieveanalysis.SpecLimit(it.sieveOpening, it.minPassing.toDouble(), it.maxPassing.toDouble()) },
                    isCustom = false,
                    type = spec.type
                )
            }
            val mappedCustom = custom.map { spec -> spec.copy() }
            val allSpecs = std + mappedPredefined + mappedCustom
            allSpecs.filterIsInstance<SieveSpecification>()
                .filter { it.type == SampleType.ASPHALT || it.type == SampleType.AGGREGATE }
        }.onEach { specs ->
            _uiState.update { it.copy(availableSpecs = specs) }
        }.launchIn(viewModelScope)
    }

    private fun loadLinks() {
        asphaltRepository.getAllExtractions(currentUserId)
            .onEach { exts -> _uiState.update { it.copy(availableExtractions = exts) } }
            .launchIn(viewModelScope)

        asphaltRepository.getAllMixDesigns(currentUserId)
            .onEach { designs -> _uiState.update { it.copy(availableMixDesigns = designs) } }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val defaultSieves = sieveLogic.getSievesForType(SampleType.ASPHALT).map { 
                    AsphaltSieveUiModel(id = it.id, name = it.name, sizeMm = it.sizeMm)
                }
                _uiState.update { it.copy(
                    testInfo = createNewTestInfo("EXTRACTED_SIEVE"),
                    sieves = defaultSieves,
                    isLoading = false
                ) }
            } else {
                val tests = asphaltRepository.getExtractionSievingTests("", currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entries = asphaltRepository.getExtractionSieveEntries(test.testId)
                    val uiSieves = entries.map { e ->
                        AsphaltSieveUiModel(
                            id = e.sieveId,
                            name = e.sieveName,
                            sizeMm = e.sieveSizeMm,
                            retainedWeight = e.retainedWeight.toString()
                        )
                    }
                    _uiState.update { it.copy(
                        testId = test.testId,
                        boreholeId = test.boreholeId,
                        testInfo = test.testInfo,
                        initialDryWeight = test.initialDryWeight.toString(),
                        washingLoss = test.washingLoss.toString(),
                        sieves = uiSieves,
                        isLoading = false
                    ) }
                    calculate()
                }
            }
        }
    }

    fun onExtractionSelected(ext: AsphaltExtractionTest?) {
        _uiState.update { it.copy(selectedExtraction = ext) }
        calculate()
    }

    fun onSpecSelected(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
        calculate()
    }

    fun onMixDesignSelected(design: AsphaltMixDesign?) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.map { s ->
                val target = design?.gradation?.find { it.sieveSizeMm == s.sizeMm }
                s.copy(
                    targetPassing = target?.targetPassing,
                    minLimit = target?.minLimit,
                    maxLimit = target?.maxLimit
                )
            }
            state.copy(selectedMixDesign = design, sieves = updatedSieves)
        }
    }

    fun onSieveWeightUpdate(id: String, weight: String) {
        _uiState.update { state ->
            val newList = state.sieves.map { if (it.id == id) it.copy(retainedWeight = weight) else it }
            state.copy(sieves = newList)
        }
        calculate()
    }

    fun onInitialWeightsUpdate(dry: String? = null, wash: String? = null) {
        _uiState.update { it.copy(
            initialDryWeight = dry ?: it.initialDryWeight,
            washingLoss = wash ?: it.washingLoss
        ) }
        calculate()
    }

    fun addSieve(name: String, sizeMm: Double) {
        if (sizeMm <= 0 && name.lowercase() != "pan") return
        _uiState.update { state ->
            val newSieve = AsphaltSieveUiModel(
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

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        
        val linkedWeight = state.selectedExtraction?.let { 
            it.dryAggregateWeight + it.recoveredFinesWeight
        }
        val initialWeightStr = linkedWeight?.toString() ?: state.initialDryWeight
        val totalOriginalMass = initialWeightStr.toDoubleOrNull() ?: 0.0
        
        if (totalOriginalMass <= 0) return

        val logicSieves = state.sieves.map { 
            com.example.soillab.sieveanalysis.Sieve(
                id = it.id, name = it.name, sizeMm = it.sizeMm, retainedWeight = it.retainedWeight
            ) 
        }

        // We use SieveLogic for calculations to ensure consistency with Soil module
        val result = sieveLogic.calculate(
            logicSieves,
            ClassificationParameters(initialWeight = initialWeightStr, sampleType = SampleType.ASPHALT),
            state.selectedSpec
        )

        val updatedSieves = result.sieves.map { ls ->
            val existingSieve = state.sieves.find { it.id == ls.id }
            val uiSieve = existingSieve ?: AsphaltSieveUiModel(id = ls.id, name = ls.name, sizeMm = ls.sizeMm)
            
            // Link to JMF if selected
            val targetPoint = state.selectedMixDesign?.gradation?.find { Math.abs(it.sieveSizeMm - ls.sizeMm) < 0.01 }
            
            // Name Repair: If name is missing or just looks like a decimal (e.g. "0.60 mm"), try to find "No. 30"
            val repairedName = if (uiSieve.name.isBlank() || uiSieve.name.contains("mm")) {
                sieveLogic.getStandardName(ls.sizeMm) ?: uiSieve.name
            } else uiSieve.name

            uiSieve.copy(
                name = repairedName,
                retainedWeight = ls.retainedWeight,
                percentPassing = ls.percentPassing,
                targetPassing = targetPoint?.targetPassing ?: uiSieve.targetPassing,
                minLimit = targetPoint?.minLimit ?: uiSieve.minLimit,
                maxLimit = targetPoint?.maxLimit ?: uiSieve.maxLimit
            )
        }

        _uiState.update { it.copy(
            sieves = updatedSieves,
            initialDryWeight = initialWeightStr
        ) }
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltExtractionSievingTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            extractionTestId = state.selectedExtraction?.testId,
            mixDesignId = state.selectedMixDesign?.id,
            initialDryWeight = state.initialDryWeight.toDoubleOrNull() ?: 0.0,
            washingLoss = state.washingLoss.toDoubleOrNull() ?: 0.0
        )
        val entries = state.sieves.map { s ->
            AsphaltExtractionSieveEntry(
                testId = state.testId, sieveId = s.id,
                sieveName = s.name, sieveSizeMm = s.sizeMm,
                retainedWeight = s.retainedWeight.toDoubleOrNull() ?: 0.0
            )
        }

        executeSave(test) { report ->
            asphaltRepository.saveExtractionSievingTest(report, entries)
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val state = _uiState.value
                val test = AsphaltExtractionSievingTest(
                    testId = state.testId, userId = currentUserId,
                    boreholeId = state.boreholeId, testInfo = state.testInfo,
                    extractionTestId = state.selectedExtraction?.testId,
                    mixDesignId = state.selectedMixDesign?.id,
                    initialDryWeight = state.initialDryWeight.toDoubleOrNull() ?: 0.0,
                    washingLoss = state.washingLoss.toDoubleOrNull() ?: 0.0
                )
                val entries = state.sieves.map { s ->
                    AsphaltExtractionSieveEntry(
                        testId = state.testId, sieveId = s.id,
                        sieveName = s.name, sieveSizeMm = s.sizeMm,
                        retainedWeight = s.retainedWeight.toDoubleOrNull() ?: 0.0
                    )
                }
                
                val borehole = safeBoreholeId?.let { projectDao.getBoreholeById(it, currentUserId).firstOrNull() }
                val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).firstOrNull() }
                
                val finalBorehole = borehole ?: Borehole(
                    boreholeId = state.testId, userId = currentUserId, projectId = "none", boreholeName = state.testInfo.boreholeNo,
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = "none", userId = currentUserId, projectName = state.testInfo.projectName,
                    clientName = "Unknown", location = null
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                // Fetch linked extraction if exists
                val extraction = state.selectedExtraction ?: state.selectedExtraction?.testId?.let { id ->
                    asphaltRepository.getAllExtractions(currentUserId).firstOrNull()?.find { it.testId == id }
                }

                val tempFile = File(activity.cacheDir, "Asphalt_Sieve_${state.testId}.pdf")
                
                withContext(Dispatchers.IO) {
                    pdfRenderer.generate(
                        finalProject, finalBorehole, 
                        extraction ?: AsphaltExtractionTest(testInfo = state.testInfo, boreholeId = state.boreholeId), 
                        test, entries, profile, null, tempFile
                    )
                }
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Extraction_Gradation_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    onComplete(publicUri)
                    _userMessage.emit("Gradation Report Exported")
                } else {
                    onComplete(null)
                }
            } catch (e: Exception) {
                _userMessage.emit("Export Error: ${e.localizedMessage}")
                onComplete(null)
            } finally {
                _uiState.update { it.copy(isExporting = false) }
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

    override fun createSummary(report: AsphaltExtractionSievingTest): ReportSummary {
        return createReportSummary(
            report.testId, "EXTRACTED_SIEVE", report.testInfo.sampleNo, report.testInfo.testDate,
            "Linked to: ${report.extractionTestId ?: "None"}",
            report.boreholeId
        )
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId,
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId,
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }
}
