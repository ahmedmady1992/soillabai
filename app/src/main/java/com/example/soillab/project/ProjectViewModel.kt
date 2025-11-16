package com.example.soillab.project

import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import com.google.maps.android.SphericalUtil
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.Project
import com.example.soillab.ui.DrawingMode
// 🟢 (جديد) استيراد MapStyleMode
import com.example.soillab.ui.MapStyleMode
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.example.soillab.ui.computeCentroid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

data class NamedArea(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val points: List<LatLng>,
    val centroid: LatLng,
    val areaHectares: Double
)

//  --- (جديد) حالة واجهة المستخدم المحدثة والأنظف ---
data class ProjectListUiState(
    val visibleProjects: List<ProjectItemUiState> = emptyList(),
    val projectCount: Int = 0,
    val totalBoreholes: Int = 0,
    val isLoading: Boolean = true,
    val mapDrawingState: MapDrawingState = MapDrawingState(),
    val isPolygonFilterActive: Boolean = false,
    val namedAreas: List<NamedArea> = emptyList(),
    // 🟢 (جديد) إضافة حالات واجهة المستخدم الخاصة بالخريطة
    val mapStyleMode: MapStyleMode = MapStyleMode.NORMAL,
    val showHeatmap: Boolean = false,
    val is3dMode: Boolean = false
)

// حالة الرسم على الخريطة
data class MapDrawingState(
    val drawingMode: DrawingMode = DrawingMode.NONE,
    val drawnPoints: List<LatLng> = emptyList(),
    val totalDistance: Double = 0.0,
    val area: Double = 0.0,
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

class ProjectViewModel(
    private val repository: IReportRepository,
    private val dataStore: DataStore<Preferences>
) : ViewModel() {

    private object PreferencesKeys {
        val KML_URI = stringPreferencesKey("pinned_kml_uri")
    }

    // --- Flows داخلية خاصة ---
    private val projectsFlow = repository.projects
    private val boreholesFlow = repository.boreholes
    private val _polygonFilter = MutableStateFlow<List<LatLng>?>(null)
    private val _drawingState = MutableStateFlow(MapDrawingState())
    private val _namedAreas = MutableStateFlow<List<NamedArea>>(emptyList())
    private val _pinnedKmlUri = MutableStateFlow<Uri?>(null)
    // 🟢 (جديد) Flows لحالة الخريطة
    private val _mapStyleMode = MutableStateFlow(MapStyleMode.NORMAL)
    private val _showHeatmap = MutableStateFlow(false)
    private val _is3dMode = MutableStateFlow(false)


    // --- 🟢 (تحسين الأداء) ---
    private val _processedUiStateFlow: Flow<ProjectListUiState> = combine(
        projectsFlow,
        boreholesFlow,
        _polygonFilter,
        _drawingState,
        _namedAreas,
        _pinnedKmlUri,
        // 🟢 (جديد) إضافة التدفقات الجديدة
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
        // 🟢 (جديد) قراءة القيم الجديدة
        @Suppress("UNCHECKED_CAST")
        val mapStyleMode = values[6] as MapStyleMode
        @Suppress("UNCHECKED_CAST")
        val showHeatmap = values[7] as Boolean
        @Suppress("UNCHECKED_CAST")
        val is3dMode = values[8] as Boolean


        // 1. حساب جميع بيانات المشروع (للإحصائيات)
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

        // 2. تطبيق الفلترة الجغرافية (إذا كانت نشطة)
        val visibleProjectItems = if (polygonFilter != null && polygonFilter.size > 2) {
            allProjectItems.mapNotNull { projectItem ->
                val filteredBoreholes = projectItem.boreholes.filter { borehole ->
                    borehole.latitude != null && borehole.longitude != null &&
                            PolyUtil.containsLocation(
                                LatLng(borehole.latitude!!, borehole.longitude!!),
                                polygonFilter,
                                false
                            )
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

        // 3. إرسال الحالة النهائية
        ProjectListUiState(
            visibleProjects = visibleProjectItems,
            projectCount = allProjectItems.size,
            totalBoreholes = allProjectItems.sumOf { it.boreholeCount },
            isLoading = false,
            mapDrawingState = drawingState.copy(
                pinnedKmlUri = kmlUri
            ),
            isPolygonFilterActive = polygonFilter != null,
            namedAreas = namedAreas,
            // 🟢 (جديد) تمرير الحالات الجديدة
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
    // --- 🟢 (نهاية تحسين الأداء) ---


    init {
        loadInitialKmlUri()
    }

    private fun loadInitialKmlUri() {
        viewModelScope.launch {
            try {
                val uriString = dataStore.data
                    .map { preferences ->
                        preferences[PreferencesKeys.KML_URI]
                    }
                    .first()

                if (!uriString.isNullOrBlank()) {
                    val uri = uriString.toUri()
                    _pinnedKmlUri.value = uri
                    Log.d("ProjectViewModel", "Loading initial KML URI: $uri")
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "Failed to load initial KML URI", e)
                setPinnedKmlUri(null)
            }
        }
    }


    fun setPinnedKmlUri(uri: Uri?) {
        viewModelScope.launch(Dispatchers.IO) {
            dataStore.edit { preferences ->
                if (uri != null) {
                    preferences[PreferencesKeys.KML_URI] = uri.toString()
                } else {
                    preferences.remove(PreferencesKeys.KML_URI)
                }
            }
            _pinnedKmlUri.value = uri
        }
    }


    // --- دوال إدارة المشاريع والجسّات ---

    fun addProject(name: String, client: String, location: String) {
        viewModelScope.launch {
            val newProject = Project(
                id = UUID.randomUUID().toString(),
                name = name,
                client = client,
                location = location
            )
            repository.saveProject(newProject)
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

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
                // --- التدفق 1: إنشاء مشروع جديد ---
                val newProject = Project(
                    id = UUID.randomUUID().toString(),
                    name = newProjectName ?: "New Project",
                    client = newProjectClient ?: "N/A",
                    location = locationString
                )
                repository.saveProject(newProject)
                projectId = newProject.id
            } else {
                // --- التدفق 2: استخدام مشروع حالي ---
                projectId = existingProjectId
            }

            // --- إنشاء الجسّة الجديدة ---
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

    // --- 🟢 (جديد) دوال التحكم بحالة الخريطة ---
    fun setMapStyleMode(mode: MapStyleMode) {
        _mapStyleMode.value = mode
    }

    fun toggleHeatmap() {
        _showHeatmap.update { !it }
    }

    fun toggle3dMode() {
        _is3dMode.update { !it }
    }

    // --- دوال إدارة الخريطة ---

    fun setDrawingMode(mode: DrawingMode) {
        // عند اختيار أداة جديدة، امسح الرسم القديم
        _drawingState.update {
            it.copy(
                drawingMode = if (it.drawingMode == mode) DrawingMode.NONE else mode,
                drawnPoints = emptyList(),
                totalDistance = 0.0,
                area = 0.0 // 🟢 (إضافة) إعادة تعيين المساحة
            )
        }
    }

    fun addDrawingPoint(point: LatLng) {
        _drawingState.update { state ->
            var newPoints = state.drawnPoints + point
            var newDistance = state.totalDistance
            var newArea = state.area

            // 🟢 --- (تعديل) منطق رسم المستطيل ---
            if (state.drawingMode == DrawingMode.RECTANGLE) {
                // إذا كان لدينا نقطتان بالفعل، فهذا يعني أن المستخدم يبدأ مستطيلاً جديداً
                if (newPoints.size > 2) {
                    newPoints = listOf(point) // ابدأ من جديد بالنقطة الحالية
                    newArea = 0.0
                } else if (newPoints.size == 2) {
                    // حساب مساحة المستطيل من نقطتين
                    val rectPoints = listOf(
                        newPoints[0],
                        LatLng(newPoints[0].latitude, newPoints[1].longitude),
                        newPoints[1],
                        LatLng(newPoints[1].latitude, newPoints[0].longitude)
                    )
                    newArea = SphericalUtil.computeArea(rectPoints)
                }
            }
            // 🟢 --- (نهاية التعديل) ---

            else if (state.drawingMode == DrawingMode.MEASURE && newPoints.size > 1) {
                newDistance = SphericalUtil.computeLength(newPoints)
            } else if (state.drawingMode == DrawingMode.POLYGON && newPoints.size > 2) {
                newArea = SphericalUtil.computeArea(newPoints)
            }

            state.copy(
                drawnPoints = newPoints,
                totalDistance = newDistance,
                area = newArea
            )
        }
    }

    fun clearDrawing() {
        _drawingState.value = MapDrawingState() // إعادة تعيين لحالة البداية (ستحتوي على area = 0.0)
        // (ملاحظة: الفلتر لا يزال مطبقاً إذا كان مفعلاً)
    }

    fun applyPolygonFilter(points: List<LatLng>) {
        if (points.size > 2) {
            _polygonFilter.value = points
        }
        clearDrawing() // إخفاء الرسم بعد التطبيق
    }

    fun clearPolygonFilter() {
        _polygonFilter.value = null
        clearDrawing()
    }

    // 🟢 (جديد) دالة لحفظ المنطقة المسماة وتطبيق الفلتر
    fun saveAreaAndApplyFilter(name: String) {
        val currentState = _drawingState.value

        // 🟢 --- (تعديل) منطق حفظ المستطيل أو المضلع ---
        val areaPoints: List<LatLng>?
        val areaHectares: Double

        when (currentState.drawingMode) {
            DrawingMode.POLYGON -> {
                if (currentState.drawnPoints.size < 3) return // لا يمكن حفظ مضلع بأقل من 3 نقاط
                areaPoints = currentState.drawnPoints
                areaHectares = currentState.area / 10000
            }
            DrawingMode.RECTANGLE -> {
                if (currentState.drawnPoints.size != 2) return // لا يمكن حفظ مستطيل بدون نقطتين
                val point1 = currentState.drawnPoints[0]
                val point2 = currentState.drawnPoints[1]
                // بناء النقاط الأربع للمستطيل
                areaPoints = listOf(
                    point1,
                    LatLng(point1.latitude, point2.longitude),
                    point2,
                    LatLng(point2.latitude, point1.longitude)
                )
                areaHectares = currentState.area / 10000
            }
            else -> return // لا تحفظ في وضع القياس أو NONE
        }
        // 🟢 --- (نهاية التعديل) ---

        val newNamedArea = NamedArea(
            name = name,
            points = areaPoints,
            centroid = computeCentroid(areaPoints),
            areaHectares = areaHectares
        )
        // (ملاحظة: هنا يمكنك أيضاً استدعاء repository.saveNamedArea(newNamedArea) لحفظها في DB)
        _namedAreas.update { it + newNamedArea }

        // تطبيق الفلتر ومسح الرسم
        applyPolygonFilter(areaPoints)
    }

    // 🟢 (جديد) دالة لتحديث اسم المنطقة
    fun updateAreaName(areaId: String, newName: String) {
        _namedAreas.update { currentList ->
            currentList.map { area ->
                if (area.id == areaId) {
                    area.copy(name = newName)
                } else {
                    area
                }
            }
        }
        // (ملاحظة: هنا يمكنك استدعاء repository.updateNamedArea(areaId, newName) لتحديثها في DB)
    }

    // 🟢 (جديد) دالة لحذف المنطقة
    fun deleteArea(areaId: String) {
        _namedAreas.update { currentList ->
            currentList.filterNot { it.id == areaId }
        }
        // (ملاحظة: هنا يمكنك استدعاء repository.deleteNamedArea(areaId) لحذفها من DB)
    }
}