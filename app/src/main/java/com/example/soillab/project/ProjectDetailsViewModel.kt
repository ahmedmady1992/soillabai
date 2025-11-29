package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProjectDetailsUiState(
    val project: Project? = null,
    val boreholes: List<Borehole> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectDetailsViewModel @Inject constructor(
    private val repository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Get project ID from navigation arguments and convert to UUID
    private val projectId: UUID = savedStateHandle.get<String>("projectId")?.let { uuidString ->
        try { UUID.fromString(uuidString) } catch (e: IllegalArgumentException) { UUID.randomUUID() } // Default to a random UUID if invalid
    } ?: UUID.randomUUID()

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProjectData()
    }

    private fun loadProjectData() {
        viewModelScope.launch {
            // 1. Fetch project data once
            val project = repository.getProjectById(projectId)

            if (project != null) {
                // 2. Listen to borehole flow to update list automatically
                repository.getBoreholesForProject(projectId)
                    .collect { boreholes ->
                        _uiState.update {
                            it.copy(
                                project = project,
                                boreholes = boreholes,
                                isLoading = false
                            )
                        }
                    }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun addBorehole(name: String, depth: String, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            val newBorehole = Borehole(
                boreholeId = UUID.randomUUID(),
                projectId = projectId, // projectId is now UUID
                boreholeName = name,
                depth = depth.toDoubleOrNull() ?: 0.0,
                latitude = latitude,
                longitude = longitude
            )
            repository.saveBorehole(newBorehole)
        }
    }

    fun deleteBorehole(boreholeId: String) {
        viewModelScope.launch {
            repository.deleteBorehole(boreholeId)
        }
    }
}