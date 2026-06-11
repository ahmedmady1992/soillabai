package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.ui.auth.UserManager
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
    private val userManager: UserManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val projectId: String? = savedStateHandle.get<String>("projectId")

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProjectData()
    }

    private fun loadProjectData() {
        viewModelScope.launch {
            if (projectId != null) {
                val project = repository.getProjectById(projectId, currentUserId)
                if (project != null) {
                    repository.getBoreholesForProject(projectId, currentUserId)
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
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun addBorehole(name: String, depth: String, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            if (projectId != null) {
                val projectExists = repository.getProjectById(projectId, currentUserId) != null
                if (projectExists) {
                    val newBorehole = Borehole(
                        boreholeId = UUID.randomUUID().toString(),
                        userId = currentUserId,
                        projectId = projectId,
                        boreholeName = name,
                        depth = depth.toDoubleOrNull(),
                        latitude = latitude,
                        longitude = longitude
                    )
                    repository.saveBorehole(newBorehole)
                }
            }
        }
    }

    fun deleteBorehole(boreholeId: String) {
        viewModelScope.launch {
            repository.deleteBorehole(boreholeId, currentUserId)
        }
    }
}
