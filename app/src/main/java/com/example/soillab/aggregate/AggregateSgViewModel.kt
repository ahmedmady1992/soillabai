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

data class AggregateSgUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    val coarseDryMass: String = "",
    val coarseSsdMass: String = "",
    val coarseSubmergedMass: String = "",
    val fineDryMass: String = "",
    val pycnometerWaterMass: String = "",
    val pycnometerSampleWaterMass: String = "",
    val fineSsdMass: String = "",
    val bulkDryGs: Double? = null,
    val bulkSsdGs: Double? = null,
    val apparentGs: Double? = null,
    val absorption: Double? = null,
    val isCalculated: Boolean = false,
    val error: String? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class AggregateSgViewModel @Inject constructor(
    private val repository: AggregatePropertiesRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(AggregateSgUiState())
    val uiState: StateFlow<AggregateSgUiState> = _uiState.asStateFlow()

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
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.boreholeName ?: ""),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getSgReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        coarseDryMass = report.data.coarseDryMass,
                        coarseSsdMass = report.data.coarseSsdMass,
                        coarseSubmergedMass = report.data.coarseSubmergedMass,
                        fineDryMass = report.data.fineDryMass,
                        pycnometerWaterMass = report.data.pycnometerWaterMass,
                        pycnometerSampleWaterMass = report.data.pycnometerSampleWaterMass,
                        fineSsdMass = report.data.fineSsdMass,
                        bulkDryGs = report.result?.bulkDryGs,
                        bulkSsdGs = report.result?.bulkSsdGs,
                        apparentGs = report.result?.apparentGs,
                        absorption = report.result?.absorption,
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

    // --- (مهم) دوال التحديث بأسماء متوافقة مع الشاشة ---
    fun onTestTypeChange(type: AggregateSgTestType) {
        _uiState.update { it.copy(testType = type) }
    }

    fun onCoarseInputChanged(dry: String, ssd: String, sub: String) {
        _uiState.update { it.copy(coarseDryMass = dry, coarseSsdMass = ssd, coarseSubmergedMass = sub) }
    }

    fun onFineInputChanged(dry: String, pycWater: String, pycSoilWater: String, ssd: String) {
        _uiState.update { it.copy(fineDryMass = dry, pycnometerWaterMass = pycWater, pycnometerSampleWaterMass = pycSoilWater, fineSsdMass = ssd) }
    }

    fun calculateSg() { // تم تغيير الاسم من calculate إلى calculateSg للتوافق
        val state = _uiState.value
        val data = AggregateSgData(
            coarseDryMass = state.coarseDryMass,
            coarseSsdMass = state.coarseSsdMass,
            coarseSubmergedMass = state.coarseSubmergedMass,
            fineDryMass = state.fineDryMass,
            pycnometerWaterMass = state.pycnometerWaterMass,
            pycnometerSampleWaterMass = state.pycnometerSampleWaterMass,
            fineSsdMass = state.fineSsdMass
        )

        val result = AggregateSgCalculator.calculate(data, state.testType)

        if (result != null) {
            _uiState.update {
                it.copy(
                    bulkDryGs = result.bulkDryGs,
                    bulkSsdGs = result.bulkSsdGs,
                    apparentGs = result.apparentGs,
                    absorption = result.absorption,
                    isCalculated = true,
                    error = null
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(isCalculated = false) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (!state.isCalculated) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        val selectedBorehole = state.selectedBorehole
        if (state.testInfo.boreholeNo.isBlank() && selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        val linkedBoreholeId = selectedBorehole?.boreholeId.toString() ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val data = AggregateSgData(
                    coarseDryMass = state.coarseDryMass,
                    coarseSsdMass = state.coarseSsdMass,
                    coarseSubmergedMass = state.coarseSubmergedMass,
                    fineDryMass = state.fineDryMass,
                    pycnometerWaterMass = state.pycnometerWaterMass,
                    pycnometerSampleWaterMass = state.pycnometerSampleWaterMass,
                    fineSsdMass = state.fineSsdMass
                )
                val result = AggregateSgResult(
                    bulkDryGs = state.bulkDryGs ?: 0.0,
                    bulkSsdGs = state.bulkSsdGs ?: 0.0,
                    apparentGs = state.apparentGs ?: 0.0,
                    absorption = state.absorption ?: 0.0
                )

                val report = AggregateSgReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = data,
                    result = result
                )
                repository.saveSgReport(report)

                val summaryText = "Bulk SG: ${String.format(Locale.US, "%.3f", result.bulkDryGs)}"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.AGGREGATE_SG.name, // 🟢 تصحيح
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

    fun getCurrentReport(): AggregateSgReport? {
        val state = _uiState.value
        if (!state.isCalculated || state.bulkDryGs == null || state.bulkSsdGs == null ||
            state.apparentGs == null || state.absorption == null) {
            return null
        }

        val data = AggregateSgData(
            coarseDryMass = state.coarseDryMass,
            coarseSsdMass = state.coarseSsdMass,
            coarseSubmergedMass = state.coarseSubmergedMass,
            fineDryMass = state.fineDryMass,
            pycnometerWaterMass = state.pycnometerWaterMass,
            pycnometerSampleWaterMass = state.pycnometerSampleWaterMass,
            fineSsdMass = state.fineSsdMass
        )
        val result = AggregateSgResult(
            bulkDryGs = state.bulkDryGs,
            bulkSsdGs = state.bulkSsdGs,
            apparentGs = state.apparentGs,
            absorption = state.absorption
        )

        return AggregateSgReport(
            id = state.currentReportId ?: UUID.randomUUID().toString(),
            boreholeId = state.selectedBorehole?.boreholeId.toString() ?: "",
            testInfo = state.testInfo,
            testType = state.testType,
            data = data,
            result = result
        )
    }

    // دوال الربط وتحديث البيانات الأخرى
    fun onTestInfoChange(newInfo: TestInfo) {
        val updatedInfo = if (_uiState.value.selectedBorehole != null) {
            newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)
        } else newInfo
        _uiState.update { it.copy(testInfo = updatedInfo) }
    }

    // (اختياري) إذا كنت تستخدم setTestType في مكان آخر، اتركها أو وحدها مع onTestTypeChange
    fun setTestType(type: AggregateSgTestType) { _uiState.update { it.copy(testType = type) } }

    // (اختياري) إذا كنت تستخدم updateCoarseInputs في مكان آخر
    fun updateCoarseInputs(dry: String, ssd: String, sub: String) {
        _uiState.update { it.copy(coarseDryMass = dry, coarseSsdMass = ssd, coarseSubmergedMass = sub) }
    }
    // (اختياري)
    fun updateFineInputs(dry: String, pycWater: String, pycSoilWater: String, ssd: String) {
        _uiState.update { it.copy(fineDryMass = dry, pycnometerWaterMass = pycWater, pycnometerSampleWaterMass = pycSoilWater, fineSsdMass = ssd) }
    }

    fun clearData() {
        _uiState.update {
            it.copy(
                coarseDryMass = "", coarseSsdMass = "", coarseSubmergedMass = "",
                fineDryMass = "", pycnometerWaterMass = "", pycnometerSampleWaterMass = "", fineSsdMass = "",
                bulkDryGs = null, bulkSsdGs = null, apparentGs = null, absorption = null,
                isCalculated = false, currentReportId = null
            )
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testType = AggregateSgTestType.COARSE,
                    coarseDryMass = "2000.0",
                    coarseSsdMass = "2020.0",
                    coarseSubmergedMass = "1270.0",
                    isCalculated = false,
                    bulkDryGs = null,
                    bulkSsdGs = null,
                    apparentGs = null,
                    absorption = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}