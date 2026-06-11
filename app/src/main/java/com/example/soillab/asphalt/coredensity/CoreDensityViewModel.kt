package com.example.soillab.asphalt.coredensity

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.repo.AsphaltRepository
import com.example.soillab.asphalt.reporting.AsphaltControlPdfRenderer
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class CoreSpecimenUiModel(
    val id: String = UUID.randomUUID().toString(),
    val location: String = "",
    val weightInAir: String = "",
    val weightSSD: String = "",
    val weightInWater: String = "",
    val thicknessMm: String = "",
    
    // Calculated
    val gmb: Double = 0.0,
    val compaction: Double = 0.0
)

data class CoreDensityUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val standardDensity: String = "2.350", // Target Marshall Density
    val layerName: String = "Wearing Course",
    val thicknessDesign: String = "50.0",
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val cores: List<CoreSpecimenUiModel> = listOf(CoreSpecimenUiModel()),
    
    val avgGmb: Double = 0.0,
    val avgCompaction: Double = 0.0,
    val avgThickness: Double = 0.0,
    val stdDev: Double = 0.0,
    val acceptanceStatus: LotAcceptanceStatus = LotAcceptanceStatus.NONE,
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

enum class LotAcceptanceStatus {
    NONE, PASS, PENALTY, REJECT
}

@HiltViewModel
class CoreDensityViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltControlPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltCoreDensityTest, CoreDensityUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(CoreDensityUiState())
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
                _uiState.update { it.copy(testInfo = createNewTestInfo("CORE_DENSITY"), isLoading = false) }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getCoreDensityTests(bhId, currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entities = asphaltRepository.getCoreSpecimens(test.testId)
                    val cores = entities.map { e ->
                        CoreSpecimenUiModel(
                            location = e.location,
                            weightInAir = e.weightInAir.toString(),
                            weightSSD = e.weightSSD.toString(),
                            weightInWater = e.weightInWater.toString(),
                            thicknessMm = e.thicknessMm.toString()
                        )
                    }.ifEmpty { listOf(CoreSpecimenUiModel()) }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            standardDensity = test.standardDensity.toString(),
                            layerName = test.layerName,
                            thicknessDesign = test.thicknessDesign.toString(),
                            cores = cores,
                            isLoading = false
                        )
                    }
                    calculate()
                }
            }
        }
    }

    fun onStandardDensityChange(v: String) { _uiState.update { it.copy(standardDensity = v) }; calculate() }
    fun onLayerNameChange(v: String) { _uiState.update { it.copy(layerName = v) } }
    fun onDesignThicknessChange(v: String) { _uiState.update { it.copy(thicknessDesign = v) } }

    fun addCore() {
        _uiState.update { it.copy(cores = it.cores + CoreSpecimenUiModel()) }
    }

    fun removeCore(id: String) {
        _uiState.update { it.copy(cores = it.cores.filter { c -> c.id != id }.ifEmpty { listOf(CoreSpecimenUiModel()) }) }
        calculate()
    }

    fun onCoreUpdate(id: String, updated: CoreSpecimenUiModel) {
        _uiState.update { state ->
            val newList = state.cores.map { if (it.id == id) updated else it }
            state.copy(cores = newList)
        }
        calculate()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val stdGmb = state.standardDensity.toDoubleOrNull() ?: 2.350
        
        val updatedCores = state.cores.map { c ->
            val air = c.weightInAir.toDoubleOrNull() ?: 0.0
            val ssd = c.weightSSD.toDoubleOrNull() ?: 0.0
            val water = c.weightInWater.toDoubleOrNull() ?: 0.0
            
            val gmb = com.example.soillab.asphalt.common.AsphaltVolumetricLogic.calculateGmb(air, water, ssd)
            val comp = if (stdGmb > 0) (gmb / stdGmb) * 100.0 else 0.0
            c.copy(gmb = gmb, compaction = comp)
        }

        val avgGmb = updatedCores.filter { it.gmb > 0 }.map { it.gmb }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgComp = if (stdGmb > 0) (avgGmb / stdGmb) * 100.0 else 0.0
        val avgThick = updatedCores.filter { (it.thicknessMm.toDoubleOrNull() ?: 0.0) > 0 }.map { it.thicknessMm.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0

        // Calculate Standard Deviation for Lot QC
        val validCompactions = updatedCores.filter { it.compaction > 0 }.map { it.compaction }
        val stdDevValue = if (validCompactions.size > 1) {
            val mean = validCompactions.average()
            Math.sqrt(validCompactions.sumOf { Math.pow(it - mean, 2.0) } / (validCompactions.size - 1))
        } else 0.0

        // Lot Acceptance Evaluation (Expert Geotechnical Logic)
        val status = when {
            updatedCores.isEmpty() -> LotAcceptanceStatus.NONE
            avgComp >= 97.0 && stdDevValue < 1.5 -> LotAcceptanceStatus.PASS
            avgComp < 92.0 -> LotAcceptanceStatus.REJECT
            else -> LotAcceptanceStatus.PENALTY // Avg 92-97 or inconsistent rolling (StdDev > 1.5)
        }

        val analysis = StringBuilder()
        if (avgComp > 0) {
            if (avgComp < 97.0) analysis.append("⚠️ LOW COMPACTION (${String.format(Locale.US, "%.1f", avgComp)}%): Field compaction is below typical requirement (97%). ")
            else analysis.append("✅ COMPACTION OK (${String.format(Locale.US, "%.1f", avgComp) } %): Degree of compaction meets standard quality requirements. ")
            
            if (stdDevValue > 1.5) {
                analysis.append("\n⚠️ HIGH VARIABILITY (σ=${String.format(Locale.US, "%.2f", stdDevValue)}%): Compaction is inconsistent across the lot. Check rolling pattern.")
            }
        }

        _uiState.update { 
            it.copy(
                cores = updatedCores,
                avgGmb = avgGmb,
                avgCompaction = avgComp,
                avgThickness = avgThick,
                stdDev = stdDevValue,
                acceptanceStatus = status,
                aiAnalysis = analysis.toString()
            )
        }
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltCoreDensityTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            standardDensity = state.standardDensity.toDoubleOrNull() ?: 2.350,
            layerName = state.layerName,
            thicknessDesign = state.thicknessDesign.toDoubleOrNull() ?: 50.0
        )
        val entities = state.cores.mapIndexed { idx, c ->
            CoreSpecimenEntity(
                testId = state.testId, coreId = idx + 1,
                location = c.location,
                weightInAir = c.weightInAir.toDoubleOrNull() ?: 0.0,
                weightSSD = c.weightSSD.toDoubleOrNull() ?: 0.0,
                weightInWater = c.weightInWater.toDoubleOrNull() ?: 0.0,
                thicknessMm = c.thicknessMm.toDoubleOrNull() ?: 0.0
            )
        }

        executeSave(test) { report ->
            asphaltRepository.saveCoreDensityTest(report, entities)
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltCoreDensityTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        standardDensity = state.standardDensity.toDoubleOrNull() ?: 2.350,
                        layerName = state.layerName,
                        thicknessDesign = state.thicknessDesign.toDoubleOrNull() ?: 50.0
                    )
                    val entities = state.cores.mapIndexed { idx, c ->
                        CoreSpecimenEntity(
                            testId = state.testId, coreId = idx + 1,
                            location = c.location,
                            weightInAir = c.weightInAir.toDoubleOrNull() ?: 0.0,
                            weightSSD = c.weightSSD.toDoubleOrNull() ?: 0.0,
                            weightInWater = c.weightInWater.toDoubleOrNull() ?: 0.0,
                            thicknessMm = c.thicknessMm.toDoubleOrNull() ?: 0.0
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
                    val tempFile = File(activity.cacheDir, "Core_${state.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generateCoreDensity(finalProject, finalBorehole, test, entities, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Core_Density_Report_${state.testInfo.sampleNo}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("Core Density Report Exported")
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

    override fun createSummary(report: AsphaltCoreDensityTest): ReportSummary {
        return createReportSummary(
            report.testId, "CORE_DENSITY", report.testInfo.sampleNo, report.testInfo.testDate,
            "Compaction: ${String.format(Locale.US, "%.1f%%", _uiState.value.avgCompaction)} | Layer: ${report.layerName}",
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

    fun onMixDesignSelected(design: AsphaltMixDesign?) {
        _uiState.update { it.copy(selectedMixDesign = design) }
    }
    
    fun loadExample() {
        val cores = List(3) { i ->
            CoreSpecimenUiModel(
                location = "Station ${100 + i*50}",
                weightInAir = (1100.0 + i*10).toString(),
                weightSSD = (1105.0 + i*10).toString(),
                weightInWater = (650.0 + i*5).toString(),
                thicknessMm = "52.0"
            )
        }
        _uiState.update { it.copy(cores = cores, standardDensity = "2.345", layerName = "Wearing Course (Type A)") }
        calculate()
    }
}
