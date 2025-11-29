package com.example.soillab.aggquality

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.aggquality.repo.AggQualityRepository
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

data class ParticleShapeUiState(
    val testInfo: TestInfo = TestInfo(),
    val particleShapeData: ParticleShapeData = ParticleShapeData(),
    val particleShapeResult: ParticleShapeResult? = null,
    val isLoading: Boolean = false,
    val currentParticleShapeReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class ParticleShapeViewModel @Inject constructor(
    private val repository: AggQualityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(ParticleShapeUiState())
    val uiState: StateFlow<ParticleShapeUiState> = _uiState.asStateFlow()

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
            val project = borehole?.let { projectRepository.getProjectById(it.projectId) }
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "",
                        projectName = project?.projectName ?: "",
                        clientName = project?.clientName ?: "",
                        location = project?.location ?: ""
                    ),
                    currentParticleShapeReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getParticleShapeReport(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        particleShapeData = report.data,
                        particleShapeResult = report.result,
                        currentParticleShapeReportId = report.id,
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
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    fun onDataChange(newData: ParticleShapeData) {
        _uiState.update { it.copy(particleShapeData = newData) }
    }

    fun calculate() {
        val result = AggregateQualityCalculator.calculateParticleShape(_uiState.value.particleShapeData)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(particleShapeResult = null) }
        } else {
            _uiState.update { it.copy(particleShapeResult = result) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.particleShapeResult == null) {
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

        val linkedBoreholeId = state.selectedBorehole?.boreholeId.toString() ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = ParticleShapeReport(
                    id = state.currentParticleShapeReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    data = state.particleShapeData,
                    result = state.particleShapeResult
                )
                repository.saveParticleShapeReport(report)

                val summaryText = "${state.particleShapeData.particleType.name}: ${String.format(Locale.US, "%.1f", state.particleShapeResult.percentExceedingRatio)}%"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.PARTICLE_SHAPE_TEST.name, 
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentParticleShapeReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun getCurrentReport(): ParticleShapeReport? {
        val state = _uiState.value
        if (state.currentParticleShapeReportId == null || state.particleShapeResult == null) {
            return null
        }
        val linkedBoreholeId = state.selectedBorehole?.boreholeId.toString() ?: boreholeId
        return ParticleShapeReport(
            id = state.currentParticleShapeReportId,
            boreholeId = linkedBoreholeId,
            testInfo = state.testInfo,
            data = state.particleShapeData,
            result = state.particleShapeResult
        )
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = ParticleShapeExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: ${example.data.particleType.name} (${example.data.ratio})"),
                    particleShapeData = example.data,
                    particleShapeResult = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(borehole.projectId)
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole.boreholeName,
                        projectName = project?.projectName ?: it.testInfo.projectName,
                        clientName = project?.clientName ?: it.testInfo.clientName,
                        location = project?.location ?: it.testInfo.location
                    )
                )
            }
        }
    }
    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) }
    }
}