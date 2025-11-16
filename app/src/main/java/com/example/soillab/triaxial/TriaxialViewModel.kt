package com.example.soillab.triaxial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.directshear.TriaxialSpecimenPoint
import com.example.soillab.directshear.TriaxialTestData
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.TriaxialTestResult
import com.example.soillab.triaxial.repo.TriaxialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// 🟢 حالة واجهة المستخدم الموحدة
data class TriaxialUiState(
    val testInfo: TestInfo = TestInfo(),
    val specimens: List<TriaxialSpecimenPoint> = listOf(TriaxialSpecimenPoint(id = 1)),
    val result: TriaxialTestResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class TriaxialViewModel @Inject constructor(
    private val repository: TriaxialRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(TriaxialUiState())
    val uiState: StateFlow<TriaxialUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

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
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.name ?: ""),
                    currentReportId = null
                )
            }
        }
    }

    private fun loadReport(reportId: String) {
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
                        specimens = report.data.specimens,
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

    // --- إدارة العينات (Specimens) ---

    fun addSpecimen() {
        _uiState.update {
            val nextId = (it.specimens.maxOfOrNull { s -> s.id } ?: 0) + 1
            it.copy(specimens = it.specimens + TriaxialSpecimenPoint(id = nextId), result = null)
        }
    }

    fun removeSpecimen(index: Int) {
        if (_uiState.value.specimens.size > 1) {
            _uiState.update {
                val newList = it.specimens.toMutableList()
                newList.removeAt(index)
                it.copy(specimens = newList, result = null)
            }
        }
    }

    fun updateSpecimen(index: Int, updatedSpecimen: TriaxialSpecimenPoint) {
        _uiState.update {
            val newList = it.specimens.toMutableList()
            if (index in newList.indices) {
                newList[index] = updatedSpecimen
            }
            it.copy(specimens = newList, result = null)
        }
    }

    // --- الحسابات ---

    fun calculateResults() {
        val specimens = _uiState.value.specimens

        // 🟢 (تصحيح) استخدام الكائن الجديد TriaxialTestCalculator
        val result = TriaxialTestCalculator.calculate(TriaxialTestData(specimens = specimens))

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        } else {
            _uiState.update { it.copy(result = result) }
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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = TriaxialTestReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    data = TriaxialTestData(specimens = state.specimens),
                    result = state.result
                )
                repository.saveReport(report)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- إدارة الربط ---
    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.name)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}