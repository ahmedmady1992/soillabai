package com.example.soillab.directshear

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.directshear.repo.DirectShearRepository
import com.example.soillab.project.Borehole
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class DirectShearUiState(
    val report: DirectShearReport = DirectShearReport(),
    val isLoading: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class DirectShearViewModel @Inject constructor(
    private val repository: DirectShearRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(DirectShearUiState())
    val reportState: StateFlow<DirectShearReport> = _uiState.map { it.report }
        .stateIn(viewModelScope, SharingStarted.Lazily, DirectShearReport())

    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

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
                    report = DirectShearReport(
                        id = UUID.randomUUID().toString(),
                        boreholeId = boreholeId,
                        testInfo = it.report.testInfo.copy(boreholeNo = borehole?.boreholeName ?: "")
                    )
                )
            }
        }
    }

    fun loadReport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getReportById(id)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update { it.copy(report = report, selectedBorehole = linkedBorehole, isLoading = false) }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- New function to set selected Borehole ---
    fun setSelectedBorehole(borehole: Borehole?) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                report = it.report.copy(
                    boreholeId = borehole?.boreholeId?.toString() ?: "",
                    testInfo = it.report.testInfo.copy(boreholeNo = borehole?.boreholeName ?: "")
                )
            )
        }
    }

    // --- Handling Data Changes ---

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        updateReport { currentReport ->
            val info = if (_uiState.value.selectedBorehole != null) {
                newTestInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newTestInfo.boreholeNo)
            } else newTestInfo
            currentReport.copy(testInfo = info)
        }
    }

    fun onDataChanged(newData: DirectShearData) {
        updateReport { it.copy(data = newData, result = null) } // Reset results on data change
    }

    fun onSpecimenChanged(index: Int, specimen: DirectShearSpecimenPoint) {
        val currentData = _uiState.value.report.data
        if (index in currentData.specimens.indices) {
            // Create new list with modified item (since list is immutable)
            val updatedSpecimens = currentData.specimens.toMutableList().apply {
                this[index] = specimen
            }
            onDataChanged(currentData.copy(specimens = updatedSpecimens))
        }
    }

    fun addSpecimen() {
        val currentData = _uiState.value.report.data
        val newId = (currentData.specimens.maxOfOrNull { it.id } ?: 0) + 1
        val newSpecimen = DirectShearSpecimenPoint(id = newId)
        onDataChanged(currentData.copy(specimens = currentData.specimens + newSpecimen))
    }

    fun removeSpecimen(specimen: DirectShearSpecimenPoint) {
        val currentData = _uiState.value.report.data
        if (currentData.specimens.size > 1) {
            onDataChanged(currentData.copy(specimens = currentData.specimens.filter { it.id != specimen.id }))
        }
    }

    fun calculate() {
        val currentReport = _uiState.value.report
        val result = DirectShearCalculator.calculate(currentReport.data)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        } else {
            updateReport { it.copy(result = result) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        // Auto calculate if not done
        if (state.report.result == null) {
            calculate()
        }

        if (state.report.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_borehole_link_required) }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val reportToSave = state.report.copy(boreholeId = linkedBoreholeId)
                repository.saveReport(reportToSave)
                updateReport { it.copy(id = reportToSave.id, boreholeId = linkedBoreholeId) }

                // 2. حفظ الملخص [New]
                val result = reportToSave.result
                if (result != null) {
                    val summaryText = "C: ${String.format(Locale.US, "%.1f", result.peakCohesion)} kPa, Phi: ${String.format(Locale.US, "%.1f", result.peakFrictionAngle)}°"
                    val summary = ReportSummary(
                        reportId = reportToSave.id,
                        boreholeId = reportToSave.boreholeId,
                        testType = AppScreen.DIRECT_SHEAR.name,
                        sampleNo = reportToSave.testInfo.sampleNo,
                        testDate = reportToSave.testInfo.testDate,
                        summaryText = summaryText
                    )
                    reportDao.insertReportSummary(summary)
                }

                _userMessage.emit(R.string.success_report_saved)
            } catch (_: Exception) {
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun updateReport(transform: (DirectShearReport) -> DirectShearReport) {
        _uiState.update { it.copy(report = transform(it.report)) }
    }
}