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

data class ClayLumpsUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: ClayLumpsData = ClayLumpsData(),
    val result: ClayLumpsResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null
)

class ClayLumpsViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ClayLumpsUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    fun onTestInfoChange(newInfo: TestInfo) = _uiState.update { it.copy(testInfo = newInfo) }

    fun onDataChange(newData: ClayLumpsData) {
        _uiState.update { it.copy(data = newData) }
    }

    fun calculate() {
        viewModelScope.launch {
            val result = AggregateQualityCalculator.calculateClayLumps(_uiState.value.data)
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
                    data = ClayLumpsExampleDataGenerator.generate(),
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
                    val report = ClayLumpsReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = state.testInfo,
                        data = state.data,
                        result = state.result
                    )
                    repository.saveClayLumpsReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("ClayLumpsViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = ClayLumpsUiState()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getClayLumpsReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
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
