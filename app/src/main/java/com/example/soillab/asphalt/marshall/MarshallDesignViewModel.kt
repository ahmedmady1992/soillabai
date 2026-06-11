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
    val isExporting: Boolean = false
)

@HiltViewModel
class MarshallDesignViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltMarshallDesign, MarshallDesignUiState>(savedStateHandle, userManager, projectDao, reportDao) {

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

    private fun calculateDesign() {
        val state = _uiState.value
        val gmmReference = state.selectedMixDesign?.targetGmm ?: 2.450
        
        val updatedPoints = state.points.map { p ->
            val calculatedSpecimens = p.specimens.map { s ->
                val air = s.air.toDoubleOrNull() ?: 0.0
                val water = s.water.toDoubleOrNull() ?: 0.0
                val ssd = s.ssd.toDoubleOrNull() ?: 0.0
                val gmb = AsphaltVolumetricLogic.calculateGmb(air, water, ssd)
                s.copy(gmb = gmb)
            }
            
            val avgGmb = calculatedSpecimens.filter { it.gmb > 0 }.map { it.gmb }.average().takeIf { !it.isNaN() } ?: 0.0
            val vtm = if (avgGmb > 0) (1.0 - (avgGmb / gmmReference)) * 100.0 else 0.0
            
            p.copy(
                specimens = calculatedSpecimens,
                avgResult = MarshallResult(gmb = avgGmb, vtm = vtm)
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
                    activeAlerts.add("OAC found at 4.0% VTM target via 2nd-Order Regression.")
                } else {
                    activeAlerts.add("Warning: Target 4.0% VTM is outside the regression range.")
                }
            }
        } else if (validPoints.size == 2) {
            // Fallback to linear for exactly 2 points
            val p1 = validPoints[0]; val p2 = validPoints[1]
            val v1 = p1.avgResult.vtm; val v2 = p2.avgResult.vtm
            val ac1 = p1.acPercent.toDouble(); val ac2 = p2.acPercent.toDouble()
            
            if (4.0 in v2..v1 || 4.0 in v1..v2) {
                suggestedOac = ac1 + (4.0 - v1) * (ac2 - ac1) / (v2 - v1)
                activeAlerts.add("OAC found via Linear Interpolation (3+ points required for Regression).")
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
                activeAlerts.add("Warning: Binder Replacement Ratio ($brr%) exceeds 25%. Grade bumping recommended.")
            }
        }

        _uiState.update { it.copy(
            points = updatedPoints, 
            optimumAsphaltContent = suggestedOac,
            binderReplacementRatio = brr,
            designProgress = progress,
            alerts = activeAlerts
        ) }
    }

    fun saveDesign() {
        val state = _uiState.value
        val design = AsphaltMarshallDesign(
            designId = state.designId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            mixingTemp = state.mixingTemp.toDoubleOrNull() ?: 160.0,
            compactionTemp = state.compactionTemp.toDoubleOrNull() ?: 145.0,
            useRap = state.useRap,
            rapPercent = state.rapPercent.toDoubleOrNull() ?: 0.0,
            rapBinderContent = state.rapBinderContent.toDoubleOrNull() ?: 0.0
        )
        
        viewModelScope.launch {
            try {
                asphaltRepository.saveMarshallDesign(design)
                state.points.forEach { p ->
                    val test = AsphaltMarshallTest(
                        marshallDesignId = state.designId,
                        userId = currentUserId,
                        boreholeId = state.boreholeId,
                        testInfo = state.testInfo.copy(sampleNo = "${state.testInfo.sampleNo}-AC${p.acPercent}"),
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
                reportDao.insertReportSummary(createSummary(design))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("Error Saving Design")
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

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        // Since this is a Design (5 points), we generate a specialized summary report
        // For now, let's implement the skeleton as we did in CoreDensity
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                _userMessage.emit("Exporting Marshall Design...")
                // Logic to generate specialized multi-point report
                // This will be expanded in Phase 5
                onComplete(null)
            } catch (e: Exception) {
                _userMessage.emit("Export Error: ${e.localizedMessage}")
                onComplete(null)
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }
}
