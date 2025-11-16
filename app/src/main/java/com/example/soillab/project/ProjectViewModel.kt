package com.example.soillab.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.repository.ProjectRepository
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// --- نماذج البيانات الخاصة بالواجهة (UI Models) ---

enum class DrawingMode { NONE, POLYGON, PIN }
enum class MapStyle { STANDARD, SATELLITE, TERRAIN, HYBRID }

data class NamedArea(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val points: List<LatLng>
)

// حالة الواجهة الشاملة للوحة التحكم
data class DashboardUiState(
    val projects: List<Project> = emptyList(),
    val boreholes: List<Borehole> = emptyList(),
    val filteredProjects: List<Project> = emptyList(), // المشاريع المفلترة حسب المنطقة
    val isLoading: Boolean = false,

    // حالة الخريطة
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    val pinnedLocation: LatLng? = null,

    // حالة الرسم
    val drawingMode: DrawingMode = DrawingMode.NONE,
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null // المنطقة المفعلة حالياً للفلترة
)

@HiltViewModel
class ProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState(isLoading = true))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // دمج المشاريع والجسات في تدفق واحد
            combine(
                projectRepository.projects,
                projectRepository.boreholes
            ) { projects, boreholes ->
                Pair(projects, boreholes)
            }.collect { (projects, boreholes) ->
                _uiState.update {
                    it.copy(
                        projects = projects,
                        boreholes = boreholes,
                        filteredProjects = projects, // مبدئياً نعرض الكل
                        isLoading = false
                    )
                }
            }
        }
    }

    // --- التحكم في الخريطة ---

    fun setMapStyleMode(style: MapStyle) {
        _uiState.update { it.copy(mapStyle = style) }
    }

    fun toggle3dMode() {
        _uiState.update { it.copy(is3dMode = !it.is3dMode) }
    }

    fun toggleHeatmap() {
        _uiState.update { it.copy(isHeatmapEnabled = !it.isHeatmapEnabled) }
    }

    fun setPinnedKmlUri(latLng: LatLng?) {
        _uiState.update { it.copy(pinnedLocation = latLng) }
    }

    // --- أدوات الرسم والفلترة ---

    fun setDrawingMode(mode: DrawingMode) {
        _uiState.update { it.copy(drawingMode = mode, currentDrawingPoints = emptyList()) }
    }

    fun addDrawingPoint(point: LatLng) {
        if (_uiState.value.drawingMode == DrawingMode.POLYGON) {
            _uiState.update {
                it.copy(currentDrawingPoints = it.currentDrawingPoints + point)
            }
        } else if (_uiState.value.drawingMode == DrawingMode.PIN) {
            createBoreholeAtLocation(point) // لوضع دبوس سريع
        }
    }

    fun clearDrawing() {
        _uiState.update { it.copy(currentDrawingPoints = emptyList()) }
    }

    fun saveAreaAndApplyFilter(name: String) {
        val points = _uiState.value.currentDrawingPoints
        if (points.size < 3) return

        val newArea = NamedArea(name = name, points = points)

        _uiState.update {
            val updatedAreas = it.savedAreas + newArea
            it.copy(
                savedAreas = updatedAreas,
                activeFilterArea = newArea,
                drawingMode = DrawingMode.NONE,
                currentDrawingPoints = emptyList()
            )
        }
        applyGeoFilter(newArea)
    }

    fun clearPolygonFilter() {
        _uiState.update {
            it.copy(
                activeFilterArea = null,
                filteredProjects = it.projects // إعادة تعيين الفلتر
            )
        }
    }

    fun deleteArea(area: NamedArea) {
        _uiState.update {
            val updated = it.savedAreas - area
            it.copy(
                savedAreas = updated,
                activeFilterArea = if (it.activeFilterArea == area) null else it.activeFilterArea
            )
        }
        if (_uiState.value.activeFilterArea == null) {
            clearPolygonFilter()
        }
    }

    fun updateAreaName(area: NamedArea, newName: String) {
        _uiState.update { state ->
            val updatedList = state.savedAreas.map {
                if (it.id == area.id) it.copy(name = newName) else it
            }
            state.copy(savedAreas = updatedList)
        }
    }

    private fun applyGeoFilter(area: NamedArea) {
        // منطق بسيط للفلترة: التحقق مما إذا كان المشروع يقع داخل المضلع
        // ملاحظة: يتطلب هذا دالة هندسية (Ray Casting algorithm)
        // للتبسيط هنا سنقوم بفلترة وهمية أو يمكنك إضافة مكتبة Maps Utils

        /* مثال للمنطق:
        val filtered = _uiState.value.projects.filter { project ->
             // تحويل موقع المشروع إلى LatLng
             val loc = LatLng(project.latitude, project.longitude)
             PolyUtil.containsLocation(loc, area.points, true)
        }
        */

        // حالياً سنتركها تعرض الكل حتى لا يتوقف التطبيق بدون مكتبة Maps Utils
        // _uiState.update { it.copy(filteredProjects = filtered) }
    }

    fun createBoreholeAtLocation(latLng: LatLng) {
        // يمكن هنا فتح نافذة إنشاء جسة جديدة وتمرير الإحداثيات لها
        // هذا مجرد Placeholder للحدث
    }

    // --- عمليات البيانات ---

    fun saveProject(project: Project) {
        viewModelScope.launch {
            projectRepository.saveProject(project)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }
}