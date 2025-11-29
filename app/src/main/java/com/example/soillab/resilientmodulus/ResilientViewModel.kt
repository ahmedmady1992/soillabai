package com.example.soillab.resilientmodulus

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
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
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

// حالة واجهة معامل المرونة
data class ResilientModulusUiState(
    val testInfo: TestInfo = TestInfo(),
    val sampleHeight: String = "", // (mm)
    val sampleDiameter: String = "", // (mm)
    val testType: ModulusTestType = ModulusTestType.SUBGRADE,
    val sequences: List<ModulusTestPoint> = ResilientModulusExampleDataGenerator.getStandardSequences(ModulusTestType.SUBGRADE),
    val result: ResilientModulusResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class ResilientViewModel @Inject constructor(
    private val repository: ResilientModulusRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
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
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String) {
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
                        sampleHeight = report.sampleHeight.toString(),
                        sampleDiameter = report.sampleDiameter.toString(),
                        testType = report.testType,
                        sequences = report.sequences,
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

    // --- تحديث البيانات ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onSampleHeightChange(height: String) {
        _uiState.update { it.copy(sampleHeight = height) }
    }

    fun onSampleDiameterChange(diameter: String) {
        _uiState.update { it.copy(sampleDiameter = diameter) }
    }

    fun onTestTypeChange(testType: ModulusTestType) {
        _uiState.update {
            it.copy(
                testType = testType,
                sequences = ResilientModulusExampleDataGenerator.getStandardSequences(testType),
                result = null
            )
        }
    }

    fun onDeformationChange(index: Int, deformation: String) {
        _uiState.update { state ->
            val newSequences = state.sequences.mapIndexed { i, sequence ->
                if (i == index) {
                    sequence.copy(resilientDeformation_mm = deformation)
                } else {
                    sequence
                }
            }
            state.copy(sequences = newSequences, result = null)
        }
    }

    // --- الحساب ---
    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            val height = state.sampleHeight.toDoubleOrNull()
            val diameter = state.sampleDiameter.toDoubleOrNull()

            if (height == null || height <= 0 || diameter == null || diameter <= 0) {
                _userMessage.emit(R.string.error_invalid_sample_height)
                return@launch
            }

            if (state.sequences.any { it.resilientDeformation_mm.isBlank() }) {
                _userMessage.emit(R.string.error_fill_all_deformations)
                return@launch
            }

            _uiState.update { it.copy(isLoading = true) }
            val result = withContext(Dispatchers.Default) {
                ResilientModulusCalculator.calculate(
                    sequences = state.sequences,
                    sampleHeightMm = height,
                    sampleDiameterMm = diameter
                )
            }
            _uiState.update { it.copy(isLoading = false) }

            if (result == null) {
                _userMessage.emit(R.string.error_regression_failed)
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    // --- الحفظ ---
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
                // 1. حفظ التقرير التفصيلي
                val report = ResilientModulusReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    sampleHeight = state.sampleHeight.toDoubleOrNull() ?: 0.0,
                    sampleDiameter = state.sampleDiameter.toDoubleOrNull() ?: 0.0,
                    testType = state.testType,
                    sequences = state.sequences,
                    result = state.result
                )
                repository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "K1: ${String.format(Locale.US, "%.0f", state.result.k1)}, K2: ${String.format(Locale.US, "%.3f", state.result.k2)}, R²: ${String.format(Locale.US, "%.3f", state.result.rSquared)}"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.RESILIENT_MODULUS,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("MrViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحميل مثال ---
    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Subgrade Soil (AASHTO T-307)"),
                    sampleHeight = "152.4",
                    sampleDiameter = "71.1",
                    sequences = ResilientModulusExampleDataGenerator.generate(ModulusTestType.SUBGRADE)
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    // --- إدارة الربط ---
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name)
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "")
            )
        }
    }
}