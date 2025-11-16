package com.example.soillab.correction

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

/**
 * حالة الواجهة (UI State) لشاشة تصحيح الحجم الزائد (ASTM D4718).
 */
data class OversizeCorrectionUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: OversizeCorrectionData = OversizeCorrectionData(),
    val result: OversizeCorrectionResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

/**
 * ViewModel لإدارة منطق وحالة شاشة تصحيح الحجم الزائد (ASTM D4718).
 */
class OversizeCorrectionViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(OversizeCorrectionUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // --- تحميل التقرير ---
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = OversizeCorrectionUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getOversizeCorrectionReportById(reportId)
            if (report != null) {
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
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

    // --- إدارة ربط الجسّة ---
    fun requestBoreholeLink() {
        viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name, sampleNo = "")
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "", sampleNo = "")
            )
        }
    }

    // --- تحديث مدخلات المستخدم ---
    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update {
                it.copy(
                    testInfo = newInfo.copy(
                        boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo
                    )
                )
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onDataChange(newData: OversizeCorrectionData) {
        _uiState.update { it.copy(data = newData, result = null) }
    }

    // --- الحساب ---
    fun calculate() {
        viewModelScope.launch {
            val result = SoilLogic.OversizeCorrectionCalculator.calculate(_uiState.value.data)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    // --- حفظ التقرير ---
    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = OversizeCorrectionReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId,
                        testInfo = state.testInfo,
                        data = state.data,
                        result = state.result
                    )
                    repository.saveOversizeCorrectionReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("OversizeVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحميل مثال ---
    fun loadExampleData() {
        viewModelScope.launch {
            val exampleData = OversizeCorrectionData(
                percentFine = "70",
                fineDryDensity = "1.95",
                fineWaterContent = "12.5",
                coarseSpecGravity = "2.68",
                coarseWaterContent = "2.0",
                unitWeightWater = "1.0"
            )
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Correction for Proctor (70% Fines)"),
                    data = exampleData,
                    result = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }
}