package com.example.soillab.asphalt.marshall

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
import com.example.soillab.data.*
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.util.ExampleDataGenerator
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

data class MarshallSpecimenUiModel(
    val id: String = UUID.randomUUID().toString(),
    val air: String = "",
    val water: String = "",
    val ssd: String = "",
    val stab: String = "",
    val flow: String = "",
    val thickness: String = "63.5",
    
    // Intermediate results for UI display
    val gmb: Double = 0.0,
    val correctedStability: Double = 0.0,
    val vtm: Double = 0.0
)

data class MarshallUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val asphaltContent: String = "4.5",
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val specimens: List<MarshallSpecimenUiModel> = listOf(MarshallSpecimenUiModel()),
    
    val result: MarshallResult = MarshallResult(),
    val aiAnalysis: String = "",
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class MarshallViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltMarshallTest, MarshallUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(MarshallUiState())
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
                val newInfo = createNewTestInfo("MARSHALL_TEST")
                _uiState.update { 
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = safeBoreholeId,
                        testInfo = newInfo,
                        isLoading = false,
                        specimens = listOf(MarshallSpecimenUiModel())
                    )
                }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getMarshallTests(bhId, currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entities = asphaltRepository.getSpecimensForTest(test.testId)
                    val specimens = entities.map { entity ->
                        MarshallSpecimenUiModel(
                            air = entity.weightInAir.toString(),
                            water = entity.weightInWater.toString(),
                            ssd = entity.weightSSD.toString(),
                            stab = entity.stabilityRaw.toString(),
                            flow = entity.flowRaw.toString(),
                            thickness = entity.thicknessMm.toString()
                        )
                    }.ifEmpty { listOf(MarshallSpecimenUiModel()) }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            asphaltContent = test.asphaltContent.toString(),
                            specimens = specimens,
                            isLoading = false
                        )
                    }
                    performCalculation()
                }
            }
        }
    }

    fun onAsphaltContentChange(v: String) { _uiState.update { it.copy(asphaltContent = v) }; performCalculation() }

    fun addSpecimen() {
        _uiState.update { it.copy(specimens = it.specimens + MarshallSpecimenUiModel()) }
    }

    fun removeSpecimen(id: String) {
        _uiState.update { it.copy(specimens = it.specimens.filter { s -> s.id != id }.ifEmpty { listOf(MarshallSpecimenUiModel()) }) }
        performCalculation()
    }

    fun onSpecimenUpdate(id: String, updated: MarshallSpecimenUiModel) {
        _uiState.update { state ->
            val newList = state.specimens.map { if (it.id == id) updated else it }
            state.copy(specimens = newList)
        }
        performCalculation()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun loadExample() {
        val example = ExampleDataGenerator.generateMarshallExample()
        val specimens = example.specimens.map { s ->
            MarshallSpecimenUiModel(
                air = s.air,
                ssd = s.ssd,
                water = s.water,
                stab = s.stability,
                flow = s.flow,
                thickness = s.thickness
            )
        }
        _uiState.update { 
            it.copy(
                asphaltContent = example.asphaltContent,
                specimens = specimens
            )
        }
        performCalculation()
    }

    private fun performCalculation() {
        val state = _uiState.value
        val gmm = state.selectedMixDesign?.targetGmm ?: 2.450
        val gsb = state.selectedMixDesign?.gsb ?: 2.650
        val targetAc = state.selectedMixDesign?.targetAsphaltContent ?: state.asphaltContent.toDoubleOrNull() ?: 4.5
        
        val updatedSpecimens = state.specimens.map { s ->
            val air = s.air.toDoubleOrNull() ?: 0.0
            val water = s.water.toDoubleOrNull() ?: 0.0
            val ssd = s.ssd.toDoubleOrNull() ?: 0.0
            val thick = s.thickness.toDoubleOrNull() ?: 63.5
            val rawStab = s.stab.toDoubleOrNull() ?: 0.0
            
            val gmb = AsphaltVolumetricLogic.calculateGmb(air, water, ssd)
            val corrFactor = AsphaltVolumetricLogic.getMarshallCorrectionFactor(thick)
            val corrStab = rawStab * corrFactor
            val vtm = if (gmb > 0) (1.0 - (gmb / gmm)) * 100.0 else 0.0
            
            s.copy(gmb = gmb, correctedStability = corrStab, vtm = vtm)
        }

        val avgGmb = updatedSpecimens.filter { it.gmb > 0 }.map { it.gmb }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgStab = updatedSpecimens.filter { it.correctedStability > 0 }.map { it.correctedStability }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgFlow = updatedSpecimens.filter { it.flow.toDoubleOrNull() ?: 0.0 > 0 }.map { it.flow.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgVtm = updatedSpecimens.filter { it.vtm > 0 }.map { it.vtm }.average().takeIf { !it.isNaN() } ?: 0.0

        // Calculate VMA/VFA using Gsb from JMF
        val volumetrics = AsphaltVolumetricLogic.calculateVolumetrics(avgGmb, gmm, gsb, targetAc)
        val avgVma = volumetrics.second
        val avgVfa = volumetrics.third

        val analysis = AsphaltAiAnalyzer.analyzeMarshall(
            stabilityKn = avgStab,
            flowMm = avgFlow,
            vtm = avgVtm,
            vma = avgVma, 
            vfa = avgVfa, 
            mixType = state.selectedMixDesign?.name ?: "Standard Mix"
        )
        
        _uiState.update { 
            it.copy(
                specimens = updatedSpecimens,
                result = it.result.copy(
                    gmb = avgGmb, 
                    correctedStability = avgStab, 
                    flow = avgFlow, 
                    vtm = avgVtm,
                    vma = avgVma,
                    vfa = avgVfa
                ),
                aiAnalysis = analysis
            )
        }
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltMarshallTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            asphaltContent = state.asphaltContent.toDoubleOrNull() ?: 0.0
        )
        val entities = state.specimens.mapIndexed { index, s ->
            MarshallSpecimenEntity(
                testId = state.testId, specimenIndex = index + 1,
                weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                stabilityRaw = s.stab.toDoubleOrNull() ?: 0.0,
                flowRaw = s.flow.toDoubleOrNull() ?: 0.0
            )
        }

        viewModelScope.launch {
            try {
                asphaltRepository.saveMarshallTest(test, entities)
                reportDao.insertReportSummary(createSummary(test))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("${context.getString(R.string.error_saving_report)}: ${e.localizedMessage}")
            }
        }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltMarshallTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        asphaltContent = state.asphaltContent.toDoubleOrNull() ?: 0.0
                    )
                    val entities = state.specimens.mapIndexed { index, s ->
                        MarshallSpecimenEntity(
                            testId = state.testId, specimenIndex = index + 1,
                            weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                            weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                            weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                            thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                            stabilityRaw = s.stab.toDoubleOrNull() ?: 0.0,
                            flowRaw = s.flow.toDoubleOrNull() ?: 0.0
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

                    val tempFile = File(activity.cacheDir, "Marshall_${test.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generateMarshallPdf(
                            finalProject, finalBorehole, test, entities, profile, null, tempFile
                        )
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Marshall_Report_${state.testInfo.sampleNo}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("Report Exported to Downloads")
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

    override fun createSummary(report: AsphaltMarshallTest): ReportSummary {
        val state = _uiState.value
        return createReportSummary(
            reportId = report.testId,
            testType = "MARSHALL_TEST",
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = "AC: ${report.asphaltContent}% | Stability: ${String.format(Locale.US, "%.2f", state.result.correctedStability)} kN",
            boreholeId = report.boreholeId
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
        performCalculation()
    }
}
