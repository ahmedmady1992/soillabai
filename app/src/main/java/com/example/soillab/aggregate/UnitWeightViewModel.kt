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
import com.example.soillab.ui.auth.UserManager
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

// Mapper function to convert UiState to data entity
private fun UnitWeightUiState.toEntity(boreholeId: String): UnitWeightTest {
    val data = UnitWeightData(
        measureMass = this.measureMass,
        measurePlusAggMass = this.measurePlusAggMass,
        measureVolume = this.measureVolume,
        bulkDrySpecificGravity = this.bulkDrySpecificGravity
    )
    val result = UnitWeightResult(
        unitWeight = this.unitWeight ?: 0.0,
        voidsPercent = this.voidsPercent ?: 0.0
    )
    val testInfoToSave = this.testInfo.copy(
        testStandard = this.testInfo.testStandard.ifBlank { "ASTM C29" }
    )
    return UnitWeightTest(
        testId = this.currentReportId ?: UUID.randomUUID().toString(),
        boreholeId = boreholeId,
        testInfo = testInfoToSave,
        data = data,
        result = result
    )
}


@HiltViewModel
class UnitWeightViewModel @Inject constructor(
    private val repository: AggregatePropertiesRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val userManager: UserManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]
    
    // Helper to get safe boreholeId for database
    private val safeBoreholeId: String? = if (boreholeId == "new" || boreholeId.isBlank()) null else boreholeId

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
            val fetchedBorehole: Borehole? = safeBoreholeId?.let { projectRepository.getBoreholeById(it, currentUserId) }
            _uiState.update { currentState ->
                currentState.copy(
                    selectedBorehole = fetchedBorehole,
                    testInfo = currentState.testInfo.copy(
                        boreholeNo = fetchedBorehole?.boreholeName ?: "",
                        testStandard = "ASTM C29"
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val reportWithDetails = repository.getUnitWeightTestById(reportId, currentUserId)
            if (reportWithDetails != null) {
                val report = reportWithDetails.test
                val linkedBorehole = if (!report.boreholeId.isNullOrBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId, currentUserId)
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
                        currentReportId = report.testId,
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
            it.copy(
                measureMass = m.replace(',', '.'),
                measurePlusAggMass = s.replace(',', '.'),
                measureVolume = v.replace(',', '.'),
                bulkDrySpecificGravity = gs.replace(',', '.')
            )
        }
    }

    fun onDataChange(m: String, s: String, v: String, gs: String) = onInputChanged(m, s, v, gs)

    fun calculateResults() {
        val state = _uiState.value
        if (state.testInfo.sampleNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val data = UnitWeightData(
            measureMass = state.measureMass,
            measurePlusAggMass = state.measurePlusAggMass,
            measureVolume = state.measureVolume,
            bulkDrySpecificGravity = state.bulkDrySpecificGravity
        )
        
        val allInputsValid = state.measureMass.toDoubleOrNull() != null &&
                state.measurePlusAggMass.toDoubleOrNull() != null &&
                state.measureVolume.toDoubleOrNull() != null &&
                state.bulkDrySpecificGravity.toDoubleOrNull() != null

        if (!allInputsValid) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(isCalculated = false) }
            return
        }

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

    private fun createSummary(report: UnitWeightTest): ReportSummary {
        val summaryText = "Unit Wt: ${String.format(Locale.US, "%.1f", report.result?.unitWeight)} kg/m³"
        return ReportSummary(
            reportId = report.testId,
            boreholeId = report.boreholeId,
            testType = AppScreen.AGGREGATE_UNIT_WEIGHT.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val state = _uiState.value
        if (!state.isCalculated || state.testInfo.sampleNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: safeBoreholeId
        if (linkedBoreholeId == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_select_borehole) }
            return
        }

        val report = state.toEntity(linkedBoreholeId)
        
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repository.saveUnitWeightTest(report)
                val summary = createSummary(report)
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.testId, isLoading = false, testInfo = report.testInfo) }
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
            val linkedBoreholeId = _uiState.value.selectedBorehole?.boreholeId?.toString() ?: safeBoreholeId

            val sampleData = UnitWeightData(
                measureMass = "5.40",
                measurePlusAggMass = "22.30",
                measureVolume = "0.01",
                bulkDrySpecificGravity = "2.65"
            )
            val result = UnitWeightCalculator.calculate(sampleData)
            val report = UnitWeightTest(
                testId = UUID.randomUUID().toString(),
                boreholeId = linkedBoreholeId ?: "",
                testInfo = _uiState.value.testInfo.copy(sampleNo = "UW-SAMPLE", testedBy = "Auto-Generator", testStandard = "ASTM C29"),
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
                    currentReportId = report.testId
                )
            }
        }
    }

    private suspend fun saveReportInternal(report: UnitWeightTest) {
        try {
            repository.saveUnitWeightTest(report)
            val summary = createSummary(report)
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.success_report_saved)
        } catch (_: Exception) {
            _userMessage.emit(R.string.error_saving_report)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}
