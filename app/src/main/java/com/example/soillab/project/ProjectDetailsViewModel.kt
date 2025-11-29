package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.project.Borehole // Corrected import
import com.example.soillab.project.Project // Corrected import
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

    // الحصول على معرف المشروع من معاملات التنقل
    private val projectId: String = savedStateHandle["projectId"] ?: ""

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        if (projectId.isNotBlank()) {
            loadProjectData()
        }
    }

    private fun loadProjectData() {
        viewModelScope.launch {
            // 1. جلب بيانات المشروع مرة واحدة
            val project = repository.getProjectById(projectId)

            if (project != null) {
                // 2. الاستماع لتدفق الجسات (Flow) لتحديث القائمة تلقائياً عند الإضافة/الحذف
                repository.getBoreholesForProject(UUID.fromString(projectId))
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
                boreholeId = UUID.randomUUID(), // Corrected parameter name and type
                projectId = UUID.fromString(projectId), // Corrected type
                boreholeName = name, // Corrected parameter name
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