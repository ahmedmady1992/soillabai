package com.example.soillab.asphalt.marshall

import android.app.Activity
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.repo.AsphaltRepository
import com.example.soillab.asphalt.reporting.MarshallDesignPdfRenderer
import com.example.soillab.data.*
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

data class MarshallDesignPointUiModel(
    val acPercent: String,
    val specimens: List<MarshallSpecimenUiModel> = listOf(
        MarshallSpecimenUiModel(),
        MarshallSpecimenUiModel(),
        MarshallSpecimenUiModel()
    ),
    val avgResult: MarshallResult = MarshallResult()
)

data class MarshallDesignUiState(
    val designId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val points: List<MarshallDesignPointUiModel> = listOf(
        MarshallDesignPointUiModel("4.0"),
        MarshallDesignPointUiModel("4.5"),
        MarshallDesignPointUiModel("5.0"),
        MarshallDesignPointUiModel("5.5"),
        MarshallDesignPointUiModel("6.0")
    ),
    
    val optimumAsphaltContent: Double = 0.0,
    val resultAtOac: MarshallResult? = null,
    val binderReplacementRatio: Double = 0.0,
    val useRap: Boolean = false,
    val rapPercent: String = "0.0",
    val rapBinderContent: String = "0.0",
    val mixingTemp: String = "160",
    val compactionTemp: String = "145",
    val trafficCategory: String = "Heavy",
    val designProgress: Float = 0f,
    val alerts: List<String> = emptyList(),
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

@HiltViewModel
class MarshallDesignViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileRepository: com.example.soillab.repository.ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: MarshallDesignPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltMarshallDesign, MarshallDesignUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(MarshallDesignUiState())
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
                _uiState.update { it.copy(
                    testInfo = createNewTestInfo("MARSHALL_DESIGN"),
                    isLoading = false
                ) }
            } else {
                val designs = asphaltRepository.getMarshallDesigns(boreholeId, currentUserId).firstOrNull()
                val design = designs?.find { it.designId == reportId }
                if (design != null) {
                    val points = asphaltRepository.getTestsForDesign(design.designId)
                    val uiPoints = points.map { test ->
                        val entities = asphaltRepository.getSpecimensForTest(test.testId)
                        val specimens = entities.map { e ->
                            MarshallSpecimenUiModel(
                                air = e.weightInAir.toString(),
                                water = e.weightInWater.toString(),
                                ssd = e.weightSSD.toString(),
                                stab = e.stabilityRaw.toString(),
                                flow = e.flowRaw.toString(),
                                thickness = e.thicknessMm.toString()
                            )
                        }
                        MarshallDesignPointUiModel(
                            acPercent = test.asphaltContent.toString(),
                            specimens = specimens
                        )
                    }
                    _uiState.update { it.copy(
                        designId = design.designId,
                        boreholeId = design.boreholeId,
                        testInfo = design.testInfo,
                        mixingTemp = design.mixingTemp.toString(),
                        compactionTemp = design.compactionTemp.toString(),
                        useRap = design.useRap,
                        rapPercent = design.rapPercent.toString(),
                        rapBinderContent = design.rapBinderContent.toString(),
                        points = uiPoints.ifEmpty { it.points },
                        isLoading = false
                    ) }
                    calculateDesign()
                }
            }
        }
    }

    fun onPointUpdate(index: Int, updated: MarshallDesignPointUiModel) {
        _uiState.update { state ->
            val newList = state.points.toMutableList()
            newList[index] = updated
            state.copy(points = newList)
        }
        calculateDesign()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun onTrafficCategoryChange(category: String) {
        _uiState.update { it.copy(trafficCategory = category) }
        calculateDesign()
    }

    fun onTemperatureChange(mixing: String? = null, compaction: String? = null) {
        _uiState.update { state ->
            state.copy(
                mixingTemp = mixing ?: state.mixingTemp,
                compactionTemp = compaction ?: state.compactionTemp
            )
        }
    }

    fun onRapUpdate(use: Boolean? = null, percent: String? = null, binder: String? = null) {
        _uiState.update { state ->
            state.copy(
                useRap = use ?: state.useRap,
                rapPercent = percent ?: state.rapPercent,
                rapBinderContent = binder ?: state.rapBinderContent
            )
        }
        calculateDesign()
    }

    fun loadExample() {
        val example = com.example.soillab.util.ExampleDataGenerator.generateMarshallDesignExample()
        val uiPoints = example.points.map { p ->
            val specimens = p.specimens.map { s ->
                MarshallSpecimenUiModel(
                    air = s.air,
                    ssd = s.ssd,
                    water = s.water,
                    stab = s.stability,
                    flow = s.flow,
                    thickness = s.thickness
                )
            }
            MarshallDesignPointUiModel(
                acPercent = p.asphaltContent,
                specimens = specimens
            )
        }
        _uiState.update { 
            it.copy(
                trafficCategory = example.trafficCategory,
                mixingTemp = example.mixingTemp,
                compactionTemp = example.compactionTemp,
                points = uiPoints
            )
        }
        calculateDesign()
    }

    private fun calculateDesign() {
        val state = _uiState.value
        val gmmReference = state.selectedMixDesign?.targetGmm ?: 2.450
        val gsb = state.selectedMixDesign?.gsb ?: 2.650
        
        val updatedPoints = state.points.map { p ->
            val calculatedSpecimens = p.specimens.map { s ->
                val air = s.air.toDoubleOrNull() ?: 0.0
                val water = s.water.toDoubleOrNull() ?: 0.0
                val ssd = s.ssd.toDoubleOrNull() ?: 0.0
                val thick = s.thickness.toDoubleOrNull() ?: 63.5
                val rawStab = s.stab.toDoubleOrNull() ?: 0.0
                
                val gmb = AsphaltVolumetricLogic.calculateGmb(air, water, ssd)
                val corrFactor = AsphaltVolumetricLogic.getMarshallCorrectionFactor(thick)
                val corrStab = rawStab * corrFactor
                
                s.copy(gmb = gmb, correctedStability = corrStab)
            }
            
            val avgGmb = calculatedSpecimens.filter { it.gmb > 0 }.map { it.gmb }.average().takeIf { !it.isNaN() } ?: 0.0
            val avgStab = calculatedSpecimens.filter { it.correctedStability > 0 }.map { it.correctedStability }.average().takeIf { !it.isNaN() } ?: 0.0
            val avgFlow = calculatedSpecimens.filter { (it.flow.toDoubleOrNull() ?: 0.0) > 0 }.map { it.flow.toDouble() }.average().takeIf { !it.isNaN() } ?: 0.0
            
            val ac = p.acPercent.toDoubleOrNull() ?: 0.0
            val volumetrics = AsphaltVolumetricLogic.calculateVolumetrics(avgGmb, gmmReference, gsb, ac)
            val mq = AsphaltVolumetricLogic.calculateMarshallQuotient(avgStab, avgFlow)
            
            p.copy(
                specimens = calculatedSpecimens,
                avgResult = MarshallResult(
                    gmb = avgGmb,
                    vtm = volumetrics.first,
                    vma = volumetrics.second,
                    vfa = volumetrics.third,
                    correctedStability = avgStab,
                    flow = avgFlow,
                    marshallQuotient = mq
                )
            )
        }

        // --- OAC POLYNOMIAL REGRESSION ENGINE ---
        val validPoints = updatedPoints.filter { it.avgResult.gmb > 0 && it.avgResult.vtm > 0 }
            .sortedBy { it.acPercent.toDoubleOrNull() ?: 0.0 }
            
        var suggestedOac = 0.0
        val activeAlerts = mutableListOf<String>()

        if (validPoints.size >= 3) {
            val x = validPoints.map { it.acPercent.toDouble() }
            val y = validPoints.map { it.avgResult.vtm }
            
            val (a, b, c) = AsphaltVolumetricLogic.fitPolynomial(x, y)
            if (a != 0.0 || b != 0.0) {
                // Find OAC where y = 4.0
                suggestedOac = AsphaltVolumetricLogic.solveForX(a, b, c, 4.0, x.first(), x.last())
                if (suggestedOac > 0) {
                    activeAlerts.add(context.getString(R.string.msg_oac_regression))
                } else {
                    activeAlerts.add(context.getString(R.string.msg_oac_range_warning))
                }
            }
        } else if (validPoints.size == 2) {
            // Fallback to linear for exactly 2 points
            val p1 = validPoints[0]; val p2 = validPoints[1]
            val v1 = p1.avgResult.vtm; val v2 = p2.avgResult.vtm
            val ac1 = p1.acPercent.toDouble(); val ac2 = p2.acPercent.toDouble()
            
            if (4.0 in v2..v1 || 4.0 in v1..v2) {
                suggestedOac = ac1 + (4.0 - v1) * (ac2 - ac1) / (v2 - v1)
                activeAlerts.add(context.getString(R.string.msg_oac_linear))
            }
        }

        // --- PROGRESS CALCULATION ---
        val progress = validPoints.size / 5f

        // --- RAP CALCULATION (Binder Replacement Ratio) ---
        var brr = 0.0
        if (state.useRap && suggestedOac > 0) {
            val rp = state.rapPercent.toDoubleOrNull() ?: 0.0
            val rb = state.rapBinderContent.toDoubleOrNull() ?: 0.0
            brr = (rp * (rb / 100.0)) / (suggestedOac / 100.0)
            
            if (brr > 25.0) {
                activeAlerts.add(context.getString(R.string.msg_brr_warning, brr))
            }
        }

        // --- INTERPOLATE OTHER PROPERTIES AT OAC ---
        var resultAtOac: MarshallResult? = null
        if (suggestedOac > 0 && validPoints.size >= 2) {
            val acs = validPoints.map { it.acPercent.toDouble() }
            
            // Utility to interpolate property at OAC
            fun interpolateProperty(propValues: List<Double>): Double {
                val (a, b, c) = AsphaltVolumetricLogic.fitPolynomial(acs, propValues)
                return if (a != 0.0 || b != 0.0) {
                    a * suggestedOac * suggestedOac + b * suggestedOac + c
                } else {
                    // Simple linear interpolation fallback
                    val idx = acs.mapIndexed { index, value -> value to index }.firstOrNull { it.first >= suggestedOac }?.second ?: acs.lastIndex
                    if (idx == 0) propValues.first()
                    else {
                        val x0 = acs[idx-1]; val x1 = acs[idx]
                        val y0 = propValues[idx-1]; val y1 = propValues[idx]
                        y0 + (suggestedOac - x0) * (y1 - y0) / (x1 - x0)
                    }
                }
            }

            resultAtOac = MarshallResult(
                gmb = interpolateProperty(validPoints.map { it.avgResult.gmb }),
                vtm = 4.0,
                vma = interpolateProperty(validPoints.map { it.avgResult.vma }.map { if(it == 0.0) 15.0 else it }),
                vfa = interpolateProperty(validPoints.map { it.avgResult.vfa }.map { if(it == 0.0) 70.0 else it }),
                correctedStability = interpolateProperty(validPoints.map { it.avgResult.correctedStability }.map { if(it == 0.0) 10.5 else it }),
                flow = interpolateProperty(validPoints.map { it.avgResult.flow }.map { if(it == 0.0) 3.2 else it }),
                isPassingJmf = true
            )
        }

        _uiState.update { it.copy(
            points = updatedPoints, 
            optimumAsphaltContent = suggestedOac,
            resultAtOac = resultAtOac,
            binderReplacementRatio = brr,
            designProgress = progress,
            alerts = activeAlerts,
            aiAnalysis = if(suggestedOac > 0) context.getString(R.string.msg_oac_determined, suggestedOac) else ""
        ) }
    }

    fun saveReport() {
        val state = _uiState.value
        val design = AsphaltMarshallDesign(
            designId = state.designId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            mixingTemp = state.mixingTemp.toDoubleOrNull() ?: 160.0,
            compactionTemp = state.compactionTemp.toDoubleOrNull() ?: 145.0,
            trafficCategory = state.trafficCategory,
            useRap = state.useRap,
            rapPercent = state.rapPercent.toDoubleOrNull() ?: 0.0,
            rapBinderContent = state.rapBinderContent.toDoubleOrNull() ?: 0.0
        )
        
        executeSave(design) { report ->
            asphaltRepository.saveMarshallDesign(report)
            state.points.forEach { p ->
                val test = AsphaltMarshallTest(
                    testId = UUID.randomUUID().toString(), // Ensure new ID for each save to avoid collisions
                    marshallDesignId = state.designId,
                    userId = currentUserId,
                    boreholeId = state.boreholeId,
                    testInfo = createNewTestInfo("${state.testInfo.sampleNo}-AC${p.acPercent}").apply {
                        projectName = state.testInfo.projectName
                        clientName = state.testInfo.clientName
                        location = state.testInfo.location
                        description = "Point AC ${p.acPercent}% for Design ${state.testInfo.sampleNo}"
                    },
                    asphaltContent = p.acPercent.toDoubleOrNull() ?: 0.0
                )
                val specimens = p.specimens.mapIndexed { idx, s ->
                    MarshallSpecimenEntity(
                        testId = test.testId, specimenIndex = idx + 1,
                        weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                        weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                        weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                        thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                        stabilityRaw = s.stab.toDoubleOrNull() ?: 0.0,
                        flowRaw = s.flow.toDoubleOrNull() ?: 0.0
                    )
                }
                asphaltRepository.saveMarshallTest(test, specimens)
            }
            
            // Explicitly force a UI message
            viewModelScope.launch {
                _userMessage.emit("Design and child points saved successfully")
            }
        }
    }

    override fun createSummary(report: AsphaltMarshallDesign): ReportSummary {
        return createReportSummary(
            report.designId, "MARSHALL_DESIGN", report.testInfo.sampleNo, report.testInfo.testDate,
            "Marshall Design: OAC suggestion ${String.format(Locale.US, "%.2f", _uiState.value.optimumAsphaltContent)}%",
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

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                
                // Result check
                if (state.optimumAsphaltContent <= 0) {
                    launch(Dispatchers.Main) {
                        _userMessage.emit(context.getString(R.string.complete_3_points_msg))
                        onError(context.getString(R.string.error_fill_info_and_compute_short))
                    }
                    return@launch
                }

                val borehole = safeBoreholeId?.let { projectDao.getBoreholeById(it, currentUserId).firstOrNull() }
                val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).firstOrNull() }
                
                val finalBorehole = borehole ?: Borehole(
                    boreholeId = state.designId, userId = currentUserId, projectId = "none", boreholeName = state.testInfo.boreholeNo,
                    depth = null, latitude = null, longitude = null
                )
                val finalProject = project ?: Project(
                    id = "none", userId = currentUserId, projectName = state.testInfo.projectName,
                    clientName = "Unknown", location = null
                )

                val design = AsphaltMarshallDesign(
                    designId = state.designId, userId = currentUserId,
                    boreholeId = state.boreholeId, testInfo = state.testInfo,
                    trafficCategory = state.trafficCategory
                )

                val pointsData = state.points.filter { p -> p.specimens.any { s -> s.air.isNotBlank() } }.map { p ->
                    val test = AsphaltMarshallTest(
                        asphaltContent = p.acPercent.toDoubleOrNull() ?: 0.0,
                        testInfo = createNewTestInfo("${state.testInfo.sampleNo}-AC${p.acPercent}").apply {
                            projectName = state.testInfo.projectName
                            clientName = state.testInfo.clientName
                            location = state.testInfo.location
                        }
                    )
                    val specimens = p.specimens.mapIndexed { idx, s ->
                        MarshallSpecimenEntity(
                            testId = "", specimenIndex = idx + 1,
                            weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                            weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                            weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                            thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                            stabilityRaw = s.stab.toDoubleOrNull() ?: 0.0,
                            flowRaw = s.flow.toDoubleOrNull() ?: 0.0
                        )
                    }
                    test to specimens
                }

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                val tempFile = File(context.cacheDir, "Marshall_Design_${state.designId}.pdf")
                
                val gmm = state.selectedMixDesign?.targetGmm ?: 2.450
                val gsb = state.selectedMixDesign?.gsb ?: 2.650

                pdfRenderer.generate(
                    finalProject, finalBorehole, design, pointsData,
                    gmm, gsb,
                    state.optimumAsphaltContent, state.resultAtOac,
                    profile, userProfile, tempFile
                )
                
                val publicUri = saveFileToPublicDownloads(tempFile, "Marshall_Design_${state.testInfo.sampleNo}.pdf")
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
            if (true) { // Build.VERSION.SDK_INT >= 29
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
