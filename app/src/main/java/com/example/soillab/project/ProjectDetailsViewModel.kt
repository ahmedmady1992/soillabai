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
    private val projectId: UUID? = savedStateHandle.get<String>("projectId")?.let { uuidString ->
        android.util.Log.d("ProjectDetailsViewModel", "Received projectId string: $uuidString")
        try {
            UUID.fromString(uuidString)
        } catch (e: IllegalArgumentException) {
            android.util.Log.e("ProjectDetailsViewModel", "Failed to parse UUID: $uuidString", e)
            null // Set to null if invalid
        }
    }

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProjectData()
    }

    private fun loadProjectData() {
        viewModelScope.launch {
            // Only try to fetch project if projectId is not null
            if (projectId != null) {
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
            } else {
                // If projectId is null, no project to load
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun addBorehole(name: String, depth: String, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            if (projectId != null) {
                // Verify that the project exists before adding the borehole
                val projectExists = repository.getProjectById(projectId) != null
                if (projectExists) {
                    val newBorehole = Borehole(
                        boreholeId = UUID.randomUUID(),
                        projectId = projectId,
                        boreholeName = name,
                        depth = depth.toDoubleOrNull(),
                        latitude = latitude,
                        longitude = longitude
                    )
                    repository.saveBorehole(newBorehole)
                } else {
                    // Handle the case where the project does not exist
                    println("Error: Cannot add borehole, project with id $projectId not found.")
                }
            } else {
                // Handle the case where projectId is null
                println("Error: Cannot add borehole, projectId is null.")
            }
        }
    }

    fun deleteBorehole(boreholeId: String) {
        viewModelScope.launch {
            repository.deleteBorehole(boreholeId)
        }
    }
}
