package com.example.soillab.strength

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
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.strength.repo.MaterialStrengthRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class MaterialStrengthUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: StrengthTestType = StrengthTestType.UCS,
    val sampleDiameter: String = "",
    val sampleHeight: String = "",
    val peakLoad: String = "",
    val deformationAtPeak: String = "",
    val calculatedStress: Double? = null,
    val isCalculated: Boolean = false,
    val resultUnit: String = "MPa",
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class MaterialStrengthViewModel @Inject constructor(
    private val repository: MaterialStrengthRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(MaterialStrengthUiState())
    val uiState: StateFlow<MaterialStrengthUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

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
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getReportById(reportId)?.let { report ->
                val linkedBorehole = if (report.boreholeId.isNotBlank()) projectRepository.getBoreholeById(report.boreholeId) else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        sampleDiameter = report.data.sampleDiameter,
                        sampleHeight = report.data.sampleHeight,
                        peakLoad = report.data.peakLoad,
                        deformationAtPeak = report.data.deformationAtPeak,
                        calculatedStress = report.result?.calculatedStress,
                        resultUnit = report.result?.resultUnit ?: "MPa",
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

    fun onTestTypeChange(type: StrengthTestType) {
        _uiState.update { it.copy(testType = type, calculatedStress = null, isCalculated = false) }
    }

    fun onInputChanged(diameter: String = _uiState.value.sampleDiameter, height: String = _uiState.value.sampleHeight, load: String = _uiState.value.peakLoad, deformation: String = _uiState.value.deformationAtPeak) {
        _uiState.update { it.copy(sampleDiameter = diameter, sampleHeight = height, peakLoad = load, deformationAtPeak = deformation, isCalculated = false, calculatedStress = null) }
    }

    fun calculateStrength() {
        viewModelScope.launch {
            val state = _uiState.value
            val data = MaterialStrengthData(state.sampleDiameter, state.sampleHeight, state.peakLoad, state.deformationAtPeak)
            val result = MaterialStrengthCalculator.calculate(data, state.testType)
            if (result != null) {
                _uiState.update { it.copy(calculatedStress = result.calculatedStress, resultUnit = result.resultUnit, isCalculated = true) }
            } else {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
            }
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (!state.isCalculated || state.calculatedStress == null) {
                _userMessage.emit(context.getString(R.string.error_fill_info_and_compute))
                return@launch
            }
            if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                _userMessage.emit(context.getString(R.string.error_borehole_link_required))
                _onRequestBoreholeLink.emit(Unit)
                return@launch
            }
            
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = MaterialStrengthReport(state.currentReportId ?: UUID.randomUUID().toString(), state.selectedBorehole?.boreholeId?.toString() ?: boreholeId, state.testInfo, state.testType, MaterialStrengthData(state.sampleDiameter, state.sampleHeight, state.peakLoad, state.deformationAtPeak), MaterialStrengthResult(state.calculatedStress, state.resultUnit))
                repository.saveReport(report)
                
                val summaryText = "Strength: ${String.format(Locale.US, "%.2f", state.calculatedStress)} ${state.resultUnit} (${state.testType})"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.MATERIAL_STRENGTH.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit(context.getString(R.string.error_saving_report) + ": ${e.message}")
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
    
    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                if(state.calculatedStress == null){ throw IllegalStateException("Result not calculated yet") }

                val borehole = state.selectedBorehole ?: if(boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
                val project = borehole?.let { projectRepository.getProjectById(it.projectId) } 
                
                val finalBorehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, boreholeId = UUID.randomUUID(), projectId = UUID.fromString("00000000-0000-0000-0000-000000000000"), depth = null, latitude = null, longitude = null, dateCreated = System.currentTimeMillis()) 
                val finalProject = project ?: Project(id = UUID.fromString("00000000-0000-0000-0000-000000000000"), projectName = "General Project", clientName = "Client", location = null, dateCreated = System.currentTimeMillis()) 

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                
                val tempFile = File(context.cacheDir, "Strength_Report_${System.currentTimeMillis()}.pdf")
                val reportData = MaterialStrengthData(state.sampleDiameter, state.sampleHeight, state.peakLoad, state.deformationAtPeak)
                
                pdfEngine.generateMaterialStrengthReport(finalProject, finalBorehole, state.testInfo, state.testType, reportData, state.calculatedStress, state.resultUnit, profile, tempFile)
                
                saveFileToPublicDownloads(tempFile, "Strength_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")?.let {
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
        _uiState.update { it.copy(sampleDiameter = "", sampleHeight = "", peakLoad = "", deformationAtPeak = "", calculatedStress = null, isCalculated = false, currentReportId = null) }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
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