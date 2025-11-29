package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.repository.BoreholeReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * BoreholeDetailsUiState
 */
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val reports: List<ReportSummary> = emptyList(),
    val isLoading: Boolean = true,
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
    private val reportSummaryDao: ReportSummaryDao, // Updated to use ReportSummaryDao
    private val boreholeReportRepository: BoreholeReportRepository
) : ViewModel() {

    private val boreholeId: String = checkNotNull(savedStateHandle["boreholeId"])
    private val _uiState = MutableStateFlow(BoreholeDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadBoreholeData()
    }

    private fun loadBoreholeData() {
        viewModelScope.launch {
            combine(
                projectDao.getBoreholeFlow(boreholeId),
                reportSummaryDao.getReportSummariesForBorehole(boreholeId) // Fetch summaries from index table
            ) { borehole, summaries ->
                _uiState.update {
                    it.copy(
                        borehole = borehole,
                        reports = summaries,
                        isLoading = false,
                        editedName = if (it.isEditing) it.editedName else borehole?.boreholeName ?: "",
                        editedDepth = if (it.isEditing) it.editedDepth else borehole?.depth?.toString() ?: "",
                        editedLat = if (it.isEditing) it.editedLat else borehole?.latitude?.toString() ?: "",
                        editedLon = if (it.isEditing) it.editedLon else borehole?.longitude?.toString() ?: ""
                    )
                }
            }.collect {} 
        }
    }

    fun onEvent(event: BoreholeUiEvent) {
        when (event) {
            is BoreholeUiEvent.NameChanged -> _uiState.update { it.copy(editedName = event.name, nameError = null) }
            is BoreholeUiEvent.DepthChanged -> _uiState.update { it.copy(editedDepth = event.depth, depthError = null) }
            is BoreholeUiEvent.LatChanged -> _uiState.update { it.copy(editedLat = event.lat, latError = null) }
            is BoreholeUiEvent.LonChanged -> _uiState.update { it.copy(editedLon = event.lon, lonError = null) }
            BoreholeUiEvent.EditClicked -> _uiState.update { it.copy(isEditing = true) }
            BoreholeUiEvent.CancelEditClicked -> {
                _uiState.update {
                    it.copy(
                        isEditing = false,
                        editedName = it.borehole?.boreholeName ?: "",
                        editedDepth = it.borehole?.depth?.toString() ?: "",
                        editedLat = it.borehole?.latitude?.toString() ?: "",
                        editedLon = it.borehole?.longitude?.toString() ?: "",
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
        val state = _uiState.value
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
            val currentBorehole = state.borehole ?: return
            val updatedBorehole = currentBorehole.copy(
                boreholeName = name,
                depth = if (depthStr.isBlank()) null else depthVal,
                latitude = if (latStr.isBlank()) null else latVal,
                longitude = if (lonStr.isBlank()) null else lonVal
            )
            viewModelScope.launch {
                projectDao.updateBorehole(updatedBorehole)
                _uiState.update { it.copy(isEditing = false, nameError = null, depthError = null, latError = null, lonError = null) }
            }
        } else {
            _uiState.update {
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
            boreholeReportRepository.deleteReport(summary)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            boreholeReportRepository.loadSampleData(boreholeId)
        }
    }
}
