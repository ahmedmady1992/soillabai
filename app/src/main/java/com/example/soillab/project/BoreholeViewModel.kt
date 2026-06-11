package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.repository.BoreholeReportRepository
import com.example.soillab.analysis.AiEngineeringAuditor
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val reports: List<ReportSummary> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isEditing: Boolean = false,
    val editedName: String = "",
    val editedDepth: String = "",
    val editedLat: String = "",
    val editedLon: String = "",
    val nameError: String? = null,
    val depthError: String? = null,
    val latError: String? = null,
    val lonError: String? = null
)

sealed interface BoreholeUiEvent {
    data class NameChanged(val name: String) : BoreholeUiEvent
    data class DepthChanged(val depth: String) : BoreholeUiEvent
    data class LatChanged(val lat: String) : BoreholeUiEvent
    data class LonChanged(val lon: String) : BoreholeUiEvent
    object EditClicked : BoreholeUiEvent
    object CancelEditClicked : BoreholeUiEvent
    object SaveClicked : BoreholeUiEvent
}


@HiltViewModel
class BoreholeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val projectDao: ProjectDao,
    private val userManager: UserManager,
    private val reportSummaryDao: ReportSummaryDao,
    private val boreholeReportRepository: BoreholeReportRepository,
    private val aiAuditor: AiEngineeringAuditor
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val boreholeId: String = checkNotNull(savedStateHandle["boreholeId"])

    private val _isEditingState = MutableStateFlow(
        BoreholeDetailsUiState(isEditing = false)
    )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<BoreholeDetailsUiState> = userManager.userIdFlow.flatMapLatest { userId ->
        val uid = userId ?: ""
        combine(
            projectDao.getBoreholeById(boreholeId, uid),
            reportSummaryDao.getReportSummariesForBorehole(boreholeId, uid),
            _isEditingState
        ) { borehole, summaries, editState ->
            BoreholeDetailsUiState(
                borehole = borehole,
                reports = summaries,
                isLoading = false,
                isEditing = editState.isEditing,
                editedName = if (editState.isEditing) editState.editedName else borehole?.boreholeName ?: "",
                editedDepth = if (editState.isEditing) editState.editedDepth else borehole?.depth?.toString() ?: "",
                editedLat = if (editState.isEditing) editState.editedLat else borehole?.latitude?.toString() ?: "",
                editedLon = if (editState.isEditing) editState.editedLon else borehole?.longitude?.toString() ?: ""
            )
        }
    }.catch { throwable ->
        emit(BoreholeDetailsUiState(isLoading = false, errorMessage = throwable.message))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BoreholeDetailsUiState(isLoading = true)
    )

    fun onEvent(event: BoreholeUiEvent) {
        when (event) {
            is BoreholeUiEvent.NameChanged -> _isEditingState.update { it.copy(editedName = event.name, nameError = null) }
            is BoreholeUiEvent.DepthChanged -> _isEditingState.update { it.copy(editedDepth = event.depth, depthError = null) }
            is BoreholeUiEvent.LatChanged -> _isEditingState.update { it.copy(editedLat = event.lat, latError = null) }
            is BoreholeUiEvent.LonChanged -> _isEditingState.update { it.copy(editedLon = event.lon, lonError = null) }
            BoreholeUiEvent.EditClicked -> _isEditingState.update { it.copy(isEditing = true) }
            BoreholeUiEvent.CancelEditClicked -> {
                val currentState = uiState.value
                _isEditingState.update {
                    it.copy(
                        isEditing = false,
                        editedName = currentState.borehole?.boreholeName ?: "",
                        editedDepth = currentState.borehole?.depth?.toString() ?: "",
                        editedLat = currentState.borehole?.latitude?.toString() ?: "",
                        editedLon = currentState.borehole?.longitude?.toString() ?: "",
                        nameError = null,
                        depthError = null,
                        latError = null,
                        lonError = null
                    )
                }
            }
            BoreholeUiEvent.SaveClicked -> validateAndSaveChanges()
        }
    }

    private fun validateAndSaveChanges() {
        val state = _isEditingState.value
        val name = state.editedName
        val depthStr = state.editedDepth
        val latStr = state.editedLat
        val lonStr = state.editedLon

        val isNameValid = name.isNotBlank()
        val depthVal = depthStr.toDoubleOrNull()
        val isDepthValid = depthStr.isBlank() || depthVal != null
        val latVal = latStr.toDoubleOrNull()
        val isLatValid = latStr.isBlank() || (latVal != null && latVal in -90.0..90.0)
        val lonVal = lonStr.toDoubleOrNull()
        val isLonValid = lonStr.isBlank() || (lonVal != null && lonVal in -180.0..180.0)

        if (isNameValid && isDepthValid && isLatValid && isLonValid) {
            val currentBorehole = uiState.value.borehole ?: return
            val updatedBorehole = currentBorehole.copy(
                boreholeName = name,
                depth = if (depthStr.isBlank()) null else depthVal,
                latitude = if (latStr.isBlank()) null else latVal,
                longitude = if (lonStr.isBlank()) null else lonVal
            )
            viewModelScope.launch {
                projectDao.updateBorehole(updatedBorehole)
                _isEditingState.update { it.copy(isEditing = false, nameError = null, depthError = null, latError = null, lonError = null) }
            }
        } else {
            _isEditingState.update {
                it.copy(
                    nameError = if (!isNameValid) "Name cannot be empty" else null,
                    depthError = if (!isDepthValid) "Invalid number format" else null,
                    latError = if (!isLatValid) "Invalid latitude (-90 to 90)" else null,
                    lonError = if (!isLonValid) "Invalid longitude (-180 to 180)" else null
                )
            }
        }
    }

    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            boreholeReportRepository.deleteReport(summary, currentUserId)
        }
    }

    fun syncReport(summary: ReportSummary) {
        viewModelScope.launch {
            boreholeReportRepository.syncReport(summary, currentUserId)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            boreholeReportRepository.loadSampleData(boreholeId, currentUserId)
        }
    }

    fun getBoreholeEngineeringContext(): String {
        val state = uiState.value
        val borehole = state.borehole ?: return "بيانات الجسة غير متوفرة."
        return aiAuditor.generateBoreholeContext(borehole, state.reports)
    }
}
