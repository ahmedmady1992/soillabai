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
import kotlin.math.*

enum class MapStyle { STANDARD, SATELLITE, TERRAIN, HYBRID }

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

data class DashboardUiState(
    val projects: List<Project> = emptyList(),
    val boreholes: List<Borehole> = emptyList(),
    val projectItems: List<ProjectItemUiState> = emptyList(),
    val filteredProjects: List<Project> = emptyList(),
    val isLoading: Boolean = false,
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    // 🟢 إضافة خصائص الخريطة الحرارية
    val heatmapRadius: Int = 30,
    val heatmapOpacity: Double = 0.7,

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
                val items = projects.map { project ->
                    val projectBoreholes = boreholes.filter { it.projectId == project.id }
                    val count = projectBoreholes.size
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

    // --- Data Operations ---
    fun saveProject(name: String, client: String, location: String) {
        val project = Project(id = UUID.randomUUID().toString(), name = name, client = client, location = location)
        viewModelScope.launch { projectRepository.saveProject(project) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { projectRepository.deleteProject(projectId) }
    }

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

    // --- Map Logic ---
    fun setMapStyleMode(style: MapStyle) { _uiState.update { it.copy(mapStyle = style) } }
    fun toggle3dMode() { _uiState.update { it.copy(is3dMode = !it.is3dMode) } }
    fun toggleHeatmap() { _uiState.update { it.copy(isHeatmapEnabled = !it.isHeatmapEnabled) } }

    // 🟢 دوال تحديث إعدادات الخريطة الحرارية
    fun setHeatmapRadius(radius: Int) { _uiState.update { it.copy(heatmapRadius = radius) } }
    fun setHeatmapOpacity(opacity: Double) { _uiState.update { it.copy(heatmapOpacity = opacity) } }

    // --- Drawing Logic ---
    fun setDrawingMode(mode: DrawingMode) {
        _uiState.update {
            it.copy(
                drawingState = it.drawingState.copy(drawingMode = mode),
                currentDrawingPoints = emptyList()
            )
        }
    }

    fun addDrawingPoint(point: LatLng) {
        val currentState = _uiState.value
        if (currentState.drawingState.drawingMode == DrawingMode.NONE) return

        val newPoints = currentState.currentDrawingPoints + point
        val newStats = calculateGeometryStats(newPoints, currentState.drawingState.drawingMode)

        _uiState.update {
            it.copy(
                currentDrawingPoints = newPoints,
                drawingState = it.drawingState.copy(
                    drawnPoints = newPoints,
                    totalDistance = newStats.distance,
                    area = newStats.area,
                    segments = newStats.segments,
                    radius = newStats.radius
                )
            )
        }
    }

    fun clearDrawing() {
        _uiState.update {
            it.copy(
                currentDrawingPoints = emptyList(),
                drawingState = it.drawingState.copy(drawnPoints = emptyList(), totalDistance = 0.0, area = 0.0, segments = emptyList(), radius = 0.0)
            )
        }
    }

    // 🟢 حفظ المنطقة
    fun saveAreaAndApplyFilter(name: String) {
        val currentState = _uiState.value
        var pointsToSave = currentState.currentDrawingPoints
        var areaHectares = currentState.drawingState.area / 10000.0

        // إذا كانت دائرة، نقوم بتحويلها إلى مضلع تقريبي (Circle -> Polygon) لحفظها
        if (currentState.drawingState.drawingMode == DrawingMode.CIRCLE && pointsToSave.size == 2) {
            val center = pointsToSave[0]
            val radius = currentState.drawingState.radius
            pointsToSave = createCirclePolygon(center, radius)
        }

        if (pointsToSave.size >= 3) {
            val area = NamedArea(name = name, points = pointsToSave, areaHectares = areaHectares)
            _uiState.update {
                it.copy(
                    savedAreas = it.savedAreas + area,
                    activeFilterArea = area,
                    currentDrawingPoints = emptyList(),
                    drawingState = MapDrawingState(drawingMode = DrawingMode.NONE)
                )
            }
        }
    }

    // 🟢 حذف المنطقة
    fun deleteArea(areaId: String) {
        _uiState.update { state ->
            val newState = state.copy(savedAreas = state.savedAreas.filter { it.id != areaId })
            // إذا كانت المنطقة المحذوفة هي الفلتر النشط، قم بإلغاء الفلتر
            if (state.activeFilterArea?.id == areaId) {
                newState.copy(activeFilterArea = null)
            } else {
                newState
            }
        }
    }

    // 🟢 تعديل اسم المنطقة
    fun updateAreaName(areaId: String, newName: String) {
        _uiState.update { state ->
            val updatedAreas = state.savedAreas.map { if (it.id == areaId) it.copy(name = newName) else it }
            val activeFilter = if (state.activeFilterArea?.id == areaId) state.activeFilterArea.copy(name = newName) else state.activeFilterArea
            state.copy(savedAreas = updatedAreas, activeFilterArea = activeFilter)
        }
    }

    fun clearPolygonFilter() { _uiState.update { it.copy(activeFilterArea = null) } }

    // --- Geometry Helpers ---
    private fun createCirclePolygon(center: LatLng, radiusMeters: Double): List<LatLng> {
        val points = mutableListOf<LatLng>()
        val earthRadius = 6371000.0
        for (i in 0 until 360 step 10) { // 36 نقطة لتكوين دائرة ناعمة
            val angle = Math.toRadians(i.toDouble())
            val latRad = Math.toRadians(center.latitude)
            val lonRad = Math.toRadians(center.longitude)
            val d = radiusMeters / earthRadius
            val newLat = asin(sin(latRad) * cos(d) + cos(latRad) * sin(d) * cos(angle))
            val newLon = lonRad + atan2(sin(angle) * sin(d) * cos(latRad), cos(d) - sin(latRad) * sin(newLat))
            points.add(LatLng(Math.toDegrees(newLat), Math.toDegrees(newLon)))
        }
        return points
    }

    private fun calculateGeometryStats(points: List<LatLng>, mode: DrawingMode): GeometryStats {
        if (points.isEmpty()) return GeometryStats()
        var distance = 0.0
        var area = 0.0
        var radius = 0.0
        val segments = mutableListOf<MeasurementSegment>()

        if (points.size > 1) {
            for (i in 0 until points.size - 1) {
                val dist = calculateDistance(points[i], points[i+1])
                distance += dist
                segments.add(MeasurementSegment(points[i], points[i+1], dist, LatLng((points[i].latitude+points[i+1].latitude)/2, (points[i].longitude+points[i+1].longitude)/2)))
            }
        }

        when (mode) {
            DrawingMode.POLYGON, DrawingMode.RECTANGLE -> if (points.size >= 3) area = calculatePolygonArea(points)
            DrawingMode.CIRCLE -> {
                if (points.size == 2) {
                    radius = calculateDistance(points[0], points[1])
                    area = Math.PI * radius * radius
                }
            }
            else -> {}
        }
        return GeometryStats(distance, area, radius, segments)
    }

    private fun calculateDistance(p1: LatLng, p2: LatLng): Double {
        val R = 6371000.0
        val dLat = Math.toRadians(p2.latitude - p1.latitude)
        val dLon = Math.toRadians(p2.longitude - p1.longitude)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(p1.latitude)) * cos(Math.toRadians(p2.latitude)) * sin(dLon / 2).pow(2)
        return R * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun calculatePolygonArea(points: List<LatLng>): Double {
        if (points.size < 3) return 0.0
        val R = 6371000.0
        var area = 0.0
        for (i in points.indices) {
            val p1 = points[i]
            val p2 = points[(i + 1) % points.size]
            area += Math.toRadians(p2.longitude - p1.longitude) * (2 + sin(Math.toRadians(p1.latitude)) + sin(Math.toRadians(p2.latitude)))
        }
        return abs(area * R * R / 2.0)
    }

    data class GeometryStats(val distance: Double = 0.0, val area: Double = 0.0, val radius: Double = 0.0, val segments: List<MeasurementSegment> = emptyList())
}