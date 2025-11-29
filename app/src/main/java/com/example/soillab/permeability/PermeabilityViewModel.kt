package com.example.soillab.permeability

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.permeability.repo.PermeabilityRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.log10

data class PermeabilityUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    val constHeadSampleLength: String = "",
    val constHeadSampleArea: String = "",
    val constHeadHeadDiff: String = "",
    val constHeadTime: String = "",
    val constHeadQuantity: String = "",
    val fallHeadSampleLength: String = "",
    val fallHeadSampleArea: String = "",
    val fallHeadStandpipeArea: String = "",
    val fallHeadInitialHead: String = "",
    val fallHeadFinalHead: String = "",
    val fallHeadTime: String = "",
    val permeabilityResult: Double? = null,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class PermeabilityViewModel @Inject constructor(
    private val permeabilityRepository: PermeabilityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao, 
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }
    
    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "",
                        projectName = project?.projectName ?: "",
                        clientName = project?.clientName ?: "",
                        location = project?.location ?: ""
                    )
                )
            }
        }
    }

    fun loadReport(reportId: String) { 
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            permeabilityRepository.getReportById(reportId)?.let { report ->
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        constHeadSampleLength = report.data.constHeadSampleLength,
                        constHeadSampleArea = report.data.constHeadSampleArea,
                        constHeadHeadDiff = report.data.constHeadHeadDiff,
                        constHeadTime = report.data.constHeadTime,
                        constHeadQuantity = report.data.constHeadQuantity,
                        fallHeadSampleLength = report.data.fallHeadSampleLength,
                        fallHeadSampleArea = report.data.fallHeadSampleArea,
                        fallHeadStandpipeArea = report.data.fallHeadStandpipeArea,
                        fallHeadInitialHead = report.data.fallHeadInitialHead,
                        fallHeadFinalHead = report.data.fallHeadFinalHead,
                        fallHeadTime = report.data.fallHeadTime,
                        permeabilityResult = report.result?.permeability,
                        isCalculated = report.result != null,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } ?: run {
                _userMessage.emit(context.getString(R.string.error_loading_report))
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(testType = type, isCalculated = false, permeabilityResult = null) }
    }

    fun onConstHeadInputChanged(l: String = uiState.value.constHeadSampleLength, a: String = uiState.value.constHeadSampleArea, h: String = uiState.value.constHeadHeadDiff, t: String = uiState.value.constHeadTime, q: String = uiState.value.constHeadQuantity) {
        _uiState.update { it.copy(constHeadSampleLength = l, constHeadSampleArea = a, constHeadHeadDiff = h, constHeadTime = t, constHeadQuantity = q, isCalculated = false, permeabilityResult = null) }
    }

    fun onFallHeadInputChanged(sampleLength: String = uiState.value.fallHeadSampleLength, sampleArea: String = uiState.value.fallHeadSampleArea, standpipeArea: String = uiState.value.fallHeadStandpipeArea, initialHead: String = uiState.value.fallHeadInitialHead, finalHead: String = uiState.value.fallHeadFinalHead, time: String = uiState.value.fallHeadTime) {
        _uiState.update { it.copy(fallHeadSampleLength = sampleLength, fallHeadSampleArea = sampleArea, fallHeadStandpipeArea = standpipeArea, fallHeadInitialHead = initialHead, fallHeadFinalHead = finalHead, fallHeadTime = time, isCalculated = false, permeabilityResult = null) }
    }

    fun calculatePermeability() {
        val state = _uiState.value
        val resultK = if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            val constHeadParams = listOf(state.constHeadQuantity, state.constHeadSampleLength, state.constHeadSampleArea, state.constHeadHeadDiff, state.constHeadTime).map { it.toDoubleOrNull() }
            val q = constHeadParams[0]
            val l = constHeadParams[1]
            val a = constHeadParams[2]
            val h = constHeadParams[3]
            val t = constHeadParams[4]
            if (listOf(q, l, a, h, t).all { it != null } && a!! > 0 && h!! > 0 && t!! > 0) (q!! * l!!) / (a * h * t) else null
        } else {
            val fallHeadParams = listOf(state.fallHeadStandpipeArea, state.fallHeadSampleLength, state.fallHeadSampleArea, state.fallHeadTime, state.fallHeadInitialHead, state.fallHeadFinalHead).map { it.toDoubleOrNull() }
            val standpipeArea = fallHeadParams[0]
            val sampleLength = fallHeadParams[1]
            val sampleArea = fallHeadParams[2]
            val time = fallHeadParams[3]
            val initialHead = fallHeadParams[4]
            val finalHead = fallHeadParams[5]

            if (listOf(standpipeArea, sampleLength, sampleArea, time, initialHead, finalHead).all { it != null }) {
                val nonNullStandpipeArea = requireNotNull(standpipeArea)
                val nonNullSampleLength = requireNotNull(sampleLength)
                val nonNullSampleArea = requireNotNull(sampleArea)
                val nonNullTime = requireNotNull(time)
                val nonNullInitialHead = requireNotNull(initialHead)
                val nonNullFinalHead = requireNotNull(finalHead)

                if (nonNullSampleArea > 0 && nonNullTime > 0 && nonNullFinalHead > 0 && nonNullInitialHead > nonNullFinalHead) {
                    2.303 * (nonNullStandpipeArea * nonNullSampleLength) / (nonNullSampleArea * nonNullTime) * log10(nonNullInitialHead / nonNullFinalHead)
                } else {
                    null
                }
            } else {
                null
            }
        }

        viewModelScope.launch {
            if (resultK != null) {
                _uiState.update { it.copy(permeabilityResult = resultK, isCalculated = true) }
            } else {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(isCalculated = false, permeabilityResult = null) }
            }
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (!state.isCalculated || state.permeabilityResult == null) {
                _userMessage.emit(context.getString(R.string.error_fill_info_and_compute))
                return@launch
            }
            if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                _userMessage.emit(context.getString(R.string.error_borehole_link_required))
                return@launch
            }
            
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportData = PermeabilityData(state.constHeadSampleLength, state.constHeadSampleArea, state.constHeadHeadDiff, state.constHeadTime, state.constHeadQuantity, state.fallHeadSampleLength, state.fallHeadSampleArea, state.fallHeadStandpipeArea, state.fallHeadInitialHead, state.fallHeadFinalHead, state.fallHeadTime)
                val result = PermeabilityResult(state.permeabilityResult)
                val report = PermeabilityReport(state.currentReportId ?: UUID.randomUUID().toString(), state.selectedBorehole?.boreholeId?.toString() ?: boreholeId, state.testInfo, state.testType, reportData, result)
                permeabilityRepository.saveReport(report)
                
                val summaryText = "K: ${String.format(Locale.US, "%.2E", state.permeabilityResult)} cm/s"
                val summary = ReportSummary(report.id, report.boreholeId, AppScreen.PERMEABILITY.name, report.testInfo.sampleNo, report.testInfo.testDate, summaryText)
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (_: Exception) {
                _userMessage.emit(context.getString(R.string.error_saving_report))
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val result = state.permeabilityResult ?: throw IllegalStateException("Result not calculated")
                
                val borehole = state.selectedBorehole ?: if(boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
                val project = borehole?.let { projectRepository.getProjectById(it.projectId) } 
                
                val finalBorehole = borehole ?: Borehole(
                    boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" },
                    boreholeId = UUID.randomUUID(), 
                    projectId = UUID.fromString("00000000-0000-0000-0000-000000000000"), 
                    depth = 0.0, 
                    latitude = 0.0, 
                    longitude = 0.0, 
                    dateCreated = System.currentTimeMillis() 
                )
                val finalProject = project ?: Project(
                    id = UUID.fromString("00000000-0000-0000-0000-000000000000"),
                    projectName = "General Project",
                    clientName = "Client",
                    location = null,
                    dateCreated = System.currentTimeMillis() 
                )

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val tempFile = File(context.cacheDir, "Permeability_Report_${System.currentTimeMillis()}.pdf")
                val reportData = PermeabilityData(state.constHeadSampleLength, state.constHeadSampleArea, state.constHeadHeadDiff, state.constHeadTime, state.constHeadQuantity, state.fallHeadSampleLength, state.fallHeadSampleArea, state.fallHeadStandpipeArea, state.fallHeadInitialHead, state.fallHeadFinalHead, state.fallHeadTime)

                pdfEngine.generatePermeabilityReport(finalProject, finalBorehole, state.testInfo, state.testType, reportData, result, profile, tempFile)

                saveFileToPublicDownloads(tempFile, "Permeability_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")?.let {
                    launch(Dispatchers.Main) { onComplete(it) }
                } ?: launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }

            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.localizedMessage ?: context.getString(R.string.export_failed_generic)) }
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
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also {
            context.contentResolver.openOutputStream(it)?.use { output -> FileInputStream(tempFile).use { input -> input.copyTo(output) } }
        }
    }

    fun clearData() {
        _uiState.update { it.copy(constHeadSampleLength = "", constHeadSampleArea = "", constHeadHeadDiff = "", constHeadTime = "", constHeadQuantity = "", fallHeadSampleLength = "", fallHeadSampleArea = "", fallHeadStandpipeArea = "", fallHeadInitialHead = "", fallHeadFinalHead = "", fallHeadTime = "", permeabilityResult = null, isCalculated = false, currentReportId = null) }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(borehole.projectId)
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole.boreholeName,
                        projectName = project?.projectName ?: it.testInfo.projectName,
                        clientName = project?.clientName ?: it.testInfo.clientName,
                        location = project?.location ?: it.testInfo.location
                    )
                )
            }
        }
    }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}