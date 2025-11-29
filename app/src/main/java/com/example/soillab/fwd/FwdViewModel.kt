package com.example.soillab.fwd

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.fwd.repo.FwdRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.pow

data class FwdUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    val readings: List<FwdSensorReading> = listOf(
        FwdSensorReading("0", ""),
        FwdSensorReading("300", ""),
        FwdSensorReading("600", ""),
        FwdSensorReading("900", ""),
        FwdSensorReading("1200", ""),
        FwdSensorReading("1500", "")
    ),
    val result: FwdResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val boreholeIdArg: String = savedStateHandle["boreholeId"] ?: ""

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // Removed _onRequestBoreholeLink and onRequestBoreholeLink

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            viewModelScope.launch {
                val borehole = if (boreholeIdArg.isNotEmpty()) projectRepository.getBoreholeById(boreholeIdArg) else null
                _uiState.update { it.copy(testInfo = it.testInfo.copy(boreholeNo = borehole?.boreholeName ?: ""), selectedBorehole = borehole) }
            }
        }
    }

    fun loadReport(id: String) { // Changed to public
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getFwdReportById(id)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        readings = report.readings,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(info: TestInfo) {
        _uiState.update { it.copy(testInfo = info) }
    }

    fun onRadiusChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(plateRadius = v)) }
    }

    fun onLoadChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(appliedLoad = v)) }
    }

    fun updateReading(index: Int, value: String) {
        _uiState.update { state ->
            val newReadings = state.readings.toMutableList()
            if (index in newReadings.indices) {
                newReadings[index] = newReadings[index].copy(deflectionMicrons = value)
            }
            state.copy(readings = newReadings, result = null)
        }
    }

    fun calculate() {
        val state = _uiState.value
        val loadKn = state.data.appliedLoad.toDoubleOrNull()
        val radiusMm = state.data.plateRadius.toDoubleOrNull()
        val centerDeflectionMicrons = state.readings.firstOrNull { it.offsetMm == "0" }?.deflectionMicrons?.toDoubleOrNull()

        if (loadKn != null && radiusMm != null && centerDeflectionMicrons != null && centerDeflectionMicrons > 0) {
            val poisson = 0.35
            val loadN = loadKn * 1000.0
            val deflectionMm = centerDeflectionMicrons / 1000.0
            val modulusMpa = (2 * (1 - poisson.pow(2)) * loadN) / (Math.PI * radiusMm * deflectionMm)

            val result = FwdResult(elasticModulus = modulusMpa)
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val currentBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeIdArg

        viewModelScope.launch(Dispatchers.IO) {

            // 🟢 (تصحيح) إعداد TestInfo ليحتوي على projectId
            val updatedTestInfo = state.testInfo.copy(
                projectId = "Default_Project" // أو القيمة الحقيقية إذا كانت متوفرة
            )

            val report = FwdReport(
                id = state.currentReportId ?: UUID.randomUUID().toString(),
                boreholeId = currentBoreholeId,
                testInfo = updatedTestInfo, // نمرر TestInfo المحدث
                data = state.data,
                readings = state.readings,
                result = state.result
            )
            repository.saveFwdReport(report)

            if (currentBoreholeId.isNotBlank()) {
                val summaryText = "E0: ${String.format(Locale.US, "%.1f", state.result.elasticModulus)} MPa"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = currentBoreholeId,
                    testType = AppScreen.FWD.name, // 🟢 تأكد من استخدام .name هنا للتوافق مع ReportSummary
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)
            }

            _uiState.update { it.copy(currentReportId = report.id) }
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = _uiState.value.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = _uiState.value.testInfo.copy(boreholeNo = "")) } }
}