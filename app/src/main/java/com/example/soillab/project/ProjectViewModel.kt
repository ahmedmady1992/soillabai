package com.example.soillab.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.ui.DrawingMode
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// --- Enums & Data Classes Definitions ---

/**
 * نمط الخريطة (يستخدم في DashboardMapComponents و DashboardMapContent)
 */
enum class MapStyle { STANDARD, SATELLITE, TERRAIN, HYBRID }

/**
 * حالة عنصر المشروع في القائمة (يحل مشكلة Unresolved reference: boreholeCount)
 */
data class ProjectItemUiState(
    val project: Project,
    val boreholeCount: Int,
    val progress: Float = 0f,
    val status: String = "Active"
)

data class MeasurementSegment(
    val start: LatLng,
    val end: LatLng,
    val length: Double,
    val midpoint: LatLng
)

data class MapDrawingState(
    val drawingMode: DrawingMode = DrawingMode.NONE,
    val drawnPoints: List<LatLng> = emptyList(),
    val totalDistance: Double = 0.0,
    val area: Double = 0.0,
    val radius: Double = 0.0,
    val segments: List<MeasurementSegment> = emptyList()
)

data class NamedArea(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val points: List<LatLng>,
    val areaHectares: Double = 0.0
)

/**
 * الحالة الشاملة للوحة التحكم (Dashboard)
 */
data class DashboardUiState(
    // بيانات المشاريع والجسات
    val projects: List<Project> = emptyList(),
    val boreholes: List<Borehole> = emptyList(),
    val projectItems: List<ProjectItemUiState> = emptyList(), // القائمة المعروضة
    val filteredProjects: List<Project> = emptyList(),

    // الإحصائيات والحالة
    val isLoading: Boolean = false,
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,

    // إعدادات الخريطة
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,

    // حالة الرسم والمناطق
    val drawingState: MapDrawingState = MapDrawingState(),
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null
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
            combine(
                projectRepository.projects,
                projectRepository.boreholes
            ) { projects, boreholes ->
                // تحويل المشاريع إلى عناصر واجهة (UiState) مع حساب عدد الجسات
                val items = projects.map { project ->
                    val projectBoreholes = boreholes.filter { it.projectId == project.id }
                    val count = projectBoreholes.size
                    // حساب نسبة تقدم تقريبية بناءً على وجود الجسات
                    val progress = if (count > 0) 0.5f else 0.0f

                    ProjectItemUiState(
                        project = project,
                        boreholeCount = count,
                        progress = progress,
                        status = "Active"
                    )
                }

                DashboardUiState(
                    projects = projects,
                    boreholes = boreholes,
                    projectItems = items,
                    filteredProjects = projects,
                    projectCount = projects.size,
                    totalBoreholes = boreholes.size,
                    isLoading = false
                )
            }.collect { newState ->
                _uiState.update {
                    it.copy(
                        projects = newState.projects,
                        boreholes = newState.boreholes,
                        projectItems = newState.projectItems,
                        filteredProjects = newState.filteredProjects,
                        projectCount = newState.projectCount,
                        totalBoreholes = newState.totalBoreholes,
                        isLoading = false
                    )
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // Operations: Projects & Boreholes
    // ----------------------------------------------------------------

    fun saveProject(name: String, client: String, location: String) {
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            client = client,
            location = location
        )
        viewModelScope.launch {
            projectRepository.saveProject(project)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
        }
    }

    /**
     * دالة لإنشاء مشروع جديد وجسة مرتبطة به، أو إضافة جسة لمشروع موجود.
     * تستخدم في الـ Context Selector.
     */
    suspend fun createProjectAndOrBorehole(
        existingProjectId: String?,
        newProjectName: String?,
        newProjectClient: String?,
        newProjectLocation: String?,
        newProjectLat: String?,
        newProjectLon: String?,
        boreholeName: String,
        boreholeDepth: String
    ): Borehole {
        val depthDouble = boreholeDepth.toDoubleOrNull() ?: 0.0
        val projectId: String

        if (existingProjectId != null) {
            projectId = existingProjectId
        } else {
            val newProject = Project(
                id = UUID.randomUUID().toString(),
                name = newProjectName ?: "Untitled Project",
                client = newProjectClient ?: "",
                location = newProjectLocation ?: ""
            )
            projectId = newProject.id
            projectRepository.saveProject(newProject)
        }

        val newBorehole = Borehole(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            name = boreholeName,
            depth = depthDouble,
            latitude = newProjectLat?.toDoubleOrNull(),
            longitude = newProjectLon?.toDoubleOrNull()
        )

        projectRepository.saveBorehole(newBorehole)
        return newBorehole
    }

    // ----------------------------------------------------------------
    // Map Logic: Style & Layers
    // ----------------------------------------------------------------

    fun setMapStyleMode(style: MapStyle) {
        _uiState.update { it.copy(mapStyle = style) }
    }

    fun toggle3dMode() {
        _uiState.update { it.copy(is3dMode = !it.is3dMode) }
    }

    fun toggleHeatmap() {
        _uiState.update { it.copy(isHeatmapEnabled = !it.isHeatmapEnabled) }
    }

    // ----------------------------------------------------------------
    // Drawing Logic: Points & Areas
    // ----------------------------------------------------------------

    fun setDrawingMode(mode: DrawingMode) {
        _uiState.update {
            it.copy(
                drawingState = it.drawingState.copy(drawingMode = mode),
                currentDrawingPoints = emptyList()
            )
        }
    }

    fun addDrawingPoint(point: LatLng) {
        // إضافة نقطة فقط إذا كان وضع الرسم مفعلاً
        if (_uiState.value.drawingState.drawingMode != DrawingMode.NONE) {
            val currentPoints = _uiState.value.currentDrawingPoints + point

            // TODO: يمكن هنا حساب المسافة (MeasurementSegment) أو المساحة (Area) وتحديث drawingState

            _uiState.update { it.copy(currentDrawingPoints = currentPoints) }
        }
    }

    fun clearDrawing() {
        _uiState.update { it.copy(currentDrawingPoints = emptyList()) }
    }

    fun saveAreaAndApplyFilter(name: String) {
        val points = _uiState.value.currentDrawingPoints
        if (points.size >= 3) {
            val area = NamedArea(name = name, points = points)
            _uiState.update {
                it.copy(
                    savedAreas = it.savedAreas + area,
                    activeFilterArea = area,
                    currentDrawingPoints = emptyList(),
                    drawingState = it.drawingState.copy(drawingMode = DrawingMode.NONE)
                )
            }
        }
    }

    fun clearPolygonFilter() {
        _uiState.update { it.copy(activeFilterArea = null) }
    }
}