package com.example.soillab.project

import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.Project
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.MapStyleMode
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.google.maps.android.SphericalUtil
import com.example.soillab.ui.map.getCenterOfPolygon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.PI

data class NamedArea(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val points: List<LatLng>,
    val centroid: LatLng,
    val areaHectares: Double
)

data class ProjectListUiState(
    val visibleProjects: List<ProjectItemUiState> = emptyList(),
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,
    val isLoading: Boolean = true,
    val mapDrawingState: MapDrawingState = MapDrawingState(),
    val isPolygonFilterActive: Boolean = false,
    val namedAreas: List<NamedArea> = emptyList(),
    val mapStyleMode: MapStyleMode = MapStyleMode.NORMAL,
    val showHeatmap: Boolean = false,
    val is3dMode: Boolean = false
)

data class MeasurementSegment(
    val midpoint: LatLng,
    val length: Double,
    val bearing: Double
)

data class MapDrawingState(
    val drawingMode: DrawingMode = DrawingMode.NONE,
    val drawnPoints: List<LatLng> = emptyList(),
    val totalDistance: Double = 0.0,
    val area: Double = 0.0,
    val radius: Double = 0.0,
    val segments: List<MeasurementSegment> = emptyList(),
    val pinnedKmlUri: Uri? = null
)

data class ProjectItemUiState(
    val project: Project,
    val boreholes: List<Borehole> = emptyList(),
    val boreholeCount: Int = 0,
    val testsCompleted: Int = 0,
    val progress: Float = 0f,
    val status: String = "نشط"
)

fun computeCentroid(points: List<LatLng>): LatLng {
    if (points.isEmpty()) return LatLng(0.0, 0.0)
    var lat = 0.0
    var lng = 0.0
    points.forEach { lat += it.latitude; lng += it.longitude }
    return LatLng(lat / points.size, lng / points.size)
}

class ProjectViewModel(
    private val repository: IReportRepository,
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    private object PreferencesKeys {
        val KML_URI = stringPreferencesKey("pinned_kml_uri")
    }

    private val projectsFlow = repository.projects
    private val boreholesFlow = repository.boreholes
    private val _polygonFilter = MutableStateFlow<List<LatLng>?>(null)
    private val _drawingState = MutableStateFlow(MapDrawingState())
    private val _namedAreas = MutableStateFlow<List<NamedArea>>(emptyList())
    private val _pinnedKmlUri = MutableStateFlow<Uri?>(null)
    private val _mapStyleMode = MutableStateFlow(MapStyleMode.NORMAL)
    private val _showHeatmap = MutableStateFlow(false)
    private val _is3dMode = MutableStateFlow(false)

    private val _processedUiStateFlow: Flow<ProjectListUiState> = combine(
        projectsFlow,
        boreholesFlow,
        _polygonFilter,
        _drawingState,
        _namedAreas,
        _pinnedKmlUri,
        _mapStyleMode,
        _showHeatmap,
        _is3dMode
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val projects = values[0] as List<Project>
        @Suppress("UNCHECKED_CAST")
        val boreholes = values[1] as List<Borehole>
        @Suppress("UNCHECKED_CAST")
        val polygonFilter = values[2] as List<LatLng>?
        @Suppress("UNCHECKED_CAST")
        val drawingState = values[3] as MapDrawingState
        @Suppress("UNCHECKED_CAST")
        val namedAreas = values[4] as List<NamedArea>
        @Suppress("UNCHECKED_CAST")
        val kmlUri = values[5] as Uri?
        @Suppress("UNCHECKED_CAST")
        val mapStyleMode = values[6] as MapStyleMode
        @Suppress("UNCHECKED_CAST")
        val showHeatmap = values[7] as Boolean
        @Suppress("UNCHECKED_CAST")
        val is3dMode = values[8] as Boolean

        val allProjectItems = projects.map { project ->
            val boreholesForProject = boreholes.filter { it.projectId == project.id }
            ProjectItemUiState(
                project = project,
                boreholes = boreholesForProject,
                boreholeCount = boreholesForProject.size,
                progress = if (boreholesForProject.isNotEmpty()) 0.3f else 0f,
                status = if (boreholesForProject.isNotEmpty()) "نشط" else "جديد"
            )
        }

        val visibleProjectItems = if (polygonFilter != null && polygonFilter.size > 2) {
            allProjectItems.mapNotNull { projectItem ->
                val filteredBoreholes = projectItem.boreholes.filter { borehole ->
                    val lat = borehole.latitude
                    val lng = borehole.longitude

                    lat != null && lng != null &&
                            PolyUtil.containsLocation(LatLng(lat, lng), polygonFilter, false)
                }
                if (filteredBoreholes.isNotEmpty()) {
                    projectItem.copy(boreholes = filteredBoreholes, boreholeCount = filteredBoreholes.size)
                } else {
                    null
                }
            }
        } else {
            allProjectItems
        }

        ProjectListUiState(
            visibleProjects = visibleProjectItems,
            projectCount = allProjectItems.size,
            totalBoreholes = allProjectItems.sumOf { it.boreholeCount },
            isLoading = false,
            mapDrawingState = drawingState.copy(pinnedKmlUri = kmlUri),
            isPolygonFilterActive = polygonFilter != null,
            namedAreas = namedAreas,
            mapStyleMode = mapStyleMode,
            showHeatmap = showHeatmap,
            is3dMode = is3dMode
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<ProjectListUiState> = _processedUiStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ProjectListUiState(isLoading = true)
        )

    init {
        loadInitialKmlUri()
    }

    private fun loadInitialKmlUri() {
        viewModelScope.launch {
            try {
                val uriString = dataStore.data.map { it[PreferencesKeys.KML_URI] }.first()
                if (!uriString.isNullOrBlank()) {
                    _pinnedKmlUri.value = uriString.toUri()
                }
            } catch (e: Exception) {
                setPinnedKmlUri(null)
            }
        }
    }

    fun setPinnedKmlUri(uri: Uri?) {
        viewModelScope.launch(Dispatchers.IO) {
            dataStore.edit { preferences ->
                if (uri != null) preferences[PreferencesKeys.KML_URI] = uri.toString()
                else preferences.remove(PreferencesKeys.KML_URI)
            }
            _pinnedKmlUri.value = uri
        }
    }

    fun addProject(name: String, client: String, location: String) {
        viewModelScope.launch {
            repository.saveProject(Project(UUID.randomUUID().toString(), name, client, location, System.currentTimeMillis().toString()))
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch { repository.deleteProject(projectId) }
    }

    // 🟢 THE MISSING FUNCTION
    suspend fun createProjectAndOrBorehole(
        existingProjectId: String?,
        newProjectName: String?,
        newProjectClient: String?,
        newProjectLocation: String?,
        newProjectLat: Double?,
        newProjectLon: Double?,
        boreholeName: String,
        boreholeDepth: String
    ): Borehole {
        return withContext(Dispatchers.IO) {
            val projectId: String

            val locationString = newProjectLocation ?: if (newProjectLat != null && newProjectLon != null) {
                String.format(Locale.US, "%.5f, %.5f", newProjectLat, newProjectLon)
            } else {
                "N/A"
            }

            if (existingProjectId == null) {
                val newProject = Project(
                    id = UUID.randomUUID().toString(),
                    name = newProjectName ?: "New Project",
                    client = newProjectClient ?: "N/A",
                    location = locationString
                )
                repository.saveProject(newProject)
                projectId = newProject.id
            } else {
                projectId = existingProjectId
            }

            val newBorehole = Borehole(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                name = boreholeName,
                depth = boreholeDepth.toDoubleOrNull() ?: 0.0,
                latitude = newProjectLat,
                longitude = newProjectLon
            )
            repository.saveBorehole(newBorehole)
            newBorehole
        }
    }

    fun setMapStyleMode(mode: MapStyleMode) { _mapStyleMode.value = mode }
    fun toggleHeatmap() { _showHeatmap.update { !it } }
    fun toggle3dMode() { _is3dMode.update { !it } }

    fun setDrawingMode(mode: DrawingMode) {
        _drawingState.update {
            it.copy(
                drawingMode = if (it.drawingMode == mode) DrawingMode.NONE else mode,
                drawnPoints = emptyList(), totalDistance = 0.0, area = 0.0, radius = 0.0, segments = emptyList()
            )
        }
    }

    fun addDrawingPoint(point: LatLng) {
        _drawingState.update { state ->
            val newPoints = state.drawnPoints + point
            var newDistance = state.totalDistance
            var newArea = state.area
            var newRadius = state.radius
            var newSegments = state.segments

            when (state.drawingMode) {
                DrawingMode.MEASURE -> {
                    if (newPoints.size > 1) {
                        val p1 = newPoints[newPoints.size - 2]
                        val p2 = newPoints[newPoints.size - 1]
                        val length = SphericalUtil.computeDistanceBetween(p1, p2)
                        val bearing = SphericalUtil.computeHeading(p1, p2)
                        val midpoint = SphericalUtil.interpolate(p1, p2, 0.5)
                        newSegments = state.segments + MeasurementSegment(midpoint, length, (bearing + 360) % 360)
                        newDistance = newSegments.sumOf { it.length }
                    }
                }
                DrawingMode.CIRCLE -> {
                    if (newPoints.size > 2) return@update state.copy(drawnPoints = listOf(point), totalDistance = 0.0, area = 0.0, radius = 0.0, segments = emptyList())
                    else if (newPoints.size == 2) {
                        newRadius = SphericalUtil.computeDistanceBetween(newPoints[0], newPoints[1])
                        newArea = PI * newRadius * newRadius
                    }
                }
                DrawingMode.RECTANGLE -> {
                    if (newPoints.size > 2) return@update state.copy(drawnPoints = listOf(point), area = 0.0, segments = emptyList())
                    else if (newPoints.size == 2) {
                        val rectPoints = listOf(newPoints[0], LatLng(newPoints[0].latitude, newPoints[1].longitude), newPoints[1], LatLng(newPoints[1].latitude, newPoints[0].longitude))
                        newArea = SphericalUtil.computeArea(rectPoints)
                    }
                }
                DrawingMode.POLYGON -> if (newPoints.size > 2) newArea = SphericalUtil.computeArea(newPoints)
                else -> {}
            }
            state.copy(drawnPoints = newPoints, totalDistance = newDistance, area = newArea, radius = newRadius, segments = newSegments)
        }
    }

    fun clearDrawing() {
        _drawingState.update { it.copy(drawnPoints = emptyList(), totalDistance = 0.0, area = 0.0, radius = 0.0, segments = emptyList()) }
    }

    fun clearPolygonFilter() {
        _polygonFilter.value = null
        clearDrawing()
    }

    fun saveAreaAndApplyFilter(name: String) {
        val currentState = _drawingState.value
        val areaPoints: List<LatLng>?
        val areaHectares: Double

        when (currentState.drawingMode) {
            DrawingMode.POLYGON -> {
                if (currentState.drawnPoints.size < 3) return
                areaPoints = currentState.drawnPoints
                areaHectares = currentState.area / 10000
            }
            DrawingMode.RECTANGLE -> {
                if (currentState.drawnPoints.size != 2) return
                val p1 = currentState.drawnPoints[0]
                val p2 = currentState.drawnPoints[1]
                areaPoints = listOf(p1, LatLng(p1.latitude, p2.longitude), p2, LatLng(p2.latitude, p1.longitude))
                areaHectares = currentState.area / 10000
            }
            else -> return
        }

        val newNamedArea = NamedArea(name = name, points = areaPoints, centroid = computeCentroid(areaPoints), areaHectares = areaHectares)
        _namedAreas.update { it + newNamedArea }
        if (areaPoints.size > 2) _polygonFilter.value = areaPoints
        clearDrawing()
    }

    fun updateAreaName(areaId: String, newName: String) {
        _namedAreas.update { list -> list.map { if (it.id == areaId) it.copy(name = newName) else it } }
    }

    fun deleteArea(areaId: String) {
        _namedAreas.update { list -> list.filterNot { it.id == areaId } }
    }

    fun createBoreholeAtLocation(location: LatLng, name: String, projectId: String) {
        viewModelScope.launch {
            val newBorehole = Borehole(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                name = name,
                depth = 0.0,
                latitude = location.latitude,
                longitude = location.longitude,
                dateCreated = System.currentTimeMillis().toString()
            )
            repository.insertBorehole(newBorehole)
        }
    }
}