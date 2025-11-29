package com.example.soillab.hydrometer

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
import com.example.soillab.hydrometer.repo.HydrometerRepository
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

// حالة واجهة المستخدم لاختبار الهيدروميتر
data class HydrometerUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: HydrometerData = HydrometerData(),
    val result: HydrometerResult? = null,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class HydrometerViewModel @Inject constructor(
    private val hydrometerRepository: HydrometerRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @param:ApplicationContext private val context: Context, 
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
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

    fun loadReportForEditing(reportId: String?) {
        if(reportId.isNullOrEmpty() || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = hydrometerRepository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false,
                        isCalculated = report.result != null
                    )
                }
            } else {
                _userMessage.emit(context.getString(R.string.error_loading_report))
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }
    
    fun onDataChange(newData: HydrometerData) {
        _uiState.update { it.copy(data = newData, result = null, isCalculated = false) }
    }
    
    fun addReading() {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.toMutableList()
            newList.add(HydrometerReadingPoint())
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.filterNot { it.id == id }
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    fun onReadingChanged(id: Int, time: String, reading: String, temp: String) {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.map { r ->
                if (r.id == id) r.copy(elapsedTime = time, hydrometerReading = reading, temperature = temp) else r
            }
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    fun calculateResults() {
        val state = _uiState.value
        val result = HydrometerCalculator.calculate(state.data)
        viewModelScope.launch {
            if (result == null) {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(result = null, isCalculated = false) }
            } else {
                _uiState.update { it.copy(result = result, isCalculated = true) }
            }
        }
    }

    fun loadExampleData() {
        val exampleReadings = listOf(
            HydrometerReadingPoint(id = 1, elapsedTime = "0.5", hydrometerReading = "45", temperature = "22"),
            HydrometerReadingPoint(id = 2, elapsedTime = "1.0", hydrometerReading = "42", temperature = "22"),
            HydrometerReadingPoint(id = 3, elapsedTime = "2.0", hydrometerReading = "38", temperature = "22"),
            HydrometerReadingPoint(id = 4, elapsedTime = "5.0", hydrometerReading = "33", temperature = "22"),
            HydrometerReadingPoint(id = 5, elapsedTime = "15.0", hydrometerReading = "25", temperature = "21"),
            HydrometerReadingPoint(id = 6, elapsedTime = "30.0", hydrometerReading = "20", temperature = "21"),
            HydrometerReadingPoint(id = 7, elapsedTime = "60.0", hydrometerReading = "15", temperature = "20"),
            HydrometerReadingPoint(id = 8, elapsedTime = "250.0", hydrometerReading = "10", temperature = "20"),
            HydrometerReadingPoint(id = 9, elapsedTime = "1440.0", hydrometerReading = "5", temperature = "20")
        )

        val exampleData = HydrometerData(
            hydrometerType = HydrometerType.H152,
            soilWeight = "50.0",
            specificGravity = "2.65",
            hygroscopicMoisture = "0.0",
            dispersingAgentCorrection = "5.0",
            meniscusCorrection = "1.0",
            zeroCorrection = "0.0",
            testTemperature = "20.0",
            hydrometerReadings = exampleReadings
        )

        _uiState.update {
            it.copy(
                data = exampleData,
                result = null,
                isCalculated = false,
                testInfo = it.testInfo.copy(
                    sampleNo = "EXAMPLE-001",
                    sampleDescription = "Example Silt/Clay Soil"
                )
            )
        }
    }
    
    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            val state = _uiState.value
            if (state.result == null) {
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
                val report = HydrometerReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId,
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )
                hydrometerRepository.saveReport(report)

                val lastPoint = state.result.hydrometerResultPoints.lastOrNull()
                val summaryText = if (lastPoint != null) "Finer: ${String.format(Locale.US, "%.1f", lastPoint.percentFiner)}% @ ${String.format(Locale.US, "%.4f", lastPoint.particleDiameter)}mm" else "Hydrometer Analysis Complete"
                val summary = ReportSummary(report.id, report.boreholeId, AppScreen.HYDROMETER.name, report.testInfo.sampleNo, report.testInfo.testDate, summaryText)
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
                val result = state.result ?: throw Exception(context.getString(R.string.no_results_available_error))

                val borehole = state.selectedBorehole ?: if(boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
                val project = if(borehole != null) projectRepository.getProjectById(borehole.projectId) else null
                
                val finalBorehole = borehole ?: Borehole(boreholeName = state.testInfo.boreholeNo.ifEmpty { "N/A" }, projectId = UUID.fromString("00000000-0000-0000-0000-000000000000"), depth = 0.0, latitude = 0.0, longitude = 0.0)
                val finalProject = project ?: Project(id = UUID.fromString("00000000-0000-0000-0000-000000000000"), projectName = "General Project", clientName = "Client", location = null)

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val tempFile = File(context.cacheDir, "Hydrometer_Report_${System.currentTimeMillis()}.pdf")

                pdfEngine.generateHydrometerReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    data = state.data,
                    result = result,
                    profile = profile,
                    testInfo = state.testInfo,
                    file = tempFile
                )

                val publicUri = saveFileToPublicDownloads(tempFile, "Hydrometer_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) {
                    launch(Dispatchers.Main) { onComplete(publicUri) }
                } else {
                    launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_to_downloads)) }
                }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.export_failed_generic)) }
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
            context.contentResolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { inputStream -> inputStream.copyTo(outputStream) }
            }
        }
    }

    fun clearData() {
        _uiState.update {
            it.copy(data = HydrometerData(), result = null, isCalculated = false, testInfo = it.testInfo.copy(sampleNo = "", sampleDescription = "", testedBy = "", checkedBy = ""))
        }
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
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "", sampleNo = "")) } }
}
