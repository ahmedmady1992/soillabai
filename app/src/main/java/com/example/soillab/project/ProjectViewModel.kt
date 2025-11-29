package com.example.soillab.project

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.kml.AdvancedKmlParser
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.ui.DrawingMode
import com.example.soillab.util.InterstitialAdManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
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
    val areaKm2: Double = 0.0,
    val center: LatLng? = null
)

// State driven by user interactions on the map/dashboard
data class DashboardInteractionState(
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    val heatmapRadius: Int = 30,
    val heatmapOpacity: Double = 0.7,
    val drawingState: MapDrawingState = MapDrawingState(),
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null,
    val currentProject: Project? = null,
    val activeKmlData: String? = null
)

data class DashboardUiState(
    val projects: List<Project> = emptyList(),
    val boreholes: List<Borehole> = emptyList(),
    val projectItems: List<ProjectItemUiState> = emptyList(),
    val filteredProjects: List<Project> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,
    // Merged state from DashboardInteractionState
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    val heatmapRadius: Int = 30,
    val heatmapOpacity: Double = 0.7,
    val drawingState: MapDrawingState = MapDrawingState(),
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null,
    val currentProject: Project? = null,
    val activeKmlData: String? = null
)


@HiltViewModel
class ProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    application: Application
) : AndroidViewModel(application) {

    private val _interactionState = MutableStateFlow(DashboardInteractionState())

    private val _uiEvent = Channel<UiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var navigationCount = 0
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)


    init {
        InterstitialAdManager.loadAd(getApplication())
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        projectRepository.projects,
        projectRepository.boreholes,
        _interactionState
    ) { projects, boreholes, interactionState ->
        val items = projects.map { project ->
            val projectBoreholes = boreholes.filter { it.projectId == project.id }
            ProjectItemUiState(
                project = project,
                boreholeCount = projectBoreholes.size,
                progress = if (projectBoreholes.isNotEmpty()) 0.5f else 0f
            )
        }
        DashboardUiState(
            projects = projects,
            boreholes = boreholes,
            projectItems = items,
            filteredProjects = projects, // You might want to apply filtering logic here based on interactionState
            projectCount = projects.size,
            totalBoreholes = boreholes.size,
            isLoading = false,
            // from interactionState
            mapStyle = interactionState.mapStyle,
            is3dMode = interactionState.is3dMode,
            isHeatmapEnabled = interactionState.isHeatmapEnabled,
            heatmapRadius = interactionState.heatmapRadius,
            heatmapOpacity = interactionState.heatmapOpacity,
            drawingState = interactionState.drawingState,
            currentDrawingPoints = interactionState.currentDrawingPoints,
            savedAreas = interactionState.savedAreas,
            activeFilterArea = interactionState.activeFilterArea,
            currentProject = interactionState.currentProject,
            activeKmlData = interactionState.activeKmlData
        )
    }.catch { throwable ->
        emit(DashboardUiState(isLoading = false, errorMessage = throwable.message ?: "An unknown error occurred"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )


    fun requestCurrentLocation() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            if (ContextCompat.checkSelfPermission(
                    app,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                _uiEvent.send(UiEvent.ShowToast(app.getString(R.string.location_permission_denied)))
                return@launch
            }

            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                viewModelScope.launch {
                    if (location != null) {
                        _uiEvent.send(UiEvent.AnimateMapToLocation(LatLng(location.latitude, location.longitude)))
                    } else {
                        _uiEvent.send(UiEvent.ShowToast(app.getString(R.string.location_not_available)))
                    }
                }
            }.addOnFailureListener {
                viewModelScope.launch {
                    _uiEvent.send(UiEvent.ShowToast(app.getString(R.string.location_fetch_failed, it.message)))
                }
            }
        }
    }

    fun onNavigate(activity: Activity, action: () -> Unit) {
        navigationCount++
        if (navigationCount % 4 == 0) {
            InterstitialAdManager.showAd(activity, onAdDismissed = action)
        } else {
            action()
        }
    }


    suspend fun saveProject(name: String, client: String, location: String): Project {
        val project = Project(
            id = UUID.randomUUID(),
            projectName = name,
            clientName = client,
            location = location,
            dateCreated = System.currentTimeMillis()
        )
        projectRepository.saveProject(project)
        return project
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { projectRepository.deleteProject(id) }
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
        val projectId = if (existingProjectId.isNullOrBlank()) {
            val newProject = Project(
                id = UUID.randomUUID(),
                projectName = newProjectName ?: "Untitled",
                clientName = newProjectClient ?: "",
                location = newProjectLocation ?: "",
                dateCreated = System.currentTimeMillis()
            )
            projectRepository.saveProject(newProject)
            newProject.id
        } else {
            UUID.fromString(existingProjectId)
        }

        val newBorehole = Borehole(
            boreholeId = UUID.randomUUID(),
            projectId = projectId,
            boreholeName = boreholeName,
            depth = boreholeDepth.toDoubleOrNull(),
            latitude = newProjectLat?.toDoubleOrNull(),
            longitude = newProjectLon?.toDoubleOrNull(),
            dateCreated = System.currentTimeMillis()
        )
        projectRepository.saveBorehole(newBorehole)
        return newBorehole
    }

    fun setCurrentProject(project: Project?) {
        _interactionState.update { it.copy(currentProject = project) }
    }

    fun setMapStyleMode(style: MapStyle) {
        _interactionState.update { it.copy(mapStyle = style) }
    }

    fun toggle3dMode() {
        _interactionState.update { it.copy(is3dMode = !it.is3dMode) }
    }

    fun toggleHeatmap() {
        _interactionState.update { it.copy(isHeatmapEnabled = !it.isHeatmapEnabled) }
    }

    fun setHeatmapRadius(radius: Int) {
        _interactionState.update { it.copy(heatmapRadius = radius) }
    }

    fun setHeatmapOpacity(opacity: Double) {
        _interactionState.update { it.copy(heatmapOpacity = opacity) }
    }

    fun setDrawingMode(mode: DrawingMode) {
        _interactionState.update { it.copy(drawingState = it.drawingState.copy(drawingMode = mode), currentDrawingPoints = emptyList()) }
    }

    fun addDrawingPoint(point: LatLng) {
        val currentState = _interactionState.value
        val mode = currentState.drawingState.drawingMode
        if (mode == DrawingMode.NONE) return

        var currentPoints = currentState.currentDrawingPoints
        var newPoint = point

        if ((mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER) && currentPoints.isNotEmpty()) {
            val startPoint = currentPoints.first()
            if (SphericalUtil.computeDistanceBetween(point, startPoint) < 60 && currentPoints.size >= 2) {
                newPoint = startPoint
            }
        }

        if (mode == DrawingMode.CIRCLE && currentPoints.size >= 2) {
            currentPoints = emptyList()
        }

        val newPoints = currentPoints + newPoint
        val stats = calculateGeometryStats(newPoints, mode)

        _interactionState.update {
            it.copy(
                currentDrawingPoints = newPoints,
                drawingState = it.drawingState.copy(
                    drawnPoints = newPoints,
                    totalDistance = stats.distance,
                    area = stats.area,
                    radius = stats.radius,
                    segments = stats.segments
                )
            )
        }
    }

    fun undoLastPoint() {
        val currentState = _interactionState.value
        if (currentState.currentDrawingPoints.isNotEmpty()) {
            val newPoints = currentState.currentDrawingPoints.dropLast(1)
            val mode = currentState.drawingState.drawingMode
            val stats = calculateGeometryStats(newPoints, mode)
            _interactionState.update {
                it.copy(
                    currentDrawingPoints = newPoints,
                    drawingState = it.drawingState.copy(
                        drawnPoints = newPoints,
                        totalDistance = stats.distance,
                        area = stats.area,
                        radius = stats.radius,
                        segments = stats.segments
                    )
                )
            }
        }
    }

    fun clearDrawing() {
        _interactionState.update { it.copy(currentDrawingPoints = emptyList(), drawingState = it.drawingState.copy(drawnPoints = emptyList(), totalDistance = 0.0, area = 0.0, radius = 0.0, segments = emptyList())) }
    }

    fun saveDrawnArea(name: String) {
        viewModelScope.launch {
            val currentState = _interactionState.value
            var points = currentState.currentDrawingPoints
            val mode = currentState.drawingState.drawingMode

            if (name.isBlank()) {
                _uiEvent.send(UiEvent.ShowToast("Area name cannot be empty."))
                return@launch
            }

            if (mode == DrawingMode.CIRCLE) {
                if (points.size < 2) {
                    _uiEvent.send(UiEvent.ShowToast("Please draw a circle (two points) first."))
                    return@launch
                }
                points = createCirclePolygon(points[0], currentState.drawingState.radius)
            } else if (mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER) {
                if (points.size < 3) {
                    _uiEvent.send(UiEvent.ShowToast("Please draw a polygon (at least three points) first."))
                    return@launch
                }
                if (points.first() != points.last()) points = points + points.first()
            } else {
                _uiEvent.send(UiEvent.ShowToast("Please draw an area first (select a drawing mode)."))
                return@launch
            }

            if (points.size >= 3) {
                val areaSqm = SphericalUtil.computeArea(points)
                val areaKm2 = areaSqm / 1_000_000.0
                val center = calculateCentroid(points)

                val newArea = NamedArea(name = name, points = points, areaKm2 = areaKm2, center = center)

                _interactionState.update {
                    it.copy(
                        savedAreas = it.savedAreas + newArea,
                        activeFilterArea = if (mode == DrawingMode.AREA_FILTER) newArea else it.activeFilterArea,
                        currentDrawingPoints = emptyList(),
                        drawingState = MapDrawingState(drawingMode = DrawingMode.NONE)
                    )
                }
                _uiEvent.send(UiEvent.ShowToast("Area '$name' saved successfully!"))
                _uiEvent.send(UiEvent.DismissSaveAreaDialog)
            } else {
                _uiEvent.send(UiEvent.ShowToast("Invalid drawing to save. Please draw a valid area."))
            }
        }
    }

    fun deleteArea(id: String) {
        _interactionState.update { it.copy(savedAreas = it.savedAreas.filter { area -> area.id != id }, activeFilterArea = if (it.activeFilterArea?.id == id) null else it.activeFilterArea) }
    }

    fun updateAreaName(id: String, name: String) {
        _interactionState.update { state ->
            val updated = state.savedAreas.map { if (it.id == id) it.copy(name = name) else it }
            state.copy(savedAreas = updated, activeFilterArea = if (state.activeFilterArea?.id == id) state.activeFilterArea.copy(name = name) else state.activeFilterArea)
        }
    }

    fun clearPolygonFilter() {
        _interactionState.update { it.copy(activeFilterArea = null) }
    }

    fun onMapClick(latLng: LatLng) {
        if (_interactionState.value.drawingState.drawingMode != DrawingMode.NONE) addDrawingPoint(latLng)
    }

    private fun createCirclePolygon(center: LatLng, radius: Double): List<LatLng> {
        val points = mutableListOf<LatLng>()
        for (i in 0 until 360 step 10) {
            points.add(SphericalUtil.computeOffset(center, radius, i.toDouble()))
        }
        points.add(points[0])
        return points
    }

    private fun calculateCentroid(points: List<LatLng>): LatLng {
        var lat = 0.0
        var lng = 0.0
        points.forEach {
            lat += it.latitude
            lng += it.longitude
        }
        return LatLng(lat / points.size, lng / points.size)
    }

    private fun calculateGeometryStats(points: List<LatLng>, mode: DrawingMode): GeometryStats {
        var dist = 0.0
        var area = 0.0
        var radius = 0.0
        val segments = mutableListOf<MeasurementSegment>()

        if (points.size > 1) {
            for (i in 0 until points.size - 1) {
                val d = SphericalUtil.computeDistanceBetween(points[i], points[i + 1])
                dist += d
                segments.add(MeasurementSegment(points[i], points[i + 1], d, SphericalUtil.interpolate(points[i], points[i + 1], 0.5)))
            }
        }

        if (mode == DrawingMode.CIRCLE && points.size == 2) {
            radius = SphericalUtil.computeDistanceBetween(points[0], points[1])
            area = Math.PI * radius.pow(2)
        } else if (points.size >= 3 && (mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER)) {
            area = SphericalUtil.computeArea(points)
        }

        return GeometryStats(dist, area, radius, segments)
    }

    fun loadSampleData() {
        viewModelScope.launch {
            val project1 = Project(
                id = UUID.randomUUID(),
                projectName = "Project Alpha",
                clientName = "Client A",
                location = "New York, USA",
                dateCreated = System.currentTimeMillis()
            )
            val project2 = Project(
                id = UUID.randomUUID(),
                projectName = "Project Beta",
                clientName = "Client B",
                location = "London, UK",
                dateCreated = System.currentTimeMillis()
            )
            projectRepository.saveProject(project1)
            projectRepository.saveProject(project2)

            val borehole1_1 = Borehole(
                boreholeId = UUID.randomUUID(),
                projectId = project1.id,
                boreholeName = "BH-01",
                depth = 20.5,
                latitude = 40.7128,
                longitude = -74.0060,
                dateCreated = System.currentTimeMillis()
            )
            val borehole1_2 = Borehole(
                boreholeId = UUID.randomUUID(),
                projectId = project1.id,
                boreholeName = "BH-02",
                depth = 15.0,
                latitude = 40.7138,
                longitude = -74.0070,
                dateCreated = System.currentTimeMillis()
            )
            val borehole2_1 = Borehole(
                boreholeId = UUID.randomUUID(),
                projectId = project2.id,
                boreholeName = "BH-101",
                depth = 30.0,
                latitude = 51.5074,
                longitude = -0.1278,
                dateCreated = System.currentTimeMillis()
            )
            projectRepository.saveBorehole(borehole1_1)
            projectRepository.saveBorehole(borehole1_2)
            projectRepository.saveBorehole(borehole2_1)
        }
    }

    fun importMapFile(uri: Uri, context: Context) {
        viewModelScope.launch {
            _uiEvent.send(UiEvent.ShowToast("Parsing file..."))
            val kmlDocument = AdvancedKmlParser.parse(context, uri)

            if (kmlDocument.errors.isEmpty()) {
                val bounds = AdvancedKmlParser.getBounds(kmlDocument)

                if (bounds != null) {
                    _interactionState.update { it.copy(activeKmlData = uri.toString()) }
                    // Success message will be sent from the UI after rendering
                } else {
                    _interactionState.update { it.copy(activeKmlData = null) }
                    _uiEvent.send(UiEvent.ShowToast("File does not contain valid geographic data."))
                }
            } else {
                 _interactionState.update { it.copy(activeKmlData = null) }
                _uiEvent.send(UiEvent.ShowToast(kmlDocument.errors.firstOrNull() ?: "Error loading KML/KMZ file."))
            }
        }
    }

    fun onKmlRenderFailed() {
        viewModelScope.launch {
             _interactionState.update { it.copy(activeKmlData = null) }
             _uiEvent.send(UiEvent.ShowToast("Failed to render KML. File may be corrupt or unsupported."))
        }
    }

    fun onKmlRenderSucceeded() {
        viewModelScope.launch {
            _uiEvent.send(UiEvent.ShowToast("Project imported successfully."))
        }
    }

    fun clearKmlLayer() {
        _interactionState.update { it.copy(activeKmlData = null) }
    }

    data class GeometryStats(val distance: Double = 0.0, val area: Double = 0.0, val radius: Double = 0.0, val segments: List<MeasurementSegment> = emptyList())

    sealed interface UiEvent {
        data class ShowToast(val message: String) : UiEvent
        data class AnimateMapToLocation(val latLng: LatLng) : UiEvent
        data class AnimateMapToBounds(val bounds: com.google.android.gms.maps.model.LatLngBounds) : UiEvent
        object DismissSaveAreaDialog : UiEvent
    }
}
