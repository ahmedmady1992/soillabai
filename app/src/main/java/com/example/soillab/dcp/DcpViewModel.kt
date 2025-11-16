package com.example.soillab.dcp

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.dcp.repo.DcpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class DcpUiState(
    val testInfo: TestInfo = TestInfo(),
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
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    ),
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

    // --- تحديث البيانات ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun addReading() {
        _uiState.update {
            val newList = it.readings.toMutableList()
            newList.add(DcpReadingPoint())
            it.copy(readings = newList, isCalculated = false)
        }
    }

    fun removeReading(id: Int) {
        // لا تسمح بإزالة القراءة الأولى (0,0)
        if (_uiState.value.readings.any { it.id == id && it.cumulativeBlows == "0" }) {
            return
        }
        _uiState.update {
            val newList = it.readings.filterNot { reading -> reading.id == id }
            it.copy(readings = newList, isCalculated = false)
        }
    }

    fun onReadingChanged(id: Int, blows: String, penetration: String) {
        _uiState.update {
            val newList = it.readings.map { r ->
                if (r.id == id) {
                    r.copy(cumulativeBlows = blows, cumulativePenetration = penetration)
                } else {
                    r
                }
            }
            it.copy(readings = newList, isCalculated = false)
        }
    }

    // --- الحساب ---

    fun calculateDcpResults() {
        val readings = _uiState.value.readings
        // استخدام المنطق الموجود في DcpLogic (الذي يرجع List<DcpLayerResult>)
        val layerResults = DcpCalculator.calculateDcpAndCbr(readings)

        if (layerResults.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        // تجميع النتائج في كائن DcpResult واحد (بافتراض أننا نريد نتيجة إجمالية أو قائمة طبقات)
        // هنا سنأخذ متوسط الطبقات كقيمة إجمالية للعرض، ونحفظ القائمة كاملة
        val avgDcp = layerResults.map { it.dcpIndex }.average()
        val avgCbr = layerResults.map { it.estimatedCbr }.average()
        val totalDepth = layerResults.lastOrNull()?.endDepth ?: 0.0

        val result = DcpResult(
            startDepth = 0.0,
            endDepth = totalDepth,
            dcpIndex = avgDcp,
            estimatedCbr = avgCbr,
            layers = layerResults
        )

        _uiState.update { it.copy(result = result, isCalculated = true) }
    }

    // --- الحفظ والمسح ---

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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = DcpReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    readings = state.readings,
                    result = state.result
                )
                dcpRepository.saveReport(report)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun clearData() {
        _uiState.update {
            it.copy(
                readings = listOf(DcpReadingPoint(cumulativeBlows = "0", cumulativePenetration = "0")),
                result = null,
                isCalculated = false,
                currentReportId = null
            )
        }
    }

    // --- إدارة الربط ---
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name)
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "")
            )
        }
    }
}