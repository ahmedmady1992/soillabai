package com.example.soillab.asphalt.sprayrate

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
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class TrayUiModel(
    val id: String = UUID.randomUUID().toString(),
    val position: String = "Center",
    val weightEmpty: String = "",
    val weightFull: String = "",
    
    // Calculated
    val rate: Double = 0.0
)

data class SprayRateUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    
    val binderType: String = "Tack Coat (Emulsion)",
    val binderContentPercent: String = "65.0",
    val targetRate: String = "0.25",
    val trayLengthCm: String = "25.0",
    val trayWidthCm: String = "25.0",
    
    val trays: List<TrayUiModel> = listOf(TrayUiModel()),
    
    val avgRate: Double = 0.0,
    val avgResidualRate: Double = 0.0,
    val variance: Double = 0.0,
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiAnalysis: String = ""
)

@HiltViewModel
class SprayRateViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: AsphaltControlPdfRenderer,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<AsphaltSprayRateTest, SprayRateUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(SprayRateUiState())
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
                _uiState.update { it.copy(testInfo = createNewTestInfo("SPRAY_RATE"), isLoading = false) }
            } else {
                val bhId = safeBoreholeId ?: ""
                val tests = asphaltRepository.getSprayRateTests(bhId, currentUserId).firstOrNull()
                val test = tests?.find { it.testId == reportId }
                if (test != null) {
                    val entities = asphaltRepository.getSprayTrays(test.testId)
                    val trays = entities.map { e ->
                        TrayUiModel(
                            position = e.position,
                            weightEmpty = e.weightEmpty.toString(),
                            weightFull = e.weightFull.toString()
                        )
                    }.ifEmpty { listOf(TrayUiModel()) }
                    
                    _uiState.update { 
                        it.copy(
                            testId = test.testId,
                            boreholeId = test.boreholeId,
                            testInfo = test.testInfo,
                            binderType = test.binderType,
                            binderContentPercent = test.binderContentPercent.toString(),
                            targetRate = test.targetRate.toString(),
                            trayLengthCm = test.trayLengthCm.toString(),
                            trayWidthCm = test.trayWidthCm.toString(),
                            trays = trays,
                            isLoading = false
                        )
                    }
                    calculate()
                }
            }
        }
    }

    fun onGeneralInfoUpdate(
        type: String? = null,
        content: String? = null,
        target: String? = null,
        len: String? = null,
        wid: String? = null
    ) {
        _uiState.update { it.copy(
            binderType = type ?: it.binderType,
            binderContentPercent = content ?: it.binderContentPercent,
            targetRate = target ?: it.targetRate,
            trayLengthCm = len ?: it.trayLengthCm,
            trayWidthCm = wid ?: it.trayWidthCm
        ) }
        calculate()
    }

    fun addTray() {
        _uiState.update { it.copy(trays = it.trays + TrayUiModel()) }
    }

    fun removeTray(id: String) {
        _uiState.update { it.copy(trays = it.trays.filter { t -> t.id != id }.ifEmpty { listOf(TrayUiModel()) }) }
        calculate()
    }

    fun onTrayUpdate(id: String, updated: TrayUiModel) {
        _uiState.update { state ->
            val newList = state.trays.map { if (it.id == id) updated else it }
            state.copy(trays = newList)
        }
        calculate()
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    private fun calculate() {
        val state = _uiState.value
        val l = state.trayLengthCm.toDoubleOrNull() ?: 25.0
        val w = state.trayWidthCm.toDoubleOrNull() ?: 25.0
        val binderContent = (state.binderContentPercent.toDoubleOrNull() ?: 65.0) / 100.0
        val target = state.targetRate.toDoubleOrNull() ?: 0.25
        
        val updatedTrays = state.trays.map { t ->
            val empty = t.weightEmpty.toDoubleOrNull() ?: 0.0
            val full = t.weightFull.toDoubleOrNull() ?: 0.0
            val r = AsphaltVolumetricLogic.calculateSprayRate(empty, full, l, w)
            t.copy(rate = r)
        }

        val avgRate = updatedTrays.filter { it.rate > 0 }.map { it.rate }.average().takeIf { !it.isNaN() } ?: 0.0
        val avgResidual = avgRate * binderContent
        val variance = if (target > 0) ((avgRate - target) / target) * 100.0 else 0.0

        val analysis = if (avgRate > 0) {
            val status = if (kotlin.math.abs(variance) <= 10.0) "✅ OK" else "⚠️ HIGH VARIANCE"
            "$status: Average Spray Rate is ${String.format(Locale.US, "%.3f", avgRate)} kg/m². " +
            "Variance from target ($target) is ${String.format(Locale.US, "%.1f", variance)}%. " +
            "Residual Binder: ${String.format(Locale.US, "%.3f", avgResidual)} kg/m²."
        } else ""

        _uiState.update { 
            it.copy(
                trays = updatedTrays,
                avgRate = avgRate,
                avgResidualRate = avgResidual,
                variance = variance,
                aiAnalysis = analysis
            )
        }
    }

    fun saveReport() {
        val state = _uiState.value
        val test = AsphaltSprayRateTest(
            testId = state.testId, userId = currentUserId,
            boreholeId = state.boreholeId, testInfo = state.testInfo,
            binderType = state.binderType,
            binderContentPercent = state.binderContentPercent.toDoubleOrNull() ?: 65.0,
            targetRate = state.targetRate.toDoubleOrNull() ?: 0.25,
            trayLengthCm = state.trayLengthCm.toDoubleOrNull() ?: 25.0,
            trayWidthCm = state.trayWidthCm.toDoubleOrNull() ?: 25.0
        )
        val entities = state.trays.mapIndexed { idx, t ->
            TraySpecimenEntity(
                testId = state.testId, trayId = idx + 1,
                position = t.position,
                weightEmpty = t.weightEmpty.toDoubleOrNull() ?: 0.0,
                weightFull = t.weightFull.toDoubleOrNull() ?: 0.0
            )
        }

        executeSave(test) { report ->
            asphaltRepository.saveSprayRateTest(report, entities)
            _userMessage.emit(context.getString(R.string.success_report_saved))
        }
    }

    fun exportToPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val test = AsphaltSprayRateTest(
                        testId = state.testId, userId = currentUserId,
                        boreholeId = state.boreholeId, testInfo = state.testInfo,
                        binderType = state.binderType,
                        binderContentPercent = state.binderContentPercent.toDoubleOrNull() ?: 65.0,
                        targetRate = state.targetRate.toDoubleOrNull() ?: 0.25,
                        trayLengthCm = state.trayLengthCm.toDoubleOrNull() ?: 25.0,
                        trayWidthCm = state.trayWidthCm.toDoubleOrNull() ?: 25.0
                    )
                    val entities = state.trays.mapIndexed { idx, t ->
                        TraySpecimenEntity(
                            testId = state.testId, trayId = idx + 1,
                            position = t.position,
                            weightEmpty = t.weightEmpty.toDoubleOrNull() ?: 0.0,
                            weightFull = t.weightFull.toDoubleOrNull() ?: 0.0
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
                    val tempFile = File(activity.cacheDir, "SprayRate_${state.testId}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generateSprayRate(finalProject, finalBorehole, test, entities, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "Spray_Rate_Report_${state.testInfo.sampleNo}.pdf")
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

    override fun createSummary(report: AsphaltSprayRateTest): ReportSummary {
        return createReportSummary(
            report.testId, "SPRAY_RATE", report.testInfo.sampleNo, report.testInfo.testDate,
            "Rate: ${String.format(Locale.US, "%.3f", _uiState.value.avgRate)} kg/m² | ${report.binderType}",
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
    
    fun loadExample() {
        val trays = listOf(
            TrayUiModel(position = "Left", weightEmpty = "250.0", weightFull = "266.5"),
            TrayUiModel(position = "Center", weightEmpty = "250.0", weightFull = "268.2"),
            TrayUiModel(position = "Right", weightEmpty = "250.0", weightFull = "265.8")
        )
        _uiState.update { it.copy(trays = trays, targetRate = "0.25", binderType = "Tack Coat (CSS-1h)") }
        calculate()
    }
}
