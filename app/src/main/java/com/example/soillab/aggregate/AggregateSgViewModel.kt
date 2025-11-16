package com.example.soillab.aggregate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggregate.repo.AggregatePropertiesRepository
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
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

// 🟢 (تصحيح) إضافة testInfo إلى الحالة
data class AggregateSgUiState(
    val testInfo: TestInfo = TestInfo(), // 🟢 هذا كان مفقوداً
    val testType: AggregateSgTestType = AggregateSgTestType.COARSE,

    // --- Coarse Aggregate Inputs (ASTM C127) ---
    val coarseDryMass: String = "", // A
    val coarseSsdMass: String = "", // B
    val coarseSubmergedMass: String = "", // C

    // --- Fine Aggregate Inputs (ASTM C128) ---
    val fineDryMass: String = "", // A
    val pycnometerWaterMass: String = "", // B
    val pycnometerSampleWaterMass: String = "", // C
    val fineSsdMass: String = "", // S

    // --- Results ---
    val bulkDryGs: Double? = null,
    val bulkSsdGs: Double? = null,
    val apparentGs: Double? = null,
    val absorption: Double? = null,
    val isCalculated: Boolean = false,

    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class AggregateSgViewModel @Inject constructor(
    private val repository: AggregatePropertiesRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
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
                    testInfo = it.testInfo.copy( // الآن هذا يعمل لأن testInfo موجود في State
                        boreholeNo = borehole?.name ?: ""
                    ),
                    currentReportId = null
                )
            }
        }
    }

    // 🟢 (إضافة) الدالة المطلوبة للتحميل
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        loadReport(reportId)
    }

    private fun loadReport(reportId: String) {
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

    // --- Data Updates ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update {
                it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo))
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onTestTypeChange(type: AggregateSgTestType) {
        _uiState.update { it.copy(testType = type, isCalculated = false, bulkDryGs = null) }
    }

    // --- Input Updates ---
    fun onCoarseInputChanged(a: String, b: String, c: String) {
        _uiState.update {
            it.copy(
                coarseDryMass = a,
                coarseSsdMass = b,
                coarseSubmergedMass = c,
                isCalculated = false
            )
        }
    }

    fun onFineInputChanged(a: String, b: String, c: String, s: String) {
        _uiState.update {
            it.copy(
                fineDryMass = a,
                pycnometerWaterMass = b,
                pycnometerSampleWaterMass = c,
                fineSsdMass = s,
                isCalculated = false
            )
        }
    }

    fun calculateSg() {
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
                    isCalculated = true
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    // --- Save ---

    fun saveReport() {
        val state = _uiState.value

        if (!state.isCalculated || state.bulkDryGs == null) {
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
                val report = AggregateSgReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = AggregateSgData(
                        coarseDryMass = state.coarseDryMass,
                        coarseSsdMass = state.coarseSsdMass,
                        coarseSubmergedMass = state.coarseSubmergedMass,
                        fineDryMass = state.fineDryMass,
                        pycnometerWaterMass = state.pycnometerWaterMass,
                        pycnometerSampleWaterMass = state.pycnometerSampleWaterMass,
                        fineSsdMass = state.fineSsdMass
                    ),
                    result = AggregateSgResult(
                        bulkDryGs = state.bulkDryGs!!,
                        bulkSsdGs = state.bulkSsdGs!!,
                        apparentGs = state.apparentGs!!,
                        absorption = state.absorption!!
                    )
                )
                repository.saveSgReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "Bulk Dry Gs: ${String.format(Locale.US, "%.3f", state.bulkDryGs)} (Abs: ${String.format(Locale.US, "%.1f", state.absorption)}%)"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.AGGREGATE_SG,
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

    // --- Loading Example ---
    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testType = AggregateSgTestType.COARSE,
                    coarseDryMass = "2000.0",
                    coarseSsdMass = "2020.0",
                    coarseSubmergedMass = "1270.0",
                    isCalculated = false,
                    bulkDryGs = null, // مسح النتائج
                    bulkSsdGs = null,
                    apparentGs = null,
                    absorption = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }


    // --- Link Management ---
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