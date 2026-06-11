package com.example.soillab.asphalt.gmm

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

data class SgcUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val nIni: String = "8",
    val nDes: String = "100",
    val nMax: String = "160",
    
    val specimenMassG: String = "4700.0",
    val measuredGmb: String = "2.350",
    val gmm: String = "2.450",
    
    val heightIni: String = "125.0",
    val heightDes: String = "115.0",
    val heightMax: String = "112.5",
    
    // Results
    val pctGmmIni: Double = 0.0,
    val pctGmmDes: Double = 0.0,
    val pctGmmMax: Double = 0.0,
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

@HiltViewModel
class SuperpaveSgcViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltSuperpaveTest, SgcUiState>(savedStateHandle, userManager, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(SgcUiState())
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
                _uiState.update { it.copy(testInfo = createNewTestInfo("SGC_TEST"), isLoading = false) }
            } else {
                val tests = asphaltRepository.getGmmTests(safeBoreholeId ?: "", currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val hIni = test.heights.find { it.gyration == test.nInitial }?.heightMm ?: 0.0
                    val hDes = test.heights.find { it.gyration == test.nDesign }?.heightMm ?: 0.0
                    val hMax = test.heights.find { it.gyration == test.nMax }?.heightMm ?: 0.0
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            nIni = test.nInitial.toString(),
                            nDes = test.nDesign.toString(),
                            nMax = test.nMax.toString(),
                            specimenMassG = test.specimenMassG.toString(),
                            measuredGmb = test.measuredGmb.toString(),
                            gmm = test.gmm.toString(),
                            heightIni = hIni.toString(),
                            heightDes = hDes.toString(),
                            heightMax = hMax.toString(),
                            isLoading = false
                        )
                    }
                    calculate()
                }
            }
        }
    }

    fun onParamsChange(
        ni: String? = null, nd: String? = null, nm: String? = null,
        mass: String? = null, gmb: String? = null, gmm: String? = null
    ) {
        _uiState.update { it.copy(
            nIni = ni ?: it.nIni, nDes = nd ?: it.nDes, nMax = nm ?: it.nMax,
            specimenMassG = mass ?: it.specimenMassG, measuredGmb = gmb ?: it.measuredGmb, gmm = gmm ?: it.gmm
        ) }
        calculate()
    }

    fun onHeightsChange(hi: String? = null, hd: String? = null, hm: String? = null) {
        _uiState.update { it.copy(
            heightIni = hi ?: it.heightIni,
            heightDes = hd ?: it.heightDes,
            heightMax = hm ?: it.heightMax
        ) }
        calculate()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val mass = state.specimenMassG.toDoubleOrNull() ?: 0.0
        val gmbMeas = state.measuredGmb.toDoubleOrNull() ?: 0.0
        val gmm = state.gmm.toDoubleOrNull() ?: 2.450
        val nDes = state.nDes.toIntOrNull() ?: 100
        
        val heights = listOf(
            GyratoryPoint(state.nIni.toIntOrNull() ?: 8, state.heightIni.toDoubleOrNull() ?: 0.0),
            GyratoryPoint(nDes, state.heightDes.toDoubleOrNull() ?: 0.0),
            GyratoryPoint(state.nMax.toIntOrNull() ?: 160, state.heightMax.toDoubleOrNull() ?: 0.0)
        )
        
        val calculated = AsphaltVolumetricLogic.calculateSgcRelativeDensity(mass, gmbMeas, gmm, heights, nDes)
        
        val pIni = calculated.find { it.gyration == state.nIni.toIntOrNull() }?.percentGmm ?: 0.0
        val pDes = calculated.find { it.gyration == nDes }?.percentGmm ?: 0.0
        val pMax = calculated.find { it.gyration == state.nMax.toIntOrNull() }?.percentGmm ?: 0.0

        val analysis = StringBuilder()
        if (pIni > 0) {
            analysis.append(if (pIni <= 89.0) "✅ N-ini OK (≤89%)\n" else "⚠️ N-ini HIGH (>89%)\n")
            analysis.append(if (pMax <= 98.0) "✅ N-max OK (≤98%)" else "⚠️ N-max HIGH (>98%)")
        }

        _uiState.update { it.copy(pctGmmIni = pIni, pctGmmDes = pDes, pctGmmMax = pMax, aiAnalysis = analysis.toString()) }
    }

    fun saveReport() {
        val state = _uiState.value
        val nIniVal = state.nIni.toIntOrNull() ?: 8
        val nDesVal = state.nDes.toIntOrNull() ?: 100
        val nMaxVal = state.nMax.toIntOrNull() ?: 160
        
        val test = AsphaltSuperpaveTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            gmm = state.gmm.toDoubleOrNull() ?: 0.0,
            nInitial = nIniVal, nDesign = nDesVal, nMax = nMaxVal,
            specimenMassG = state.specimenMassG.toDoubleOrNull() ?: 0.0,
            measuredGmb = state.measuredGmb.toDoubleOrNull() ?: 0.0,
            heights = listOf(
                GyratoryPoint(nIniVal, state.heightIni.toDoubleOrNull() ?: 0.0, state.pctGmmIni),
                GyratoryPoint(nDesVal, state.heightDes.toDoubleOrNull() ?: 0.0, state.pctGmmDes),
                GyratoryPoint(nMaxVal, state.heightMax.toDoubleOrNull() ?: 0.0, state.pctGmmMax)
            )
        )

        viewModelScope.launch {
            try {
                asphaltRepository.saveSuperpaveTest(test, emptyList()) // Specimens not used in this quick mode
                reportDao.insertReportSummary(createSummary(test))
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("Error Saving")
            }
        }
    }

    override fun createSummary(report: AsphaltSuperpaveTest): ReportSummary {
        return createReportSummary(
            report.testId, "GMM_TEST", report.testInfo.sampleNo, report.testInfo.testDate,
            "SGC: %Gmm@Ndes = ${String.format(Locale.US, "%.1f", _uiState.value.pctGmmDes)}%",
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
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val state = _uiState.value
                val test = AsphaltSuperpaveTest(
                    testId = state.testId, userId = currentUserId,
                    boreholeId = state.boreholeId, testInfo = state.testInfo,
                    gmm = state.gmm.toDoubleOrNull() ?: 2.450,
                    nInitial = state.nIni.toIntOrNull() ?: 7,
                    nDesign = state.nDes.toIntOrNull() ?: 75,
                    nMax = state.nMax.toIntOrNull() ?: 115,
                    specimenMassG = state.specimenMassG.toDoubleOrNull() ?: 4700.0,
                    measuredGmb = state.measuredGmb.toDoubleOrNull() ?: 0.0,
                    heights = listOf(
                        GyratoryPoint(state.nIni.toIntOrNull() ?: 7, state.heightIni.toDoubleOrNull() ?: 125.0, state.pctGmmIni),
                        GyratoryPoint(state.nDes.toIntOrNull() ?: 75, state.heightDes.toDoubleOrNull() ?: 115.0, state.pctGmmDes),
                        GyratoryPoint(state.nMax.toIntOrNull() ?: 115, state.heightMax.toDoubleOrNull() ?: 110.0, state.pctGmmMax)
                    )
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
                val tempFile = File(activity.cacheDir, "SGC_${state.testId}.pdf")
                
                withContext(Dispatchers.IO) {
                    pdfRenderer.generateSgcPdf(finalProject, finalBorehole, test, profile, null, tempFile)
                }
                
                val publicUri = saveFileToPublicDownloads(tempFile, "SGC_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) {
                    onComplete(publicUri)
                    _userMessage.emit("SGC Report Exported")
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
}
