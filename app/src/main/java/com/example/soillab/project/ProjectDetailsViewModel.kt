package com.example.soillab.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// حالة واجهة عرض تفاصيل المشروع (الجسّات)
data class ProjectDetailsUiState(
    val project: Project? = null,
    val boreholes: List<Borehole> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ProjectDetailsViewModel @Inject constructor(
    private val repository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    private var currentProjectId: String? = null

    fun loadProject(projectId: String) {
        // تجنب إعادة التحميل إذا كانت نفس البيانات
        if (projectId == currentProjectId && _uiState.value.project != null) return

        currentProjectId = projectId
        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            // 1. جلب المشروع
            val project = repository.getProjectById(projectId)

            // 2. الاستماع لتدفق الجسّات الخاصة بهذا المشروع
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
        }
    }

    // دالة لإضافة جسّة جديدة لهذا المشروع
    fun addBorehole(name: String, depth: String, latitude: Double?, longitude: Double?) {
        val projectId = currentProjectId ?: return
        val depthDouble = depth.toDoubleOrNull() ?: 0.0

        viewModelScope.launch {
            val newBorehole = Borehole(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                name = name,
                depth = depthDouble,
                latitude = latitude,
                longitude = longitude
            )
            repository.saveBorehole(newBorehole)
        }
    }

    // دالة لحذف جسّة
    fun deleteBorehole(boreholeId: String) {
        viewModelScope.launch {
            repository.deleteBorehole(boreholeId)
        }
    }
}