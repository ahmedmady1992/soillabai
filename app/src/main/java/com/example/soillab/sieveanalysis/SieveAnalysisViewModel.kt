package com.example.soillab.sieveanalysis

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.sieveanalysis.repo.SieveRepository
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
import java.util.UUID
import javax.inject.Inject

// 🟢 الاعتماد على التعريفات في SieveModels.kt
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveSpecification

data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null,
    val selectedSpec: SieveSpecification? = null,
    val showingCustomSpecDialog: Boolean = false
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val repository: SieveRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    private val sieveLogic: SieveLogic,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState: StateFlow<SieveUiState> = _uiState.asStateFlow()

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
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.name ?: ""),
                    sieves = getDefaultSieves(),
                    currentReportId = null
                )
            }
        }
    }

    private fun getDefaultSieves(): List<Sieve> {
        return listOf(
            Sieve(name = "1 1/2\"", sizeMm = 37.5),
            Sieve(name = "1\"", sizeMm = 25.0),
            Sieve(name = "3/4\"", sizeMm = 19.0),
            Sieve(name = "1/2\"", sizeMm = 12.5),
            Sieve(name = "3/8\"", sizeMm = 9.5),
            Sieve(name = "No. 4", sizeMm = 4.75),
            Sieve(name = "No. 10", sizeMm = 2.00),
            Sieve(name = "No. 40", sizeMm = 0.425),
            Sieve(name = "No. 200", sizeMm = 0.075),
            Sieve(name = "Pan", sizeMm = 0.0, isPan = true)
        )
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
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
                        parameters = report.parameters,
                        sieves = report.sieves,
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

    fun onTestInfoChange(newInfo: TestInfo) {
        val updatedInfo = if (_uiState.value.selectedBorehole != null) {
            newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)
        } else newInfo
        _uiState.update { it.copy(testInfo = updatedInfo) }
    }

    fun onParameterChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(parameters = newParams) }
    }

    fun onSieveWeightChange(sieveId: String, weight: String) {
        val currentSieves = _uiState.value.sieves.map {
            if (it.id == sieveId) it.copy(retainedWeight = weight) else it
        }
        _uiState.update { it.copy(sieves = currentSieves, result = null) }
    }

    fun addSieve(name: String, size: Double) {
        val newSieve = Sieve(name = name, sizeMm = size)
        val currentSieves = _uiState.value.sieves.toMutableList()
        val panIndex = currentSieves.indexOfFirst { it.isPan }
        if (panIndex != -1) {
            currentSieves.add(panIndex, newSieve)
        } else {
            currentSieves.add(newSieve)
        }
        _uiState.update { it.copy(sieves = currentSieves) }
    }

    fun removeSieve(sieve: Sieve) {
        if (sieve.isPan) return
        val currentSieves = _uiState.value.sieves.filter { it.id != sieve.id }
        _uiState.update { it.copy(sieves = currentSieves) }
    }

    fun calculate() {
        viewModelScope.launch {
            try {
                val result = sieveLogic.calculate(
                    _uiState.value.sieves,
                    _uiState.value.parameters
                )
                _uiState.update { it.copy(result = result) }
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_invalid_numbers)
            }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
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
                val report = SieveAnalysisReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    parameters = state.parameters,
                    sieves = state.sieves,
                    result = state.result
                )
                repository.saveReport(report)

                val summaryText = state.result.classification?.let {
                    "${it.uscs.groupSymbol} / ${it.aashto.groupName}"
                } ?: "N/A"

                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.SIEVE_ANALYSIS.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SieveVM", "Save Error", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val exampleSieves = getDefaultSieves().map {
                when(it.name) {
                    "3/4\"" -> it.copy(retainedWeight = "0.0")
                    "3/8\"" -> it.copy(retainedWeight = "55.0")
                    "No. 4" -> it.copy(retainedWeight = "230.0")
                    "No. 10" -> it.copy(retainedWeight = "350.0")
                    "No. 40" -> it.copy(retainedWeight = "200.0")
                    "No. 200" -> it.copy(retainedWeight = "120.0")
                    "Pan" -> it.copy(retainedWeight = "45.0")
                    else -> it
                }
            }
            _uiState.update {
                it.copy(
                    sieves = exampleSieves,
                    parameters = it.parameters.copy(initialWeight = "1000.0"),
                    result = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.name)) }
    }
    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) }
    }

    fun updateSpec(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    fun showCustomSpecDialog(show: Boolean) {
        _uiState.update { it.copy(showingCustomSpecDialog = show) }
    }
}