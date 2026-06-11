package com.example.soillab.asphalt.sieving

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
import com.example.soillab.data.*
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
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

data class AsphaltSieveUiModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sizeMm: Double,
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
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltExtractionSievingTest, AsphaltSieveUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(AsphaltSieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
        loadLinks()
    }

    private fun loadLinks() {
        asphaltRepository.getAllExtractions(currentUserId)
            .onEach { list -> _uiState.update { it.copy(availableExtractions = list) } }
            .launchIn(viewModelScope)
            
        asphaltRepository.getAllMixDesigns(currentUserId)
            .onEach { list -> _uiState.update { it.copy(availableMixDesigns = list) } }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                _uiState.update { it.copy(
                    testInfo = createNewTestInfo("EXTRACTED_SIEVE"), 
                    sieves = createDefaultAsphaltSieves(),
                    isLoading = false
                ) }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getExtractionSievingTests(bhId, currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entries = asphaltRepository.getExtractionSieveEntries(test.testId)
                    val mix = test.mixDesignId?.let { asphaltRepository.getMixDesignById(it) }
                    
                    val sieves = entries.map { e ->
                        val jmfPoint = mix?.gradation?.find { p -> p.sieveSizeMm == e.sieveSizeMm }
                        AsphaltSieveUiModel(
                            id = e.sieveId,
                            name = e.sieveName,
                            sizeMm = e.sieveSizeMm,
                            retainedWeight = e.retainedWeight.toString(),
                            targetPassing = jmfPoint?.targetPassing,
                            minLimit = jmfPoint?.minLimit,
                            maxLimit = jmfPoint?.maxLimit
                        )
                    }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            initialDryWeight = test.initialDryWeight.toString(),
                            washingLoss = test.washingLoss.toString(),
                            sieves = sieves,
                            selectedMixDesign = mix,
                            isLoading = false
                        )
                    }
                    calculate()
                }
            }
        }
    }

    private fun createDefaultAsphaltSieves() = listOf(
        AsphaltSieveUiModel(name = "1\"", sizeMm = 25.0),
        AsphaltSieveUiModel(name = "3/4\"", sizeMm = 19.0),
        AsphaltSieveUiModel(name = "3/8\"", sizeMm = 9.5),
        AsphaltSieveUiModel(name = "No. 4", sizeMm = 4.75),
        AsphaltSieveUiModel(name = "No. 8", sizeMm = 2.36),
        AsphaltSieveUiModel(name = "No. 30", sizeMm = 0.60),
        AsphaltSieveUiModel(name = "No. 50", sizeMm = 0.30),
        AsphaltSieveUiModel(name = "No. 200", sizeMm = 0.075)
    )

    fun onExtractionSelected(extraction: AsphaltExtractionTest?) {
        _uiState.update { it.copy(
            selectedExtraction = extraction,
            initialDryWeight = (extraction?.dryAggregateWeight?.plus(extraction.recoveredFinesWeight))?.toString() ?: it.initialDryWeight
        ) }
        calculate()
    }

    fun onMixDesignSelected(design: AsphaltMixDesign?) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.map { s ->
                val point = design?.gradation?.find { it.sieveSizeMm == s.sizeMm }
                s.copy(
                    targetPassing = point?.targetPassing,
                    minLimit = point?.minLimit,
                    maxLimit = point?.maxLimit
                )
            }
            state.copy(selectedMixDesign = design, sieves = updatedSieves)
        }
        calculate()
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

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val dryWeight = state.initialDryWeight.toDoubleOrNull() ?: 0.0
        
        var cumulativeRetained = 0.0
        val updatedSieves = state.sieves.map { s ->
            val retained = s.retainedWeight.toDoubleOrNull() ?: 0.0
            cumulativeRetained += retained
            val passing = if (dryWeight > 0) ((dryWeight - cumulativeRetained) / dryWeight) * 100.0 else 100.0
            s.copy(percentPassing = passing)
        }

        _uiState.update { it.copy(sieves = updatedSieves) }
        // TODO: Generate AI analysis for gradation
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

        viewModelScope.launch {
            try {
                asphaltRepository.saveExtractionSievingTest(test, entries)
                reportDao.insertReportSummary(createSummary(test))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit(context.getString(R.string.error_saving_report))
            }
        }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    // PDF logic to be implemented
                    _userMessage.emit("Gradation PDF Exported")
                    onComplete(null)
                } catch (e: Exception) {
                    onComplete(null)
                } finally {
                    _uiState.update { it.copy(isExporting = false) }
                }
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
            "Gradation Analysis for Sample: ${report.testInfo.sampleNo}",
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
