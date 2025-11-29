package com.example.soillab.dcp

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.dcp.repo.DcpRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class DcpUiState(
    val testInfo: TestInfo = TestInfo(),
    // نبدأ بقائمة تحتوي على نقطة البداية (0 ضربات، 0 اختراق)
    val readings: List<DcpReadingPoint> = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0")),
    val result: DcpResult? = null,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class DcpViewModel @Inject constructor(
    private val dcpRepository: DcpRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(DcpUiState())
    val uiState: StateFlow<DcpUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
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
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.name ?: ""),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = dcpRepository.getReportById(id)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        readings = report.readings,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false,
                        isCalculated = report.result != null
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun addReading() {
        _uiState.update {
            val newList = it.readings + DcpReadingPoint()
            it.copy(readings = newList, isCalculated = false)
        }
    }

    fun removeReading(index: Int) {
        if (index == 0 && _uiState.value.readings.firstOrNull()?.cumulativeBlows == "0") return

        if (index in _uiState.value.readings.indices) {
            val newList = _uiState.value.readings.toMutableList()
            newList.removeAt(index)
            _uiState.update { it.copy(readings = newList, isCalculated = false) }
        }
    }

    fun updateReading(index: Int, cumBlows: String, cumPenetration: String) {
        if (index in _uiState.value.readings.indices) {
            _uiState.update { state ->
                val newList = state.readings.toMutableList()
                newList[index] = newList[index].copy(
                    cumulativeBlows = cumBlows,
                    cumulativePenetration = cumPenetration
                )
                state.copy(readings = newList, isCalculated = false)
            }
        }
    }

    fun calculateResults() {
        val readings = _uiState.value.readings
        val layerResults = DcpCalculator.calculateDcpAndCbr(readings)

        if (layerResults.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val totalDepth = layerResults.lastOrNull()?.depthEnd ?: 0.0
        val result = DcpResult(layers = layerResults, totalDepth = totalDepth)

        _uiState.update { it.copy(result = result, isCalculated = true) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (!state.isCalculated || state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.id ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val report = DcpReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    readings = state.readings,
                    result = state.result
                )
                dcpRepository.saveReport(report)

                // 2. حفظ الملخص [New]
                // استخدام نتيجة أول طبقة كملخص أو المتوسط
                val avgCbr = state.result.layers.map { it.estimatedCbr }.average()
                val summaryText = "Avg CBR: ${String.format(Locale.US, "%.1f", avgCbr)}%, Depth: ${String.format(Locale.US, "%.0f", state.result.totalDepth)}mm"

                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.DCP,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.name)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}