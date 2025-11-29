
package com.example.soillab.aggquality

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.repo.AggQualityRepository
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.reports.PdfGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ClayLumpsViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClayLumpsUiState())
    val uiState: StateFlow<ClayLumpsUiState> = _uiState.asStateFlow()

    private val _uiEvents = Channel<UiEvent>()
    val uiEvents = _uiEvents.receiveAsFlow()

    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onDataChange(newData: ClayLumpsData) {
        _uiState.update { it.copy(data = newData) }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.boreholeName,
                    sampleNo = "" // Clear sample number for user to input
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null) }
    }

    fun calculate() {
        val data = _uiState.value.data
        val result = AggregateQualityCalculator.calculateClayLumps(data)

        if (result != null) {
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _uiEvents.send(UiEvent.ShowSnackbar("Please enter valid numeric values. Final weight cannot be greater than initial weight.")) }
        }
    }

    fun saveReport() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val selectedBorehole = currentState.selectedBorehole
            if (selectedBorehole == null) {
                _uiEvents.send(UiEvent.ShowSnackbar("Please link a borehole to this test."))
                _uiEvents.send(UiEvent.RequestBoreholeLink)
                return@launch
            }
            if(currentState.result == null){
                _uiEvents.send(UiEvent.ShowSnackbar("Please calculate the results before saving."))
                return@launch
            }


            val report = ClayLumpsReport(
                id = currentState.reportId ?: UUID.randomUUID().toString(),
                boreholeId = selectedBorehole.boreholeId.toString(),
                testInfo = currentState.testInfo,
                data = currentState.data,
                result = currentState.result
            )

            try {
                repository.saveClayLumpsReport(report)
                _uiState.update { it.copy(reportId = report.id) }
                _uiEvents.send(UiEvent.ShowSnackbar("Report saved successfully."))
            } catch (e: Exception) {
                _uiEvents.send(UiEvent.ShowSnackbar("Error saving report: ${e.message}"))
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getClayLumpsReport(reportId)


            if (report != null) {
                val borehole = projectRepository.getBoreholeById(report.boreholeId)
                _uiState.update {
                    it.copy(
                        reportId = report.id,
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        selectedBorehole = borehole,
                        isLoading = false
                    )
                }
            } else {
                 _uiState.update { it.copy(isLoading = false) }
                 _uiEvents.send(UiEvent.ShowSnackbar("Error loading report data."))
            }
        }
    }

    fun exportReportToPdf(context: Context) {
        viewModelScope.launch {
            val currentState = _uiState.value
            val selectedBorehole = currentState.selectedBorehole
            if (selectedBorehole == null || currentState.result == null) {
                _uiEvents.send(UiEvent.ShowSnackbar("Please link and calculate a report before exporting."))
                return@launch
            }

            val project = projectRepository.getProjectById(selectedBorehole.projectId)

            val report = ClayLumpsReport(
                id = currentState.reportId ?: UUID.randomUUID().toString(),
                boreholeId = selectedBorehole.boreholeId.toString(),
                testInfo = currentState.testInfo,
                data = currentState.data,
                result = currentState.result
            )

            if (project != null) {
                PdfGenerator.createClayLumpsPdf(context, report, project)
            } else {
                _uiEvents.send(UiEvent.ShowSnackbar("Could not find project details for exporting."))
            }
        }
    }


    fun loadExampleData() {
        _uiState.value = _uiState.value.copy(
            data = ClayLumpsData(
                initialWeight = "1250.5",
                finalWeight = "1241.0",
                specLimit = "1.0"
            ),
            result = null
        )
        viewModelScope.launch { _uiEvents.send(UiEvent.ShowSnackbar("Example data loaded. Press Calculate to view results.")) }
    }

    sealed class UiEvent {
        data class ShowSnackbar(val message: String) : UiEvent()
        data class ShowToast(val message: String): UiEvent()
        object RequestBoreholeLink : UiEvent()
    }
}

data class ClayLumpsUiState(
    val reportId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: ClayLumpsData = ClayLumpsData(),
    val result: ClayLumpsResult? = null,
    val selectedBorehole: Borehole? = null,
    val isLoading: Boolean = false,
)
