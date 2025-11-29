package com.example.soillab.strength

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.strength.repo.MaterialStrengthRepository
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

data class MaterialStrengthUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: StrengthTestType = StrengthTestType.UCS,

    // --- مدخلات مشتركة ---
    val sampleDiameter: String = "", // (mm)
    val sampleHeight: String = "", // (mm)
    val peakLoad: String = "", // (kN)

    // --- مدخلات UCS ---
    val deformationAtPeak: String = "", // (mm)

    // --- النتائج ---
    val calculatedStress: Double? = null,
    val isCalculated: Boolean = false,
    val resultUnit: String = "MPa",

    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class MaterialStrengthViewModel @Inject constructor(
    private val repository: MaterialStrengthRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(MaterialStrengthUiState())
    val uiState: StateFlow<MaterialStrengthUiState> = _uiState.asStateFlow()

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
            val report = repository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        sampleDiameter = report.data.sampleDiameter,
                        sampleHeight = report.data.sampleHeight,
                        peakLoad = report.data.peakLoad,
                        deformationAtPeak = report.data.deformationAtPeak,
                        calculatedStress = report.result?.calculatedStress,
                        resultUnit = report.result?.resultUnit ?: "MPa",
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

    fun onTestTypeChange(type: StrengthTestType) {
        _uiState.update { it.copy(testType = type) }
        clearData()
    }

    fun onInputChanged(
        diameter: String = _uiState.value.sampleDiameter,
        height: String = _uiState.value.sampleHeight,
        load: String = _uiState.value.peakLoad,
        deformation: String = _uiState.value.deformationAtPeak
    ) {
        _uiState.update {
            it.copy(
                sampleDiameter = diameter,
                sampleHeight = height,
                peakLoad = load,
                deformationAtPeak = deformation,
                isCalculated = false,
                calculatedStress = null
            )
        }
    }

    // --- الحساب ---
    fun calculateStrength() {
        val state = _uiState.value
        val data = MaterialStrengthData(
            sampleDiameter = state.sampleDiameter,
            sampleHeight = state.sampleHeight,
            peakLoad = state.peakLoad,
            deformationAtPeak = state.deformationAtPeak
        )

        val result = MaterialStrengthCalculator.calculate(data, state.testType)

        if (result != null) {
            _uiState.update {
                it.copy(
                    calculatedStress = result.calculatedStress,
                    resultUnit = result.resultUnit,
                    isCalculated = true
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    // --- الحفظ ---
    fun saveReport() {
        val state = _uiState.value

        if (!state.isCalculated || state.calculatedStress == null) {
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
                val report = MaterialStrengthReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = MaterialStrengthData(
                        sampleDiameter = state.sampleDiameter,
                        sampleHeight = state.sampleHeight,
                        peakLoad = state.peakLoad,
                        deformationAtPeak = state.deformationAtPeak
                    ),
                    result = MaterialStrengthResult(
                        calculatedStress = state.calculatedStress,
                        resultUnit = state.resultUnit
                    )
                )
                repository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "Strength: ${String.format(Locale.US, "%.2f", state.calculatedStress)} ${state.resultUnit} (${state.testType})"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.MATERIAL_STRENGTH.name,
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
                sampleDiameter = "",
                sampleHeight = "",
                peakLoad = "",
                deformationAtPeak = "",
                calculatedStress = null,
                isCalculated = false,
                currentReportId = null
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