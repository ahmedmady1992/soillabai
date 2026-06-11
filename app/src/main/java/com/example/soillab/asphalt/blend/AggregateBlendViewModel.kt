package com.example.soillab.asphalt.blend

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.reporting.AggregateBlendPdfRenderer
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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class BlendTrialUiModel(
    val gsbOd: String = "",
    val gsbSsd: String = "",
    val gsa: String = "",
    val absorption: String = ""
)

data class BlendBinUiModel(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val percentage: String = "0.0",
    val trials: List<BlendTrialUiModel> = listOf(BlendTrialUiModel()),
    val isFiller: Boolean = false,
    
    // Results for this bin
    val avgGsbOd: Double = 0.0,
    val avgGsbSsd: Double = 0.0,
    val avgGsa: Double = 0.0,
    val avgAbs: Double = 0.0
)

data class AggregateBlendUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val bins: List<BlendBinUiModel> = emptyList(),
    
    // Combined Results
    val combinedGsbOd: Double = 0.0,
    val combinedGsbSsd: Double = 0.0,
    val combinedGsa: Double = 0.0,
    val combinedAbs: Double = 0.0,
    
    val aiAnalysis: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val totalPercentage: Double = 0.0
)

@HiltViewModel
class AggregateBlendViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AggregateBlendPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltAggregateBlendTest, AggregateBlendUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(AggregateBlendUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                _uiState.update { it.copy(
                    testId = UUID.randomUUID().toString(),
                    boreholeId = safeBoreholeId,
                    testInfo = createNewTestInfo("AGGREGATE_BLEND"),
                    bins = listOf(
                        BlendBinUiModel(name = "3/4 inch", percentage = "25"),
                        BlendBinUiModel(name = "3/8 inch", percentage = "35"),
                        BlendBinUiModel(name = "Cr. Sand", percentage = "40")
                    ),
                    isLoading = false
                ) }
            } else {
                val details = asphaltRepository.getAggregateBlendWithDetails(reportId, currentUserId)
                if (details != null) {
                    val uiBins = details.bins.map { bin ->
                        val binTrials = details.trials.filter { it.binId == bin.binId }.map { t ->
                            BlendTrialUiModel(
                                gsbOd = t.gsbOd.toString(),
                                gsbSsd = t.gsbSsd.toString(),
                                gsa = t.gsa.toString(),
                                absorption = t.absorption.toString()
                            )
                        }
                        BlendBinUiModel(
                            id = bin.binId,
                            name = bin.binName,
                            percentage = bin.blendPercentage.toString(),
                            trials = binTrials.ifEmpty { listOf(BlendTrialUiModel()) },
                            avgGsbOd = bin.avgGsbOd,
                            avgGsbSsd = bin.avgGsbSsd,
                            avgGsa = bin.avgGsa,
                            avgAbs = bin.avgAbs
                        )
                    }
                    _uiState.update { it.copy(
                        testId = details.test.testId,
                        boreholeId = details.test.boreholeId,
                        testInfo = details.test.testInfo,
                        bins = uiBins,
                        isLoading = false
                    ) }
                    calculate()
                }
            }
        }
    }

    fun addBin() {
        _uiState.update { it.copy(bins = it.bins + BlendBinUiModel(name = "New Bin")) }
    }

    fun removeBin(id: String) {
        _uiState.update { it.copy(bins = it.bins.filter { it.id != id }) }
        calculate()
    }

    fun updateBin(id: String, updated: BlendBinUiModel) {
        _uiState.update { state ->
            val newList = state.bins.map { if (it.id == id) updated else it }
            state.copy(bins = newList)
        }
        calculate()
    }

    fun addTrial(binId: String) {
        _uiState.update { state ->
            val newList = state.bins.map { 
                if (it.id == binId) it.copy(trials = it.trials + BlendTrialUiModel()) else it
            }
            state.copy(bins = newList)
        }
    }

    fun loadExample() {
        val exampleBins = listOf(
            BlendBinUiModel(name = "3/4 inch", percentage = "26", trials = listOf(
                BlendTrialUiModel(gsbOd = "2.643", gsbSsd = "2.667", gsa = "2.707", absorption = "0.89"),
                BlendTrialUiModel(gsbOd = "2.638", gsbSsd = "2.665", gsa = "2.712", absorption = "1.04")
            )),
            BlendBinUiModel(name = "3/8 inch", percentage = "30", trials = listOf(
                BlendTrialUiModel(gsbOd = "2.593", gsbSsd = "2.636", gsa = "2.709", absorption = "1.649"),
                BlendTrialUiModel(gsbOd = "2.620", gsbSsd = "2.663", gsa = "2.737", absorption = "1.638")
            )),
            BlendBinUiModel(name = "Cr. Sand", percentage = "40", trials = listOf(
                BlendTrialUiModel(gsbOd = "2.570", gsbSsd = "2.626", gsa = "2.722", absorption = "2.166"),
                BlendTrialUiModel(gsbOd = "2.550", gsbSsd = "2.604", gsa = "2.696", absorption = "2.124"),
                BlendTrialUiModel(gsbOd = "2.533", gsbSsd = "2.584", gsa = "2.669", absorption = "2.020")
            )),
            BlendBinUiModel(name = "M.F", percentage = "4", trials = listOf(
                BlendTrialUiModel(gsbOd = "2.70", gsbSsd = "2.70", gsa = "2.70", absorption = "0.0")
            ), isFiller = true)
        )
        _uiState.update { it.copy(bins = exampleBins) }
        calculate()
    }

    private fun calculate() {
        val state = _uiState.value
        var totalPct = 0.0
        
        val updatedBins = state.bins.map { bin ->
            val pct = bin.percentage.toDoubleOrNull() ?: 0.0
            totalPct += pct
            
            val validTrials = bin.trials.filter { t ->
                t.gsbOd.toDoubleOrNull() ?: 0.0 > 0
            }
            
            if (validTrials.isNotEmpty()) {
                val avgOd = validTrials.map { it.gsbOd.toDouble() }.average()
                val avgSsd = validTrials.map { it.gsbSsd.toDoubleOrNull() ?: 0.0 }.filter { it > 0 }.average().takeIf { !it.isNaN() } ?: 0.0
                val avgGsa = validTrials.map { it.gsa.toDoubleOrNull() ?: 0.0 }.filter { it > 0 }.average().takeIf { !it.isNaN() } ?: 0.0
                val avgAbs = validTrials.map { it.absorption.toDoubleOrNull() ?: 0.0 }.filter { it > 0 }.average().takeIf { !it.isNaN() } ?: 0.0
                
                bin.copy(avgGsbOd = avgOd, avgGsbSsd = avgSsd, avgGsa = avgGsa, avgAbs = avgAbs)
            } else {
                bin.copy(avgGsbOd = 0.0, avgGsbSsd = 0.0, avgGsa = 0.0, avgAbs = 0.0)
            }
        }

        // Combined calculations using logic helper
        val gsbOdInputs = updatedBins.map { (it.percentage.toDoubleOrNull() ?: 0.0) to it.avgGsbOd }
        val gsbSsdInputs = updatedBins.map { (it.percentage.toDoubleOrNull() ?: 0.0) to it.avgGsbSsd }
        val gsaInputs = updatedBins.map { (it.percentage.toDoubleOrNull() ?: 0.0) to it.avgGsa }
        val absInputs = updatedBins.map { (it.percentage.toDoubleOrNull() ?: 0.0) to it.avgAbs }

        val combinedGsbOd = AsphaltVolumetricLogic.calculateCombinedGsb(gsbOdInputs)
        val combinedGsbSsd = AsphaltVolumetricLogic.calculateCombinedGsb(gsbSsdInputs)
        val combinedGsa = AsphaltVolumetricLogic.calculateCombinedGsb(gsaInputs)
        val combinedAbs = AsphaltVolumetricLogic.calculateCombinedAbsorption(absInputs)

        val aiAnalysis = buildString {
            append("Combined Blend Properties: Gsb = ${String.format("%.3f", combinedGsbOd)}, Absorption = ${String.format("%.2f", combinedAbs)}%. ")
            if (combinedAbs > 2.0) append("High aggregate absorption detected. Mix may require more asphalt binder to compensate for absorption into pores. ")
            if (totalPct != 100.0) append("Warning: Total blend percentage is ${String.format("%.1f", totalPct)}%. It should be exactly 100%.")
        }

        _uiState.update { it.copy(
            bins = updatedBins,
            totalPercentage = totalPct,
            combinedGsbOd = combinedGsbOd,
            combinedGsbSsd = combinedGsbSsd,
            combinedGsa = combinedGsa,
            combinedAbs = combinedAbs,
            aiAnalysis = aiAnalysis
        ) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (Math.abs(state.totalPercentage - 100.0) > 0.1) {
            viewModelScope.launch { _userMessage.emit("Total blend percentage must be 100%") }
            return
        }

        val test = AsphaltAggregateBlendTest(
            testId = state.testId, userId = currentUserId, boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            combinedGsbOd = state.combinedGsbOd,
            combinedGsbSsd = state.combinedGsbSsd,
            combinedGsa = state.combinedGsa,
            combinedAbs = state.combinedAbs
        )
        
        val binEntities = state.bins.map { b ->
            AggregateBlendBin(
                testId = state.testId, binId = b.id, binName = b.name,
                blendPercentage = b.percentage.toDoubleOrNull() ?: 0.0,
                avgGsbOd = b.avgGsbOd, avgGsbSsd = b.avgGsbSsd, avgGsa = b.avgGsa, avgAbs = b.avgAbs
            )
        }
        
        val trialEntities = mutableListOf<AggregateBlendTrial>()
        state.bins.forEach { b ->
            b.trials.forEachIndexed { idx, t ->
                trialEntities.add(AggregateBlendTrial(
                    testId = state.testId, binId = b.id, trialIndex = idx + 1,
                    gsbOd = t.gsbOd.toDoubleOrNull() ?: 0.0,
                    gsbSsd = t.gsbSsd.toDoubleOrNull() ?: 0.0,
                    gsa = t.gsa.toDoubleOrNull() ?: 0.0,
                    absorption = t.absorption.toDoubleOrNull() ?: 0.0
                ))
            }
        }

        executeSave(test) { report ->
            asphaltRepository.saveAggregateBlendTest(report, binEntities, trialEntities)
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    override fun createSummary(report: AsphaltAggregateBlendTest): ReportSummary {
        return createReportSummary(
            report.testId, "AGGREGATE_BLEND", report.testInfo.sampleNo, report.testInfo.testDate,
            "Combined Gsb: ${String.format("%.3f", report.combinedGsbOd)}",
            report.boreholeId
        )
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update { it.copy(
            boreholeId = borehole.boreholeId,
            testInfo = it.testInfo.copy(
                boreholeId = borehole.boreholeId,
                boreholeNo = borehole.boreholeName,
                projectName = project.projectName,
                clientName = project.clientName ?: "",
                location = project.location ?: ""
            )
        ) }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSaving = true) }
                try {
                    val state = _uiState.value
                    
                    val test = AsphaltAggregateBlendTest(
                        testId = state.testId, userId = currentUserId, boreholeId = state.boreholeId,
                        testInfo = state.testInfo,
                        combinedGsbOd = state.combinedGsbOd,
                        combinedGsbSsd = state.combinedGsbSsd,
                        combinedGsa = state.combinedGsa,
                        combinedAbs = state.combinedAbs
                    )
                    val binEntities = state.bins.map { b ->
                        AggregateBlendBin(
                            testId = state.testId, binId = b.id, binName = b.name,
                            blendPercentage = b.percentage.toDoubleOrNull() ?: 0.0,
                            avgGsbOd = b.avgGsbOd, avgGsbSsd = b.avgGsbSsd, avgGsa = b.avgGsa, avgAbs = b.avgAbs
                        )
                    }
                    val trialEntities = mutableListOf<AggregateBlendTrial>()
                    state.bins.forEach { b ->
                        b.trials.forEachIndexed { idx, t ->
                            trialEntities.add(AggregateBlendTrial(
                                testId = state.testId, binId = b.id, trialIndex = idx + 1,
                                gsbOd = t.gsbOd.toDoubleOrNull() ?: 0.0,
                                gsbSsd = t.gsbSsd.toDoubleOrNull() ?: 0.0,
                                gsa = t.gsa.toDoubleOrNull() ?: 0.0,
                                absorption = t.absorption.toDoubleOrNull() ?: 0.0
                            ))
                        }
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
                    val tempFile = java.io.File(activity.cacheDir, "AggregateBlend_${state.testId}.pdf")
                    
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        pdfRenderer.generate(finalProject, finalBorehole, test, binEntities, trialEntities, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Aggregate_Blend_${state.testInfo.sampleNo}.pdf")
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
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: java.io.File, fileName: String): Uri? {
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(android.provider.MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                java.io.FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
