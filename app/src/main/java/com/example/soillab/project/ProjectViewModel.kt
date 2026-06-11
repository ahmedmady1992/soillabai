package com.example.soillab.project

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.kml.KmlPlacemarkEntity
import com.example.soillab.kml.KmlRepository
import com.example.soillab.kml.KmlStyleEntity
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.map.HeatmapCriterion
import com.example.soillab.util.InterstitialAdManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import com.google.maps.android.heatmaps.WeightedLatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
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
    val notes: String = "",
    val points: List<LatLng>,
    val areaSize: Double = 0.0
) {
    val areaKm2: Double get() = areaSize / 1_000_000.0
    val areaHectares: Double get() = areaSize / 10_000.0
    val center: LatLng? get() = if (points.isEmpty()) null else {
        val lat = points.map { it.latitude }.average()
        val lon = points.map { it.longitude }.average()
        LatLng(lat, lon)
    }
}

data class DashboardInteractionState(
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    val heatmapCriterion: HeatmapCriterion = HeatmapCriterion.BOREHOLE_DENSITY,
    val heatmapRadius: Int = 20,
    val heatmapOpacity: Double = 0.7,
    val drawingState: MapDrawingState = MapDrawingState(),
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null,
    val currentProject: Project? = null,
    val activeKmlUri: String? = null
)

data class DashboardUiState(
    val projects: List<Project> = emptyList(),
    val boreholes: List<Borehole> = emptyList(),
    val projectItems: List<ProjectItemUiState> = emptyList(),
    val filteredProjects: List<Project> = emptyList(),
    val isLoading: Boolean = false,
    val kmlProcessingProgress: Float? = null,
    val errorMessage: String? = null,
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,
    val userProfile: UserProfile? = null,
    // Merged state from DashboardInteractionState
    val mapStyle: MapStyle = MapStyle.STANDARD,
    val is3dMode: Boolean = false,
    val isHeatmapEnabled: Boolean = false,
    val heatmapCriterion: HeatmapCriterion = HeatmapCriterion.BOREHOLE_DENSITY,
    val heatmapWeightedPoints: List<WeightedLatLng> = emptyList(),
    val heatmapRadius: Int = 20,
    val heatmapOpacity: Double = 0.7,
    val drawingState: MapDrawingState = MapDrawingState(),
    val currentDrawingPoints: List<LatLng> = emptyList(),
    val savedAreas: List<NamedArea> = emptyList(),
    val activeFilterArea: NamedArea? = null,
    val currentProject: Project? = null,
    val kmlPlacemarks: List<KmlPlacemarkEntity> = emptyList(),
    val kmlStyles: Map<String, KmlStyleEntity> = emptyMap()
)


@HiltViewModel
class ProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val profileRepository: ProfileRepository,
    private val kmlRepository: KmlRepository,
    private val reportSummaryDao: ReportSummaryDao,
    private val userManager: UserManager,
    application: Application
) : AndroidViewModel(application) {

    private val _interactionState = MutableStateFlow(DashboardInteractionState())

    private val _uiEvent = Channel<UiEvent>()
    val uiEvent = _uiEvent.receiveAsFlow()

    private var navigationCount = 0
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _kmlProgress = MutableStateFlow<Float?>(null)

    // Removed Ad Loading from init to prevent startup jank
    init {
        // Initialization moved to UI layers or deferred
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val kmlDataFlow = _interactionState.flatMapLatest { state ->
        if (state.activeKmlUri != null) {
            combine(
                kmlRepository.getCachedPlacemarks(state.activeKmlUri),
                kmlRepository.getStyles().map { list -> list.associateBy { it.styleId } }
            ) { placemarks, styles ->
                placemarks to styles
            }
        } else {
            flowOf(emptyList<KmlPlacemarkEntity>() to emptyMap<String, KmlStyleEntity>())
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<DashboardUiState> = userManager.userIdFlow.flatMapLatest { userId ->
        val uid = userId ?: ""
        combine(
            projectRepository.getAllProjects(uid),
            projectRepository.getAllBoreholes(uid),
            reportSummaryDao.getAllRecentSummaries(uid),
            profileRepository.userProfile,
            kmlDataFlow,
            _kmlProgress,
            _interactionState
        ) { args: Array<Any?> ->
            @Suppress("UNCHECKED_CAST")
            val projects = args[0] as List<Project>
            @Suppress("UNCHECKED_CAST")
            val boreholes = args[1] as List<Borehole>
            @Suppress("UNCHECKED_CAST")
            val summaries = args[2] as List<ReportSummary>
            val profile = args[3] as UserProfile?
            @Suppress("UNCHECKED_CAST")
            val kmlData = args[4] as Pair<List<KmlPlacemarkEntity>, Map<String, KmlStyleEntity>>
            val kmlProg = args[5] as Float?
            val interactionState = args[6] as DashboardInteractionState

            val weightedPoints = calculateWeightedPoints(boreholes, summaries, interactionState.heatmapCriterion)

            val boreholesByProject = boreholes.groupBy { it.projectId }
            val items = projects.map { project ->
                val projectBoreholes = boreholesByProject[project.id] ?: emptyList()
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
                filteredProjects = projects, 
                projectCount = projects.size,
                totalBoreholes = boreholes.size,
                userProfile = profile,
                isLoading = false,
                kmlProcessingProgress = kmlProg,
                mapStyle = interactionState.mapStyle,
                is3dMode = interactionState.is3dMode,
                isHeatmapEnabled = interactionState.isHeatmapEnabled,
                heatmapCriterion = interactionState.heatmapCriterion,
                heatmapWeightedPoints = weightedPoints,
                heatmapRadius = interactionState.heatmapRadius,
                heatmapOpacity = interactionState.heatmapOpacity,
                drawingState = interactionState.drawingState,
                currentDrawingPoints = interactionState.currentDrawingPoints,
                savedAreas = interactionState.savedAreas,
                activeFilterArea = interactionState.activeFilterArea,
                currentProject = interactionState.currentProject,
                kmlPlacemarks = kmlData.first,
                kmlStyles = kmlData.second
            )
        }.flowOn(Dispatchers.Default)
    }.catch { throwable ->
        emit(DashboardUiState(isLoading = false, errorMessage = throwable.message ?: "An unknown error occurred"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )

    private val currentUserId: String
        get() = userManager.userId ?: ""

    suspend fun saveProject(name: String, client: String, location: String): Project {
        val project = Project(
            id = UUID.randomUUID().toString(),
            userId = currentUserId,
            projectName = name,
            clientName = client,
            location = location,
            dateCreated = System.currentTimeMillis()
        )
        projectRepository.saveProject(project)
        return project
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
                id = UUID.randomUUID().toString(),
                userId = currentUserId,
                projectName = newProjectName ?: "Untitled",
                clientName = newProjectClient ?: "",
                location = newProjectLocation ?: "",
                dateCreated = System.currentTimeMillis()
            )
            projectRepository.saveProject(newProject)
            newProject.id
        } else {
            existingProjectId
        }

        val newBorehole = Borehole(
            boreholeId = UUID.randomUUID().toString(),
            userId = currentUserId,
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

    fun loadKmlFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _kmlProgress.value = 0.1f
            try {
                kmlRepository.parseAndCacheKml(getApplication(), uri)
                _interactionState.update { it.copy(activeKmlUri = uri.toString()) }
                _uiEvent.send(UiEvent.ShowToast("KML Loaded Successfully"))
            } catch (e: Exception) {
                _uiEvent.send(UiEvent.ShowToast("Error loading KML: ${e.message}"))
            } finally {
                _kmlProgress.value = null
            }
        }
    }

    fun clearKml() {
        viewModelScope.launch {
            _interactionState.update { it.copy(activeKmlUri = null) }
            kmlRepository.clearKmlCache()
        }
    }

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
            }
        }
    }

    fun setMapStyle(style: MapStyle) {
        _interactionState.update { it.copy(mapStyle = style) }
    }

    fun toggle3dMode() {
        _interactionState.update { it.copy(is3dMode = !it.is3dMode) }
    }

    fun toggleHeatmap() {
        _interactionState.update { it.copy(isHeatmapEnabled = !it.isHeatmapEnabled) }
    }

    fun setHeatmapRadius(radius: Int) {
        _interactionState.update { it.copy(heatmapRadius = radius.coerceIn(10, 50)) }
    }

    fun setHeatmapOpacity(opacity: Double) {
        _interactionState.update { it.copy(heatmapOpacity = opacity) }
    }

    fun setHeatmapCriterion(criterion: HeatmapCriterion) {
        _interactionState.update { it.copy(heatmapCriterion = criterion) }
    }

    private fun calculateWeightedPoints(
        boreholes: List<Borehole>,
        summaries: List<ReportSummary>,
        criterion: HeatmapCriterion
    ): List<WeightedLatLng> {
        val summariesByBorehole = summaries.groupBy { it.boreholeId }
        
        return boreholes.mapNotNull { borehole ->
            val lat = borehole.latitude ?: return@mapNotNull null
            val lon = borehole.longitude ?: return@mapNotNull null
            
            val boreholeSummaries = summariesByBorehole[borehole.boreholeId] ?: emptyList()
            
            val weight = when (criterion) {
                HeatmapCriterion.BOREHOLE_DENSITY -> 1.0
                HeatmapCriterion.CBR_VALUES -> {
                    boreholeSummaries.filter { it.testType == "CBR_TEST" }
                        .mapNotNull { s -> s.summaryText.substringAfter("CBR: ", "").substringBefore("%").toDoubleOrNull() }
                        .average().let { if (it.isNaN()) 0.01 else it / 50.0 }.coerceIn(0.01, 1.0)
                }
                HeatmapCriterion.DRY_DENSITY -> {
                    boreholeSummaries.filter { it.testType == "PROCTOR_TEST" }
                        .mapNotNull { s -> s.summaryText.substringAfter("MDD: ", "").substringBefore(" ").toDoubleOrNull() }
                        .average().let { if (it.isNaN()) 0.01 else (it - 1.5) / 1.0 }.coerceIn(0.01, 1.0)
                }
                HeatmapCriterion.SWELL_POTENTIAL -> {
                    summaries.filter { it.boreholeId == borehole.boreholeId }
                        .mapNotNull { s -> s.summaryText.substringAfter("Swell: ", "").substringBefore("%").toDoubleOrNull() }
                        .average().let { if (it.isNaN()) 0.01 else it / 5.0 }.coerceIn(0.01, 1.0)
                }
            }
            
            WeightedLatLng(LatLng(lat, lon), weight)
        }
    }

    fun setDrawingMode(mode: DrawingMode) {
        _interactionState.update { it.copy(drawingState = it.drawingState.copy(drawingMode = mode), currentDrawingPoints = emptyList()) }
    }

    fun addDrawingPoint(point: LatLng) {
        val currentState = _interactionState.value
        if (currentState.drawingState.drawingMode == DrawingMode.NONE) return

        val currentPoints = currentState.currentDrawingPoints + point
        
        // Auto-close polygon if close to start
        if (currentState.drawingState.drawingMode == DrawingMode.POLYGON || currentState.drawingState.drawingMode == DrawingMode.AREA_FILTER) {
            val startPoint = currentPoints.firstOrNull()
            if (startPoint != null && currentPoints.size > 2) {
                if (SphericalUtil.computeDistanceBetween(point, startPoint) < 60 && currentPoints.size >= 2) {
                    // Logic to finalize polygon could go here
                }
            }
        }

        val distance = calculateTotalDistance(currentPoints)
        val area = if (currentPoints.size > 2) SphericalUtil.computeArea(currentPoints) else 0.0

        _interactionState.update { 
            it.copy(
                currentDrawingPoints = currentPoints,
                drawingState = it.drawingState.copy(
                    totalDistance = distance,
                    area = area
                )
            )
        }
    }

    private fun calculateTotalDistance(points: List<LatLng>): Double {
        var total = 0.0
        for (i in 0 until points.size - 1) {
            total += SphericalUtil.computeDistanceBetween(points[i], points[i+1])
        }
        return total
    }

    fun undoLastPoint() {
        _interactionState.update { state ->
            val newPoints = state.currentDrawingPoints.dropLast(1)
            state.copy(
                currentDrawingPoints = newPoints,
                drawingState = state.drawingState.copy(
                    totalDistance = calculateTotalDistance(newPoints),
                    area = if (newPoints.size > 2) SphericalUtil.computeArea(newPoints) else 0.0
                )
            )
        }
    }

    fun clearDrawing() {
        _interactionState.update { it.copy(currentDrawingPoints = emptyList(), drawingState = it.drawingState.copy(totalDistance = 0.0, area = 0.0)) }
    }

    fun saveDrawnArea(name: String, notes: String = "") {
        val currentState = _interactionState.value
        val points = currentState.currentDrawingPoints
        val mode = currentState.drawingState.drawingMode
        
        if (points.isEmpty()) return
        
        // Polygons and Filters still need at least 3 points
        if ((mode == DrawingMode.POLYGON || mode == DrawingMode.AREA_FILTER) && points.size < 3) return
        
        val newArea = NamedArea(
            id = UUID.randomUUID().toString(),
            name = name,
            notes = notes,
            points = points,
            areaSize = if (points.size > 2) SphericalUtil.computeArea(points) else 0.0
        )
        
        _interactionState.update { it.copy(
            savedAreas = it.savedAreas + newArea,
            currentDrawingPoints = emptyList() // Clear current points after save
        ) }

        clearDrawing()
    }

    fun updateSavedArea(updatedArea: NamedArea) {
        _interactionState.update { state ->
            val updatedList = state.savedAreas.map { 
                if (it.id == updatedArea.id) updatedArea else it 
            }
            state.copy(savedAreas = updatedList)
        }
    }

    fun deleteSavedArea(areaId: String) {
        _interactionState.update { state ->
            state.copy(savedAreas = state.savedAreas.filter { it.id != areaId })
        }
    }

    fun onNavigate(activity: Activity, navigationAction: () -> Unit) {
        // Disabled ads during navigation for PRO experience
        navigationAction()
    }

    sealed class UiEvent {
        data class ShowToast(val message: String) : UiEvent()
        data class AnimateMapToLocation(val latLng: LatLng) : UiEvent()
        object DismissSaveAreaDialog : UiEvent()
    }
}
