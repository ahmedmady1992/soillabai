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
import com.example.soillab.asphalt.reporting.MarshallTestPdfRenderer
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
    val volume: Double = 0.0,
    val gmb: Double = 0.0,
    val correctedStability: Double = 0.0,
    val stabilityKg: Double = 0.0,
    val vtm: Double = 0.0
)

data class MarshallUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val asphaltContent: String = "4.0",
    
    // Volumetric Constants
    val gsb: String = "2.650",
    val gb: String = "1.025",
    val gmmOverride: String = "0.0",
    val dialFactor: String = "101.97",
    
    // Plant Info
    val plantName: String = "",
    val loadNo: String = "",
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val specimens: List<MarshallSpecimenUiModel> = List(6) { MarshallSpecimenUiModel() },
    
    val result: MarshallResult = MarshallResult(),
    val aiAnalysis: String = "",
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class MarshallViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileRepository: com.example.soillab.repository.ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: MarshallTestPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltMarshallTest, MarshallUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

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
                    }.ifEmpty { List(6) { MarshallSpecimenUiModel() } }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            asphaltContent = test.asphaltContent.toString(),
                            gsb = test.gsb.toString(),
                            gb = test.gb.toString(),
                            gmmOverride = test.gmmOverride.toString(),
                            dialFactor = test.dialFactor.toString(),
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
    fun onGsbChange(v: String) { _uiState.update { it.copy(gsb = v) }; performCalculation() }
    fun onGbChange(v: String) { _uiState.update { it.copy(gb = v) }; performCalculation() }
    fun onGmmOverrideChange(v: String) { _uiState.update { it.copy(gmmOverride = v) }; performCalculation() }
    fun onDialFactorChange(v: String) { _uiState.update { it.copy(dialFactor = v) }; performCalculation() }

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
        }.toMutableList()
        // Ensure 6 slots
        while (specimens.size < 6) specimens.add(MarshallSpecimenUiModel())

        _uiState.update { 
            it.copy(
                asphaltContent = example.asphaltContent,
                specimens = specimens,
                // Match constants if it's the spreadsheet example (Pb=3.5)
                gsb = if(example.asphaltContent == "3.5") "2.596" else it.gsb,
                gb = if(example.asphaltContent == "3.5") "1.025" else it.gb,
                gmmOverride = if(example.asphaltContent == "3.5") "2.505" else it.gmmOverride
            )
        }
        performCalculation()
    }

    private fun performCalculation() {
        val state = _uiState.value
        val gmmRef = state.selectedMixDesign?.targetGmm ?: state.gmmOverride.toDoubleOrNull() ?: 2.450
        val gsb = state.selectedMixDesign?.gsb ?: state.gsb.toDoubleOrNull() ?: 2.650
        val gb = state.selectedMixDesign?.bitumenGs ?: state.gb.toDoubleOrNull() ?: 1.025
        val pb = state.asphaltContent.toDoubleOrNull() ?: 4.0
        val dialFactor = state.dialFactor.toDoubleOrNull() ?: 101.97
        
        val updatedSpecimens = state.specimens.map { s ->
            val air = s.air.toDoubleOrNull() ?: 0.0
            val water = s.water.toDoubleOrNull() ?: 0.0
            val ssd = s.ssd.toDoubleOrNull() ?: 0.0
            val thick = s.thickness.toDoubleOrNull() ?: 63.5
            val rawStabKn = s.stab.toDoubleOrNull() ?: 0.0
            
            val volume = ssd - water
            val gmb = if (volume > 0) air / volume else 0.0
            val corrFactor = AsphaltVolumetricLogic.getMarshallCorrectionFactor(thick)
            val corrStabKn = rawStabKn * corrFactor
            val stabKg = corrStabKn * dialFactor
            val vtm = if (gmb > 0 && gmmRef > 0) (1.0 - (gmb / gmmRef)) * 100.0 else 0.0
            
            s.copy(volume = volume, gmb = gmb, correctedStability = corrStabKn, stabilityKg = stabKg, vtm = vtm)
        }

        val avgGmb = updatedSpecimens.filter { it.gmb > 0 }.map { it.gmb }.average().takeIf { !it.isNaN() } ?: 0.0
        
        // Use comprehensive logic
        val fullRes = AsphaltVolumetricLogic.calculateDetailedVolumetrics(avgGmb, gmmRef, gsb, gb, pb)
        
        val avgStabKn = updatedSpecimens.filter { it.correctedStability > 0 }.map { it.correctedStability }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgStabKg = avgStabKn * dialFactor
        val avgFlow = updatedSpecimens.filter { it.flow.toDoubleOrNull() ?: 0.0 > 0 }.map { it.flow.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0
        val mq = AsphaltVolumetricLogic.calculateMarshallQuotient(avgStabKn, avgFlow)

        val analysis = AsphaltAiAnalyzer.analyzeMarshall(
            context = context,
            stabilityKn = avgStabKn,
            flowMm = avgFlow,
            vtm = fullRes.vtm,
            vma = fullRes.vma, 
            vfa = fullRes.vfa, 
            mixType = state.selectedMixDesign?.name ?: "Standard Mix"
        )
        
        _uiState.update { 
            it.copy(
                specimens = updatedSpecimens,
                result = fullRes.copy(
                    correctedStability = avgStabKn,
                    stabilityKg = avgStabKg,
                    flow = avgFlow, 
                    marshallQuotient = mq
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
            asphaltContent = state.asphaltContent.toDoubleOrNull() ?: 4.0,
            gsb = state.gsb.toDoubleOrNull() ?: 2.650,
            gb = state.gb.toDoubleOrNull() ?: 1.025,
            gmmOverride = state.gmmOverride.toDoubleOrNull() ?: 0.0,
            dialFactor = state.dialFactor.toDoubleOrNull() ?: 101.97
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

        executeSave(test) { report ->
            asphaltRepository.saveMarshallTest(report, entities)
            viewModelScope.launch {
                _userMessage.emit(context.getString(R.string.success_report_saved))
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                
                if (state.result.gmb <= 0) {
                    launch(Dispatchers.Main) {
                        _userMessage.emit(context.getString(R.string.enter_data_to_analyze))
                        onError(context.getString(R.string.error_fill_info_and_compute_short))
                    }
                    return@launch
                }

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
                val userProfile = profileRepository.userProfile.value

                val tempFile = File(context.cacheDir, "Marshall_${test.testId}.pdf")
                
                pdfRenderer.generate(
                    finalProject, finalBorehole, test, entities, profile, userProfile, tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Marshall_Report_${state.testInfo.sampleNo}.pdf")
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
