package com.example.soillab.fwd

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.ProjectDao

import com.example.soillab.data.*
import com.example.soillab.fwd.repo.FwdRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.pow

// Event channel for communicating with the UI
sealed interface FwdScreenEvent {
    data class ShowErrorSnackbar(val messageResId: Int) : FwdScreenEvent
    data class ShowSuccessSnackbar(val messageResId: Int) : FwdScreenEvent
}

// --- Updated UI State ---
data class FwdUiState(
    // Identifiers
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,

    // Data
    val testInfo: TestInfo = TestInfo(),
    var plateRadius: String = "300",
    var appliedLoad: String = "40",
    val readings: List<FwdSensorReading> = emptyList(),
    val result: FwdResult? = null,

    // Interaction
    val isLoading: Boolean = false
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<FwdTest, FwdUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<FwdScreenEvent>()
    val events = eventChannel.receiveAsFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        readings = createDefaultReadings(),
                        isLoading = false
                    )
                }
            } else {
                repository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update { testDetails.toUiState() }
                } ?: run {
                    _uiState.update { it.copy(isLoading = false) }
                    eventChannel.send(FwdScreenEvent.ShowErrorSnackbar(R.string.error_report_not_found))
                }
            }
        }
    }
    
    private fun createDefaultReadings(): List<FwdSensorReading>{
        return listOf(
            FwdSensorReading(offsetMm = "0", deflectionMicrons = ""),
            FwdSensorReading(offsetMm = "300", deflectionMicrons = ""),
            FwdSensorReading(offsetMm = "600", deflectionMicrons = ""),
            FwdSensorReading(offsetMm = "900", deflectionMicrons = ""),
            FwdSensorReading(offsetMm = "1200", deflectionMicrons = ""),
            FwdSensorReading(offsetMm = "1500", deflectionMicrons = "")
        )
    }

    //region UI Event Handlers
    fun onTestInfoChange(info: TestInfo) { _uiState.update { it.copy(testInfo = info) } }
    fun onPlateRadiusChange(value: String) = _uiState.update { it.copy(plateRadius = value, result = null) }
    fun onAppliedLoadChange(value: String) = _uiState.update { it.copy(appliedLoad = value, result = null) }

    fun updateReading(id: String, value: String) {
        _uiState.update { state ->
            val newReadings = state.readings.map { 
                if (it.id == id) it.copy(deflectionMicrons = value) else it
            }
            state.copy(readings = newReadings, result = null)
        }
    }
    
    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }
    //endregion

    fun calculate() {
        val state = _uiState.value
        val loadKn = state.appliedLoad.toDoubleOrNull()
        val radiusMm = state.plateRadius.toDoubleOrNull()
        val centerDeflectionMicrons = state.readings.firstOrNull { it.offsetMm == "0" }?.deflectionMicrons?.toDoubleOrNull()

        if (loadKn != null && radiusMm != null && centerDeflectionMicrons != null && centerDeflectionMicrons > 0) {
            val poisson = 0.35
            val loadN = loadKn * 1000.0
            val deflectionMm = centerDeflectionMicrons / 1000.0
            val modulusMpa = (2 * (1 - poisson.pow(2)) * loadN) / (Math.PI * radiusMm * deflectionMm)

            val result = FwdResult(testId = state.testId, elasticModulus = modulusMpa)
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { eventChannel.send(FwdScreenEvent.ShowErrorSnackbar(R.string.error_invalid_numbers)) }
        }
    }
    
    override fun createSummary(test: FwdTest): ReportSummary {
        val result = _uiState.value.result
        val summaryText = if (result != null) {
            "E0: ${String.format(Locale.US, "%.1f", result.elasticModulus)} MPa"
        } else "No results"
        
        return ReportSummary(
            reportId = test.testId,
            boreholeId = test.boreholeId,
            testType = AppScreen.FWD.name,
            sampleNo = test.testInfo.sampleNo,
            testDate = test.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        
        if (state.boreholeId == null) {
             viewModelScope.launch { eventChannel.send(FwdScreenEvent.ShowErrorSnackbar(R.string.error_borehole_id_missing)) }
             return
        }

        if (state.result == null) {
            viewModelScope.launch { eventChannel.send(FwdScreenEvent.ShowErrorSnackbar(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = state.toEntity(state.testId, state.boreholeId!!)
        val readingEntities = state.readings.toEntities(state.testId)
        val resultEntity = state.result!!.copy(testId = state.testId)

        viewModelScope.launch {
            repository.saveTest(testEntity, readingEntities, resultEntity)
            
            val summary = createSummary(testEntity)
            reportDao.insertReportSummary(summary)
            
            eventChannel.send(FwdScreenEvent.ShowSuccessSnackbar(R.string.success_report_saved))
        }
    }
}
