package com.example.soillab.aggregate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregatePropertiesRepository
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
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

data class UnitWeightUiState(
    val testInfo: TestInfo = TestInfo(),
    // --- مدخلات (ASTM C29) ---
    val measureMass: String = "", // (M) - كتلة الوعاء (kg)
    val measurePlusAggMass: String = "", // (S) - كتلة الوعاء + الركام (kg)
    val measureVolume: String = "", // (V) - حجم الوعاء (m³)
    val bulkDrySpecificGravity: String = "", // (Gs) - الوزن النوعي الجاف (من المرحلة 6)

    // --- النتائج ---
    val unitWeight: Double? = null, // (kg/m³)
    val voidsPercent: Double? = null, // (%)
    val isCalculated: Boolean = false,
    val error: String? = null,

    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class UnitWeightViewModel @Inject constructor(
    private val repository: AggregatePropertiesRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(UnitWeightUiState())
    val uiState: StateFlow<UnitWeightUiState> = _uiState.asStateFlow()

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

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getUnitWeightReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        measureMass = report.data.measureMass,
                        measurePlusAggMass = report.data.measurePlusAggMass,
                        measureVolume = report.data.measureVolume,
                        bulkDrySpecificGravity = report.data.bulkDrySpecificGravity,
                        unitWeight = report.result?.unitWeight,
                        voidsPercent = report.result?.voidsPercent,
                        isCalculated = report.result != null,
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

    // --- تحديث البيانات ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onInputChanged(
        m: String = _uiState.value.measureMass,
        s: String = _uiState.value.measurePlusAggMass,
        v: String = _uiState.value.measureVolume,
        gs: String = _uiState.value.bulkDrySpecificGravity
    ) {
        _uiState.update {
            it.copy(
                measureMass = m,
                measurePlusAggMass = s,
                measureVolume = v,
                bulkDrySpecificGravity = gs,
                isCalculated = false,
                error = null
            )
        }
    }

    // --- الحساب ---
    fun calculateResults() {
        val state = _uiState.value
        // استخدام كائن البيانات لتوحيد المنطق (أو استخدام البيانات الخام)
        val data = UnitWeightData(
            measureMass = state.measureMass,
            measurePlusAggMass = state.measurePlusAggMass,
            measureVolume = state.measureVolume,
            bulkDrySpecificGravity = state.bulkDrySpecificGravity
        )

        val result = UnitWeightCalculator.calculate(data)

        if (result != null) {
            _uiState.update {
                it.copy(
                    unitWeight = result.unitWeight,
                    voidsPercent = result.voidsPercent,
                    isCalculated = true,
                    error = null
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(error = "Invalid input data") }
        }
    }

    // --- الحفظ ---

    fun saveReport() {
        val state = _uiState.value

        if (!state.isCalculated || state.unitWeight == null) {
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
                val report = UnitWeightReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    data = UnitWeightData(
                        measureMass = state.measureMass,
                        measurePlusAggMass = state.measurePlusAggMass,
                        measureVolume = state.measureVolume,
                        bulkDrySpecificGravity = state.bulkDrySpecificGravity
                    ),
                    result = UnitWeightResult(
                        unitWeight = state.unitWeight,
                        voidsPercent = state.voidsPercent
                    )
                )
                repository.saveUnitWeightReport(report)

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
                measureMass = "", measurePlusAggMass = "", measureVolume = "", bulkDrySpecificGravity = "",
                unitWeight = null, voidsPercent = null, isCalculated = false, error = null, currentReportId = null
            )
        }
    }

    // --- إدارة الربط ---
    fun requestBoreholeLink() {
        viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) }
    }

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