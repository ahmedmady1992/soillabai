package com.example.soillab.asphalt.gmm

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

data class GmmSampleUiModel(
    val id: String = UUID.randomUUID().toString(),
    val weightInAir: String = "",
    val pycWater: String = "",
    val pycWaterSample: String = "",
    val gmm: Double = 0.0
)

data class GmmUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val availableMixDesigns: List<AsphaltMixDesign> = emptyList(),
    val selectedMixDesign: AsphaltMixDesign? = null,
    
    val samples: List<GmmSampleUiModel> = listOf(GmmSampleUiModel()),
    
    val resultGmm: Double = 0.0,
    val aiAnalysis: String = "",
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class GmmViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltSuperpaveTest, GmmUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(GmmUiState())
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
                _uiState.update { it.copy(testInfo = createNewTestInfo("GMM_TEST"), isLoading = false) }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getGmmTests(bhId, currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val specimens = asphaltRepository.getGmmSpecimens(test.testId)
                    val sampleList = specimens.map { s ->
                        GmmSampleUiModel(
                            weightInAir = s.weightInAir.toString(),
                            pycWater = s.pycWater.toString(),
                            pycWaterSample = s.pycWaterSample.toString(),
                            gmm = s.gmmCalculated
                        )
                    }.ifEmpty { listOf(GmmSampleUiModel()) }

                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            samples = sampleList,
                            resultGmm = test.gmm,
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

    fun addSample() {
        _uiState.update { it.copy(samples = it.samples + GmmSampleUiModel()) }
    }

    fun removeSample(id: String) {
        _uiState.update { it.copy(samples = it.samples.filter { s -> s.id != id }.ifEmpty { listOf(GmmSampleUiModel()) }) }
        calculate()
    }

    fun onSampleUpdate(id: String, updated: GmmSampleUiModel) {
        _uiState.update { state ->
            val newList = state.samples.map { if (it.id == id) updated else it }
            state.copy(samples = newList)
        }
        calculate()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val updatedSamples = state.samples.map { s ->
            val air = s.weightInAir.toDoubleOrNull() ?: 0.0
            val bw = s.pycWater.toDoubleOrNull() ?: 0.0
            val bws = s.pycWaterSample.toDoubleOrNull() ?: 0.0
            val gmm = AsphaltVolumetricLogic.calculateGmm(air, bw, bws)
            s.copy(gmm = gmm)
        }

        val avgGmm = updatedSamples.filter { it.gmm > 0 }.map { it.gmm }.average().takeIf { !it.isNaN() } ?: 0.0
        val analysis = AsphaltAiAnalyzer.analyzeGmm(avgGmm, state.selectedMixDesign?.targetGmm)

        _uiState.update { it.copy(samples = updatedSamples, resultGmm = avgGmm, aiAnalysis = analysis) }
    }

    fun loadExample() {
        val examples = listOf(
            GmmSampleUiModel(weightInAir = "2500.5", pycWater = "4500.0", pycWaterSample = "6025.2"),
            GmmSampleUiModel(weightInAir = "2480.0", pycWater = "4490.5", pycWaterSample = "6005.1")
        )
        _uiState.update { it.copy(samples = examples) }
        calculate()
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltSuperpaveTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        gmm = state.resultGmm
                    )
                    val entities = state.samples.mapIndexed { idx, s ->
                        AsphaltGmmSpecimen(
                            testId = state.testId, sampleIndex = idx + 1,
                            weightInAir = s.weightInAir.toDoubleOrNull() ?: 0.0,
                            pycWater = s.pycWater.toDoubleOrNull() ?: 0.0,
                            pycWaterSample = s.pycWaterSample.toDoubleOrNull() ?: 0.0,
                            gmmCalculated = s.gmm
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
                    val tempFile = File(activity.cacheDir, "Gmm_${state.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generateGmmPdf(finalProject, finalBorehole, test, entities, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Gmm_Report_${state.testInfo.sampleNo}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("Gmm Report Exported")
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
        val test = AsphaltSuperpaveTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            gmm = state.resultGmm
        )
        val entities = state.samples.mapIndexed { idx, s ->
            AsphaltGmmSpecimen(
                testId = state.testId, sampleIndex = idx + 1,
                weightInAir = s.weightInAir.toDoubleOrNull() ?: 0.0,
                pycWater = s.pycWater.toDoubleOrNull() ?: 0.0,
                pycWaterSample = s.pycWaterSample.toDoubleOrNull() ?: 0.0,
                gmmCalculated = s.gmm
            )
        }
        viewModelScope.launch {
            try {
                asphaltRepository.saveSuperpaveTest(test, entities)
                reportDao.insertReportSummary(createSummary(test))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("${context.getString(R.string.error_saving_report)}: ${e.localizedMessage}")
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

    override fun createSummary(report: AsphaltSuperpaveTest): ReportSummary {
        return createReportSummary(report.testId, "GMM_TEST", report.testInfo.sampleNo, report.testInfo.testDate, "Avg Gmm: ${String.format(Locale.US, "%.3f", _uiState.value.resultGmm)}", report.boreholeId)
    }
}
