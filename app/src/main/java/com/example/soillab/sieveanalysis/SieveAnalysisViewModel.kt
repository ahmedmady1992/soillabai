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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null,
    val availableSpecs: List<SieveSpecification> = emptyList(),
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
        setupReactiveCalculation()
        loadSpecifications()

        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun loadSpecifications() {
        _uiState.update { it.copy(availableSpecs = sieveLogic.getStandardSpecifications()) }
    }

    @OptIn(FlowPreview::class)
    private fun setupReactiveCalculation() {
        combine(
            _uiState.map { it.sieves }.distinctUntilChanged(),
            _uiState.map { it.parameters }.distinctUntilChanged(),
            _uiState.map { it.selectedSpec }.distinctUntilChanged()
        ) { sieves, params, spec ->
            Triple(sieves, params, spec)
        }
            .debounce(300L)
            .onEach { (sieves, params, spec) ->
                if (sieves.isNotEmpty() && params.initialWeight.isNotEmpty()) {
                    calculateInBackground(sieves, params, spec)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun calculateInBackground(sieves: List<Sieve>, params: ClassificationParameters, spec: SieveSpecification?) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val result = sieveLogic.calculate(sieves, params, spec)
                _uiState.update { it.copy(result = result) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.name ?: ""),
                    sieves = sieveLogic.getSievesForType(SampleType.SOIL), // Default
                    currentReportId = null
                )
            }
        }
    }

    fun onSampleTypeChanged(type: SampleType) {
        if (_uiState.value.parameters.sampleType == type) return

        val currentSieves = _uiState.value.sieves
        val newTemplate = sieveLogic.getSievesForType(type)

        val newSieves = newTemplate.map { templateSieve ->
            val match = currentSieves.find { it.sizeMm == templateSieve.sizeMm }
            if (match != null) {
                templateSieve.copy(retainedWeight = match.retainedWeight)
            } else {
                templateSieve
            }
        }

        _uiState.update {
            it.copy(
                parameters = it.parameters.copy(sampleType = type),
                sieves = newSieves,
                selectedSpec = if (type == SampleType.SOIL) null else it.selectedSpec
            )
        }
    }

    fun onSpecSelected(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    // 🟢 تحديث الدالة لتستقبل قائمة الحدود
    fun createCustomSpec(name: String, limits: List<SpecLimit>) {
        val newSpec = SieveSpecification(
            name = name,
            limits = limits,
            isCustom = true,
            category = "Custom"
        )

        _uiState.update {
            it.copy(
                availableSpecs = it.availableSpecs + newSpec,
                selectedSpec = newSpec
            )
        }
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

                val spec = _uiState.value.availableSpecs.find { it.id == report.selectedSpecId }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        parameters = report.parameters,
                        sieves = report.sieves,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        selectedSpec = spec,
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

    fun onParameterChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(parameters = newParams) }
    }

    fun onSieveWeightChange(sieveId: String, weight: String) {
        val currentSieves = _uiState.value.sieves.map {
            if (it.id == sieveId) it.copy(retainedWeight = weight) else it
        }
        _uiState.update { it.copy(sieves = currentSieves) }
    }

    fun addSieve(name: String, size: Double) {
        val newSieve = Sieve(name = name, sizeMm = size)
        val currentSieves = _uiState.value.sieves.toMutableList()
        val panIndex = currentSieves.indexOfFirst { it.isPan }
        if (panIndex != -1) currentSieves.add(panIndex, newSieve) else currentSieves.add(newSieve)
        _uiState.update { it.copy(sieves = currentSieves) }
    }

    fun removeSieve(sieve: Sieve) {
        if (sieve.isPan) return
        val currentSieves = _uiState.value.sieves.filter { it.id != sieve.id }
        _uiState.update { it.copy(sieves = currentSieves) }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) return

        val linkedBoreholeId = state.selectedBorehole?.id ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = SieveAnalysisReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    parameters = state.parameters,
                    sieves = state.sieves,
                    result = state.result,
                    selectedSpecId = state.selectedSpec?.id
                )
                repository.saveReport(report)

                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
            }
        }
    }

    fun loadExampleData() {
        // Example implementation
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.name)) }
    }
    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) }
    }
}