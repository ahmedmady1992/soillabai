package com.example.soillab.fwd

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.fwd.repo.FwdRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

sealed class FwdScreenEvent {
    data class ShowErrorSnackbar(val messageResId: Int) : FwdScreenEvent()
    data class ShowSuccessSnackbar(val messageResId: Int) : FwdScreenEvent()
}

data class FwdUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val plateRadius: String = "150",
    val appliedLoad: String = "40",
    val readings: List<FwdSensorReadingEntity> = emptyList(),
    val result: FwdResult? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<FwdTest, FwdUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<FwdScreenEvent>()
    val events = eventChannel.receiveAsFlow()

    init { loadInitialData() }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update { it.copy(testId = UUID.randomUUID().toString(), boreholeId = initialBoreholeId, testInfo = newInfo, readings = createDefaultReadings(), isLoading = false) }
            } else {
                val testWithDetails = repository.getTestById(reportId, currentUserId)
                if (testWithDetails != null) {
                    _uiState.update { it.copy(
                        testId = testWithDetails.test.testId,
                        boreholeId = testWithDetails.test.boreholeId,
                        testInfo = testWithDetails.test.testInfo,
                        plateRadius = testWithDetails.test.data.plateRadius,
                        appliedLoad = testWithDetails.test.data.appliedLoad,
                        readings = testWithDetails.readings,
                        result = testWithDetails.result,
                        isLoading = false
                    ) }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    eventChannel.send(FwdScreenEvent.ShowErrorSnackbar(R.string.error_report_not_found))
                }
            }
        }
    }

    private fun createDefaultReadings() = (0..6).map { FwdSensorReadingEntity(UUID.randomUUID().toString(), (it * 300).toString(), "") }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onPlateRadiusChange(r: String) { _uiState.update { it.copy(plateRadius = r) } }
    fun onAppliedLoadChange(l: String) { _uiState.update { it.copy(appliedLoad = l) } }
    fun updateReading(offsetMm: String, value: String) {
        _uiState.update { state ->
            val updated = state.readings.map { if (it.offsetMm == offsetMm) it.copy(deflectionMicrons = value) else it }
            state.copy(readings = updated)
        }
        calculate()
    }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update { it.copy(boreholeId = borehole.boreholeId.toString(), testInfo = it.testInfo.copy(boreholeId = borehole.boreholeId.toString(), boreholeNo = borehole.boreholeName)) }
    }

    fun calculate() {
        // Logic for FWD calculation
    }

    override fun createSummary(report: FwdTest): ReportSummary {
        val res = _uiState.value.result
        val summaryText = if (res != null) "FWD Modulus: ${String.format(Locale.US, "%.1f", res.subgradeModulus)} MPa" else "No results"
        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.FWD.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val bhId = state.boreholeId ?: return
        val res = state.result ?: return
        val testEntity = FwdTest(state.testId, currentUserId, bhId, state.testInfo, FwdData(state.plateRadius, state.appliedLoad))
        executeSave(testEntity) { report ->
            repository.saveTest(report, state.readings, res)
            eventChannel.send(FwdScreenEvent.ShowSuccessSnackbar(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri?) -> Unit, onError: (Throwable) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception("Select Borehole")
                val borehole = projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() ?: throw Exception("Borehole not found")
                val project = projectDao.getProjectById(borehole.projectId, currentUserId).firstOrNull() ?: throw Exception("Project not found")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value
                
                val domainReadings = state.readings.map { it.toDomainModel() }
                val fwdReport = FwdReport(state.testInfo, FwdData(state.plateRadius, state.appliedLoad), state.result, domainReadings)
                val tempFile = File(context.cacheDir, "FWD_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateFwdReport(project, borehole, fwdReport, profile, userProfile, tempFile)
                val publicUri = saveFileToPublicDownloads(tempFile, "FWD_${state.testInfo.sampleNo}.pdf")
                launch(Dispatchers.Main) { onComplete(publicUri) }
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e) } }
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
