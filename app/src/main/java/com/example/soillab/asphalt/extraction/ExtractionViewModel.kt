package com.example.soillab.asphalt.extraction

import android.app.Activity
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.repo.AsphaltRepository
import com.example.soillab.asphalt.reporting.ExtractionPdfRenderer
import com.example.soillab.data.*
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.util.FileOpener
import com.example.soillab.util.RewardedAdManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class ExtractionUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    // Detailed Test Data
    val initialWeight: String = "1500.0", // W1
    val waterWeight: String = "0.0", // W2
    val dryAggregateWeight: String = "", // W3 (Recov. Agg)
    val recoveredFinesWeight: String = "0.0", // W4 (Filler)
    val filterWeight: String = "0.0", // Centrifuge Filler
    val calibrationFactor: String = "0.0", // Ignition Correction
    
    val extractionMethod: String = "Method A (Centrifuge)", // or "Ignition Oven"
    val useAggregateBasis: Boolean = false,
    
    val bitumenContent: Double = 0.0,
    val bitumenContentAltBasis: Double = 0.0,
    val isPassing: Boolean = true,
    val complianceMsg: String = "",
    val aiAnalysis: String = "",
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class ExtractionViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: ExtractionPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltExtractionTest, ExtractionUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(ExtractionUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
        loadMixDesigns()
    }

    private fun loadMixDesigns() {
        asphaltRepository.getAllMixDesigns(currentUserId)
            .onEach { designs -> _uiState.update { it.copy(availableMixDesigns = designs) } }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                _uiState.update { it.copy(testInfo = createNewTestInfo("EXTRACTION_TEST"), isLoading = false) }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getAllExtractions(currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            initialWeight = test.initialSampleWeight.toString(),
                            waterWeight = test.waterWeight.toString(),
                            dryAggregateWeight = test.dryAggregateWeight.toString(),
                            recoveredFinesWeight = test.recoveredFinesWeight.toString(),
                            extractionMethod = test.extractionMethod,
                            useAggregateBasis = test.useAggregateBasis,
                            bitumenContent = test.bitumenContentCalculated,
                            isLoading = false
                        )
                    }
                    calculate()
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onWeightUpdate(
        w1: String? = null,
        w2: String? = null,
        w3: String? = null,
        w4: String? = null,
        filter: String? = null,
        calib: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                initialWeight = w1 ?: state.initialWeight,
                waterWeight = w2 ?: state.waterWeight,
                dryAggregateWeight = w3 ?: state.dryAggregateWeight,
                recoveredFinesWeight = w4 ?: state.recoveredFinesWeight,
                filterWeight = filter ?: state.filterWeight,
                calibrationFactor = calib ?: state.calibrationFactor
            )
        }
        calculate()
    }

    fun onBasisChanged(useAggregate: Boolean) {
        _uiState.update { it.copy(useAggregateBasis = useAggregate) }
        calculate()
    }

    fun onMethodChanged(v: String) {
        _uiState.update { it.copy(extractionMethod = v) }
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val w1 = state.initialWeight.toDoubleOrNull() ?: 0.0
        val w2 = state.waterWeight.toDoubleOrNull() ?: 0.0
        val w3 = state.dryAggregateWeight.toDoubleOrNull() ?: 0.0
        val w4 = state.recoveredFinesWeight.toDoubleOrNull() ?: 0.0
        val filter = state.filterWeight.toDoubleOrNull() ?: 0.0
        val calib = state.calibrationFactor.toDoubleOrNull() ?: 0.0
        
        val bitumenMain = if (state.extractionMethod == "Ignition Oven") {
            AsphaltVolumetricLogic.calculateIgnitionExtraction(w1, w3, calib)
        } else {
            AsphaltVolumetricLogic.calculateCentrifugePb(w1, w3, filter + w4, state.useAggregateBasis)
        }
        
        val bitumenAlt = AsphaltVolumetricLogic.calculateCentrifugePb(w1, w3, filter + w4, !state.useAggregateBasis)

        val targetPb = state.selectedMixDesign?.targetAsphaltContent ?: 0.0
        val compliance = if (targetPb > 0) {
            AsphaltVolumetricLogic.analyzeBitumenCompliance(bitumenMain, targetPb)
        } else true to ""

        val aiAnalysis = AsphaltAiAnalyzer.analyzeExtraction(
            bitumenPercent = bitumenMain,
            targetBitumen = state.selectedMixDesign?.targetAsphaltContent,
            mixType = state.selectedMixDesign?.name ?: "Field Mix"
        )

        _uiState.update { it.copy(
            bitumenContent = bitumenMain, 
            bitumenContentAltBasis = bitumenAlt, 
            isPassing = compliance.first,
            complianceMsg = compliance.second,
            aiAnalysis = aiAnalysis
        ) }
    }

    fun loadExample() {
        _uiState.update { 
            it.copy(
                initialWeight = "1500.0", 
                waterWeight = "5.2",
                dryAggregateWeight = "1425.5",
                recoveredFinesWeight = "2.1"
            ) 
        }
        calculate()
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltExtractionTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        initialSampleWeight = state.initialWeight.toDoubleOrNull() ?: 0.0,
                        waterWeight = state.waterWeight.toDoubleOrNull() ?: 0.0,
                        dryAggregateWeight = state.dryAggregateWeight.toDoubleOrNull() ?: 0.0,
                        recoveredFinesWeight = state.recoveredFinesWeight.toDoubleOrNull() ?: 0.0,
                        extractionMethod = state.extractionMethod,
                        useAggregateBasis = state.useAggregateBasis,
                        bitumenContentCalculated = state.bitumenContent
                    )
                    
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
                    val user = null // UserProfile fetch is async, use profile context instead for now
                    
                    // Fetch linked gradation if exists
                    val sieving = asphaltRepository.getExtractionSievingTests(finalBorehole.boreholeId, currentUserId).firstOrNull()
                        ?.find { it.extractionTestId == state.testId }
                    val entries = if (sieving != null) asphaltRepository.getExtractionSieveEntries(sieving.testId) else emptyList()

                    val tempFile = File(activity.cacheDir, "Extraction_${state.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generate(finalProject, finalBorehole, test, sieving, entries, profile, user, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Extraction_Report_${state.testInfo.sampleNo}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("Extraction Report Exported")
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
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltExtractionTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            initialSampleWeight = state.initialWeight.toDoubleOrNull() ?: 0.0,
            waterWeight = state.waterWeight.toDoubleOrNull() ?: 0.0,
            dryAggregateWeight = state.dryAggregateWeight.toDoubleOrNull() ?: 0.0,
            recoveredFinesWeight = state.recoveredFinesWeight.toDoubleOrNull() ?: 0.0,
            filterWeight = state.filterWeight.toDoubleOrNull() ?: 0.0,
            calibrationFactor = state.calibrationFactor.toDoubleOrNull() ?: 0.0,
            extractionMethod = state.extractionMethod,
            useAggregateBasis = state.useAggregateBasis,
            bitumenContentCalculated = state.bitumenContent,
            targetPb = state.selectedMixDesign?.targetAsphaltContent ?: 0.0
        )
        executeSave(test) { report ->
            asphaltRepository.saveExtractionTest(report)
            _userMessage.emit(context.getString(R.string.success_report_saved))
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

    fun onMixDesignSelected(design: AsphaltMixDesign?) {
        _uiState.update { it.copy(selectedMixDesign = design) }
        calculate()
    }

    override fun createSummary(report: AsphaltExtractionTest): ReportSummary {
        val basisText = if (report.useAggregateBasis) "Agg. Basis" else "Total Mix"
        return createReportSummary(
            report.testId, "EXTRACTION_TEST", report.testInfo.sampleNo, report.testInfo.testDate, 
            "Bitumen: ${String.format(Locale.US, "%.2f%%", _uiState.value.bitumenContent)} ($basisText)", 
            report.boreholeId
        )
    }
}
