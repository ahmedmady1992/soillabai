package com.example.soillab.aggquality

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

// --- حالة واجهة الوزن النوعي ---
data class SpecificGravityUiState(
    val testInfo: TestInfo = TestInfo(),
    val selectedTestType: GsTestType = GsTestType.FINE_SOIL, // الافتراضي هو التربة الناعمة
    val fineSoilData: GsFineSoilData = GsFineSoilData(),
    val coarseSoilData: GsCoarseSoilData = GsCoarseSoilData(),
    val result: GsResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null
)

// --- حالة واجهة المكافئ الرملي (Sand Equivalent) ---
data class SandEquivalentUiState(
    val testInfo: TestInfo = TestInfo(),
    // ملاحظة: data هنا غير قابلة للـ null لأنها حالة UI
    val data: SandEquivalentData = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1))),
    val result: SandEquivalentResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null
)

// --- ViewModel للمكافئ الرملي ---
class SandEquivalentViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SandEquivalentUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }
    fun onDataChange(newData: SandEquivalentData) = _uiState.update { it.copy(data = newData) }

    fun addReading() {
        _uiState.update { state ->
            val newId = (state.data.readings.maxOfOrNull { it.id } ?: 0) + 1
            val newReadings = state.data.readings + SandEquivalentReading(id = newId)
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val newReadings = state.data.readings.filter { it.id != id }
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun onReadingChange(id: Int, clay: String, sand: String) {
        _uiState.update { state ->
            val newReadings = state.data.readings.map {
                if (it.id == id) {
                    it.copy(clayReading = clay, sandReading = sand)
                } else {
                    it
                }
            }
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun calculate() {
        viewModelScope.launch {
            // ملاحظة: _uiState.value.data غير قابلة للـ null في هذا السياق
            val result = AggregateQualityCalculator.calculateSandEquivalent(_uiState.value.data)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    data = SandEquivalentExampleDataGenerator.generate(),
                    result = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || state.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = SandEquivalentReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = state.testInfo,
                        data = state.data,
                        result = state.result
                    )
                    repository.saveSandEquivalentReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SandEqViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- (السطر الذي كان يسبب الخطأ تم تصحيحه هنا) ---
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SandEquivalentUiState(data = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1))))
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getSandEquivalentReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        // 🟢 التصحيح: استخدام ?: لتوفير قيمة افتراضية غير قابلة للـ null
                        data = report.data ?: SandEquivalentData(),
                        result = report.result,
                        currentReportId = report.id,
                        isLoading = false
                    )
                }
            } ?: run {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
