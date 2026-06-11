package com.example.soillab.asphalt.durability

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

data class TsrSpecimenUiModel(
    val id: String = UUID.randomUUID().toString(),
    val subset: String = "Dry",
    val air: String = "",
    val ssd: String = "",
    val water: String = "",
    val thickness: String = "63.5",
    val diameter: String = "101.6",
    val load: String = "",
    
    // Calculated
    val its: Double = 0.0,
    val saturation: Double = 0.0,
    val visualStripping: String = "0"
)

data class TsrUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val drySpecimens: List<TsrSpecimenUiModel> = List(3) { TsrSpecimenUiModel(subset = "Dry") },
    val wetSpecimens: List<TsrSpecimenUiModel> = List(3) { TsrSpecimenUiModel(subset = "Wet") },
    
    val avgItsDry: Double = 0.0,
    val avgItsWet: Double = 0.0,
    val tsrResult: Double = 0.0,
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

@HiltViewModel
class TsrViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltTsrTest, TsrUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(TsrUiState())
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
                _uiState.update { it.copy(testInfo = createNewTestInfo("TSR_TEST"), isLoading = false) }
            } else {
                val tests = asphaltRepository.getTsrTests(safeBoreholeId ?: "", currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entities = asphaltRepository.getTsrSpecimens(test.testId)
                    val dry = entities.filter { it.subset == "Dry" }.map { it.toUi() }
                    val wet = entities.filter { it.subset == "Wet" }.map { it.toUi() }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            drySpecimens = dry.ifEmpty { it.drySpecimens },
                            wetSpecimens = wet.ifEmpty { it.wetSpecimens },
                            isLoading = false
                        )
                    }
                    calculate()
                }
            }
        }
    }

    fun onSpecimenUpdate(index: Int, updated: TsrSpecimenUiModel, isWet: Boolean) {
        _uiState.update { state ->
            if (isWet) {
                val newList = state.wetSpecimens.toMutableList()
                newList[index] = updated
                state.copy(wetSpecimens = newList)
            } else {
                val newList = state.drySpecimens.toMutableList()
                newList[index] = updated
                state.copy(drySpecimens = newList)
            }
        }
        calculate()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val gmm = state.selectedMixDesign?.targetGmm ?: 2.450
        
        val calcSubset = { specimens: List<TsrSpecimenUiModel> ->
            specimens.map { s ->
                val p = s.load.toDoubleOrNull() ?: 0.0
                val t = s.thickness.toDoubleOrNull() ?: 63.5
                val d = s.diameter.toDoubleOrNull() ?: 101.6
                val its = AsphaltVolumetricLogic.calculateITS(p, t, d)
                
                val sat = if (s.subset == "Wet") {
                    val air = s.air.toDoubleOrNull() ?: 0.0
                    val ssd = s.ssd.toDoubleOrNull() ?: 0.0
                    val water = s.water.toDoubleOrNull() ?: 0.0
                    AsphaltVolumetricLogic.calculateSaturation(air, ssd, water, gmm)
                } else 0.0
                
                s.copy(its = its, saturation = sat)
            }
        }

        val updatedDry = calcSubset(state.drySpecimens)
        val updatedWet = calcSubset(state.wetSpecimens)

        val avgDry = updatedDry.filter { it.its > 0 }.map { it.its }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgWet = updatedWet.filter { it.its > 0 }.map { it.its }.average().takeIf { !it.isNaN() } ?: 0.0
        val tsr = if (avgDry > 0) (avgWet / avgDry) * 100.0 else 0.0

        val analysis = StringBuilder()
        if (tsr > 0) {
            analysis.append("Analysis: TSR is ${String.format(Locale.US, "%.1f", tsr)}%. ")
            analysis.append(if (tsr >= 80.0) "✅ PASS (≥80%)" else "❌ FAIL (<80% - Stripping Risk)")
            
            val avgSat = updatedWet.filter { it.saturation > 0 }.map { it.saturation }.average()
            if (!avgSat.isNaN() && (avgSat < 55.0 || avgSat > 80.0)) {
                analysis.append("\n⚠️ Warning: Avg Saturation (${String.format(Locale.US, "%.1f", avgSat)}%) is outside 55-80% required range.")
            }
        }

        _uiState.update { it.copy(drySpecimens = updatedDry, wetSpecimens = updatedWet, avgItsDry = avgDry, avgItsWet = avgWet, tsrResult = tsr, aiAnalysis = analysis.toString()) }
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltTsrTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            finalTsrPct = state.tsrResult
        )
        val entities = (state.drySpecimens + state.wetSpecimens).mapIndexed { idx, s ->
            AsphaltTsrSpecimen(
                testId = state.testId, specimenId = idx + 1, subset = s.subset,
                weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                diameterMm = s.diameter.toDoubleOrNull() ?: 101.6,
                peakLoadKn = s.load.toDoubleOrNull() ?: 0.0,
                itsCalculated = s.its,
                saturationPct = s.saturation,
                visualStrippingRating = s.visualStripping.toDoubleOrNull() ?: 0.0
            )
        }

        viewModelScope.launch {
            try {
                asphaltRepository.saveTsrTest(test, entities)
                reportDao.insertReportSummary(createSummary(test))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("Error Saving TSR")
            }
        }
    }

    override fun createSummary(report: AsphaltTsrTest): ReportSummary {
        return createReportSummary(
            report.testId, "TSR_TEST", report.testInfo.sampleNo, report.testInfo.testDate,
            "TSR Result: ${String.format(Locale.US, "%.1f", _uiState.value.tsrResult)}%",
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
        calculate()
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltTsrTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        finalTsrPct = state.tsrResult
                    )
                    val entities = (state.drySpecimens + state.wetSpecimens).mapIndexed { idx, s ->
                        AsphaltTsrSpecimen(
                            testId = state.testId, specimenId = idx + 1, subset = s.subset,
                            weightInAir = s.air.toDoubleOrNull() ?: 0.0,
                            weightSSD = s.ssd.toDoubleOrNull() ?: 0.0,
                            weightInWater = s.water.toDoubleOrNull() ?: 0.0,
                            thicknessMm = s.thickness.toDoubleOrNull() ?: 63.5,
                            diameterMm = s.diameter.toDoubleOrNull() ?: 101.6,
                            peakLoadKn = s.load.toDoubleOrNull() ?: 0.0,
                            itsCalculated = s.its,
                            saturationPct = s.saturation,
                            visualStrippingRating = s.visualStripping.toDoubleOrNull() ?: 0.0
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
                    val tempFile = File(activity.cacheDir, "TSR_${state.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generateTsrPdf(finalProject, finalBorehole, test, entities, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "TSR_Report_${state.testInfo.sampleNo}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("TSR Report Exported")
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

    private fun AsphaltTsrSpecimen.toUi() = TsrSpecimenUiModel(
        subset = subset,
        air = weightInAir.toString(),
        ssd = weightSSD.toString(),
        water = weightInWater.toString(),
        thickness = thicknessMm.toString(),
        diameter = diameterMm.toString(),
        load = peakLoadKn.toString(),
        its = itsCalculated,
        saturation = saturationPct,
        visualStripping = visualStrippingRating.toString()
    )
}
