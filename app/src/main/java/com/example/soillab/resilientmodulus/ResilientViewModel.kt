package com.example.soillab.resilientmodulus

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.resilientmodulus.repo.ResilientModulusRepository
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

// 🟢 التأكد من وجود الحقول المطلوبة في الحالة
data class ResilientModulusUiState(
    val testInfo: TestInfo = TestInfo(),
    val sampleHeight: String = "", // 🟢 تمت الإضافة
    val sampleDiameter: String = "", // 🟢 تمت الإضافة
    val testType: ModulusTestType = ModulusTestType.SUBGRADE,
    val sequences: List<ModulusTestPoint> = emptyList(), // 🟢 تمت الإضافة
    val result: ResilientModulusResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class ResilientViewModel @Inject constructor(
    private val repository: ResilientModulusRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(ResilientModulusUiState())
    val uiState: StateFlow<ResilientModulusUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        // تهيئة التسلسلات الافتراضية
        _uiState.update { it.copy(sequences = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE)) }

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
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.boreholeName ?: ""),
                    currentReportId = null
                )
            }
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

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        sequences = report.data,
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
            newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)
        } else newInfo
        _uiState.update { it.copy(testInfo = updatedInfo) }
    }

    // 🟢 دوال التحديث المفقودة
    fun onDimsChange(sampleHeight: String, sampleDiameter: String) { // تأكد من أسماء المعاملات
        _uiState.update { it.copy(sampleHeight = sampleHeight, sampleDiameter = sampleDiameter) }
    }

    fun onTestTypeChange(type: ModulusTestType) {
        val newSequences = ResilientModulusExampleDataGenerator.getStandardSequences(type)
        _uiState.update { it.copy(testType = type, sequences = newSequences) }
    }

    fun onSequenceUpdate(index: Int, deformation: String) {
        val currentSequences = _uiState.value.sequences.toMutableList()
        if (index in currentSequences.indices) {
            currentSequences[index] = currentSequences[index].copy(resilientDeformation_mm = deformation)
            _uiState.update { it.copy(sequences = currentSequences, result = null) }
        }
    }

    fun calculate() {
        val state = _uiState.value
        val h = state.sampleHeight.toDoubleOrNull() ?: 0.0
        val d = state.sampleDiameter.toDoubleOrNull() ?: 0.0

        val result = ResilientModulusCalculator.calculate(state.sequences, h, d)
        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null) }
        } else {
            _uiState.update { it.copy(result = result) }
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

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = ResilientModulusReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = state.sequences,
                    result = state.result
                )
                repository.saveReport(report)

                val summaryText = "Mr: ${String.format(Locale.US, "K1=%.0f, K2=%.2f", state.result.k1, state.result.k2)}"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.RESILIENT_MODULUS.name, // 🟢 تصحيح
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("MrVM", "Error saving", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Subgrade Soil"),
                    sampleHeight = "150.0",
                    sampleDiameter = "70.0",
                    sequences = ResilientModulusExampleDataGenerator.generate(ModulusTestType.SUBGRADE)
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}