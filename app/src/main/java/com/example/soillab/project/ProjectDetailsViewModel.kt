package com.example.soillab.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 🟢 (ملف جديد)
 * هذا ViewModel مخصص "فقط" لشاشة تفاصيل المشروع.
 * يحتوي على المنطق الذي كان سابقاً في BoreholeViewModel
 * (جلب المشروع وقائمة الجسّات الخاصة به).
 */

// حالة واجهة عرض تفاصيل المشروع (الجسّات)
data class ProjectDetailsUiState(
    val project: Project? = null,
    val boreholes: List<Borehole> = emptyList(),
    val isLoading: Boolean = true
)

class ProjectDetailsViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailsUiState())
    val uiState = _uiState.asStateFlow()

    private var currentProjectId: String? = null
    // Flow داخلي للاستماع إلى تحديثات Boreholes
    // 🟢 (تصحيح) تعريف الـ Flow هنا
    private var boreholeFlow: Flow<List<Borehole>> = emptyFlow()

    fun loadProject(projectId: String) {
        if (projectId == currentProjectId && !_uiState.value.isLoading) return // لا تقم بالتحميل مرة أخرى
        currentProjectId = projectId

        // 🟢 (تصحيح) بدء الاستماع للجسّات فوراً (لم نعد بحاجة لـ suspend)
        // يتم تعريف الـ Flow هنا
        boreholeFlow = repository.getBoreholesForProject(projectId)

        viewModelScope.launch {
            // 1. جلب معلومات المشروع (مرة واحدة)
            val project = repository.getProjectById(projectId)

            // 2. ❌ (حذف) تم نقل السطر للأعلى خارج الـ launch
            // boreholeFlow = repository.getBoreholesForProject(projectId)

            // 3. دمج النتائج في UiState
            boreholeFlow.map { boreholes ->
                ProjectDetailsUiState(
                    project = project,
                    boreholes = boreholes,
                    isLoading = false
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = ProjectDetailsUiState(project = project, isLoading = true)
            )
                .collect {
                    _uiState.value = it
                }
        }
    }

    // دالة لإضافة جسّة جديدة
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