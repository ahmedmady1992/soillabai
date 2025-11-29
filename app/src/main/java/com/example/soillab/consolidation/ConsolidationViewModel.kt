package com.example.soillab.consolidation
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.consolidation.repo.ConsolidationRepository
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
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ConsolidationViewModel @Inject constructor(
    private val repository: ConsolidationRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _reportState = MutableStateFlow(ConsolidationTestReport())
    val reportState: StateFlow<ConsolidationTestReport> = _reportState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage: SharedFlow<Int> = _userMessage.asSharedFlow()


    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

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
            _reportState.update {
                ConsolidationTestReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.boreholeName ?: ""),
                    selectedBorehole = borehole
                )
            }
        }
    }

    fun loadReport(id: String) {
        viewModelScope.launch {
            val report = repository.getReportById(id)
            if (report != null) {
                _reportState.value = report
            } else {
                _userMessage.emit(R.string.error_loading_report)
            }
        }
    }

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.update { it.copy(testInfo = newTestInfo) }
    }

    fun onDataChanged(newData: ConsolidationData) {
        _reportState.update { it.copy(data = newData) }
    }

    fun onReadingChanged(index: Int, reading: ConsolidationReading) {
        _reportState.update { currentState ->
            val updatedReadings = currentState.data.readings.toMutableList().also {
                if (index in it.indices) it[index] = reading
            }
            currentState.copy(data = currentState.data.copy(readings = updatedReadings))
        }
    }

    fun addReading() {
        _reportState.update { currentState ->
            val newReading = ConsolidationReading(pressure = "", finalDialReading = "")
            val updatedReadings = currentState.data.readings + newReading
            currentState.copy(data = currentState.data.copy(readings = updatedReadings))
        }
    }

    fun removeReading(index: Int) {
        _reportState.update { currentState ->
            if (currentState.data.readings.size > 1) {
                val updatedReadings = currentState.data.readings.toMutableList().apply { removeAt(index) }
                currentState.copy(data = currentState.data.copy(readings = updatedReadings))
            } else {
                viewModelScope.launch { _userMessage.emit(R.string.error_at_least_one_point) }
                currentState
            }
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _reportState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.boreholeName,
                    sampleNo = "",
                    description = ""
                )
            )
        }
    }

    fun requestBoreholeLink() {
        if (_reportState.value.selectedBorehole != null) {
            _reportState.update {
                it.copy(boreholeId = "", selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = ""))
            }
        }
    }

    fun calculate() {
        val result = calculateConsolidation(_reportState.value.data)
        if (result != null) {
            _reportState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_calculation_failed) }
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            if (_reportState.value.boreholeId.isEmpty()) {
                _userMessage.emit(R.string.error_borehole_link_required)
                return@launch
            }
            calculate()
            val currentState = _reportState.value
            val currentResult = currentState.result // Create a local immutable variable
            if (currentResult == null) {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                return@launch
            }

            repository.saveReport(currentState)

            val summaryText = "Cc: ${String.format(Locale.US, "%.3f", currentResult.compressionIndex)}, Cr: ${String.format(Locale.US, "%.3f", currentResult.recompressionIndex)}"
            val summary = ReportSummary(
                reportId = currentState.id,
                boreholeId = currentState.boreholeId,
                testType = AppScreen.CONSOLIDATION_TEST.name,
                sampleNo = currentState.testInfo.sampleNo,
                testDate = currentState.testInfo.testDate,
                summaryText = summaryText
            )
            reportDao.insertReportSummary(summary)
            _userMessage.emit(R.string.report_saved_success)
        }
    }

    fun loadExampleData() {
        // As ConsolidationModels.kt has been rolled back, ConsolidationData.getExampleData() is not available.
        // I'll provide a default ConsolidationData with some initial readings.
        _reportState.update {
            it.copy(data = ConsolidationData(
                sampleHeight = "25.4",
                sampleDiameter = "63.5",
                specificGravity = "2.70",
                initialMoisture = "",
                finalMoisture = "",
                readings = listOf(
                    ConsolidationReading(pressure = "25", finalDialReading = ""),
                    ConsolidationReading(pressure = "50", finalDialReading = ""),
                    ConsolidationReading(pressure = "100", finalDialReading = ""),
                )
            ))
        }
        viewModelScope.launch {
            _userMessage.emit(R.string.example_data_loaded)
        }
    }
}
