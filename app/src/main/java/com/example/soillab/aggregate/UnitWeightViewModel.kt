package com.example.soillab.aggregate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregatePropertiesRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.repository.ProjectRepository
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

data class UnitWeightUiState(
    val testInfo: TestInfo = TestInfo(),
    val measureMass: String = "",
    val measurePlusAggMass: String = "",
    val measureVolume: String = "",
    val bulkDrySpecificGravity: String = "",
    val unitWeight: Double? = null,
    val voidsPercent: Double? = null,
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
    private val reportDao: ReportDao,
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
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val fetchedBorehole: Borehole? = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update { currentState ->
                currentState.copy(
                    selectedBorehole = fetchedBorehole,
                    testInfo = currentState.testInfo.copy(boreholeNo = fetchedBorehole?.boreholeName ?: ""),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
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

    fun onTestInfoChange(newInfo: TestInfo) {
        val updatedInfo = if (_uiState.value.selectedBorehole != null) {
            newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)
        } else newInfo
        _uiState.update { it.copy(testInfo = updatedInfo) }
    }

    fun onInputChanged(m: String, s: String, v: String, gs: String) {
        _uiState.update {
            it.copy(measureMass = m, measurePlusAggMass = s, measureVolume = v, bulkDrySpecificGravity = gs)
        }
    }

    fun onDataChange(m: String, s: String, v: String, gs: String) = onInputChanged(m, s, v, gs)

    fun calculateResults() {
        val state = _uiState.value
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
        }
        else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(isCalculated = false) }
        }
    }
    
    fun calculate() = calculateResults()

    fun saveReport() {
        val state = _uiState.value
        if (!state.isCalculated) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // تحقق من رقم العينة
        if (state.testInfo.sampleNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val selectedBorehole = state.selectedBorehole
        val linkedBoreholeId = selectedBorehole?.boreholeId?.toString() ?: boreholeId
        
        // تحقق من ربط الجسة لمنع الانهيار
        if (linkedBoreholeId.isEmpty()) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val data = UnitWeightData(
                    measureMass = state.measureMass,
                    measurePlusAggMass = state.measurePlusAggMass,
                    measureVolume = state.measureVolume,
                    bulkDrySpecificGravity = state.bulkDrySpecificGravity
                )
                val result = UnitWeightResult(
                    unitWeight = state.unitWeight ?: 0.0,
                    voidsPercent = state.voidsPercent
                )

                val report = UnitWeightReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    data = data,
                    result = result
                )
                repository.saveUnitWeightReport(report)

                val summaryText = "Unit Wt: ${String.format(Locale.US, "%.1f", result.unitWeight)} kg/m³"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.AGGREGATE_UNIT_WEIGHT.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (_: Exception) {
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

    fun loadAndSaveSampleData() {
        viewModelScope.launch {
            val linkedBoreholeId = _uiState.value.selectedBorehole?.boreholeId?.toString() ?: boreholeId

            if (linkedBoreholeId.isEmpty()) {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
                return@launch
            }

            val sampleData = UnitWeightData(
                measureMass = "5.40",
                measurePlusAggMass = "22.30",
                measureVolume = "0.01",
                bulkDrySpecificGravity = "2.65"
            )
            val result = UnitWeightCalculator.calculate(sampleData)
            val report = UnitWeightReport(
                id = UUID.randomUUID().toString(),
                boreholeId = linkedBoreholeId,
                testInfo = _uiState.value.testInfo.copy(sampleNo = "UW-SAMPLE", testedBy = "Auto-Generator"),
                data = sampleData,
                result = result
            )
            
            saveReportInternal(report)
            _uiState.update {
                it.copy(
                    measureMass = sampleData.measureMass,
                    measurePlusAggMass = sampleData.measurePlusAggMass,
                    measureVolume = sampleData.measureVolume,
                    bulkDrySpecificGravity = sampleData.bulkDrySpecificGravity,
                    unitWeight = result?.unitWeight,
                    voidsPercent = result?.voidsPercent,
                    isCalculated = result != null,
                    currentReportId = report.id
                )
            }
        }
    }

    private suspend fun saveReportInternal(report: UnitWeightReport) {
        try {
            repository.saveUnitWeightReport(report)
            val summaryText = "Unit Wt: ${String.format(Locale.US, "%.1f", report.result?.unitWeight ?: 0.0)} kg/m³"
            val summary = ReportSummary(
                reportId = report.id,
                boreholeId = report.boreholeId,
                testType = AppScreen.AGGREGATE_UNIT_WEIGHT.name,
                sampleNo = report.testInfo.sampleNo,
                testDate = report.testInfo.testDate,
                summaryText = summaryText
            )
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.success_report_saved)
        } catch (e: Exception) {
            _userMessage.emit(R.string.error_saving_report)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}
