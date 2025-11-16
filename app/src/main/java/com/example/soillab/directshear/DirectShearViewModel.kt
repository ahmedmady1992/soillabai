package com.example.soillab.directshear

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.directshear.repo.DirectShearRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// حالة واجهة القص المباشر
data class DirectShearUiState(
    val report: DirectShearReport = DirectShearReport(),
    val isLoading: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class DirectShearViewModel @Inject constructor(
    private val repository: DirectShearRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(DirectShearUiState())

    // 🟢 (تصحيح) استخدام _uiState.map بدلاً من الكتابة الخاطئة السابقة
    val reportState: StateFlow<DirectShearReport> = _uiState
        .map { it.report }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = DirectShearReport()
        )

    val uiState = _uiState.asStateFlow()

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
                    report = DirectShearReport(
                        id = UUID.randomUUID().toString(),
                        boreholeId = boreholeId,
                        testInfo = it.report.testInfo.copy(
                            boreholeNo = borehole?.name ?: ""
                        )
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

                _uiState.update {
                    it.copy(
                        report = report,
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

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            updateReport { it.copy(testInfo = newTestInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newTestInfo.boreholeNo)) }
        } else {
            updateReport { it.copy(testInfo = newTestInfo) }
        }
    }

    fun onDataChanged(newData: DirectShearData) {
        updateReport { it.copy(data = newData) }
    }

    fun onSpecimenChanged(index: Int, specimen: DirectShearSpecimenPoint) {
        val currentData = _uiState.value.report.data
        val updatedSpecimens = currentData.specimens.toMutableList()
        if (index >= 0 && index < updatedSpecimens.size) {
            updatedSpecimens[index] = specimen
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

    // --- الحساب والحفظ ---

    fun calculate() {
        val currentReport = _uiState.value.report

        // 🟢 (تصحيح) استدعاء الدالة مباشرة لأنها Top-level function في نفس الباكدج
        val result = calculateDirectShear(currentReport.data)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        } else {
            updateReport { it.copy(result = result) }
        }
    }

    fun saveReport() {
        val state = _uiState.value

        // التحقق من الحساب
        if (state.report.result == null) {
            calculate() // محاولة الحساب أولاً
            if (_uiState.value.report.result == null) { // إذا فشل الحساب
                return
            }
        }

        // التحقق من الربط
        if (state.report.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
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
                val reportToSave = state.report.copy(boreholeId = linkedBoreholeId)
                repository.saveReport(reportToSave)

                // تحديث الـ ID في الحالة في حال كان تقريراً جديداً
                updateReport { it.copy(id = reportToSave.id, boreholeId = linkedBoreholeId) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // دالة مساعدة لتحديث التقرير داخل الـ State
    private fun updateReport(transform: (DirectShearReport) -> DirectShearReport) {
        _uiState.update { it.copy(report = transform(it.report)) }
    }

    // --- إدارة الربط ---
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                report = it.report.copy(
                    testInfo = it.report.testInfo.copy(boreholeNo = borehole.name)
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                report = it.report.copy(
                    testInfo = it.report.testInfo.copy(boreholeNo = "")
                )
            )
        }
    }
}