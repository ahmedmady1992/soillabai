package com.example.soillab.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Satellite
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.soillab.AppScreen
import com.example.soillab.R
import com.example.soillab.project.MapDrawingState
import com.example.soillab.project.NamedArea
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.StatsHeader
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapType


enum class MapStyleMode {
    NORMAL,
    DARK,
    SATELLITE
}

@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    onNavigate: (AppScreen, Any?) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (boreholeId: String, projectId: String) -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsState()
    val context = LocalContext.current
    var isMapTouched by remember { mutableStateOf(false) }

    // --- إدارة الأذونات ---
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted -> hasLocationPermission = isGranted }
    )

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // --- 🟢 (احترافي) استخدام Scaffold ---
    // Scaffold هو الخيار الأفضل لإدارة العناصر العائمة مثل FAB
    // والكود الخاص بك جاهز تقريباً، لكن لضمان عمل الـ LazyColumn
    // الحالي، سنحتفظ بهيكلك مع تحسينات داخلية.
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        userScrollEnabled = !isMapTouched
    ) {
        // --- 1. نظرة سريعة وإدارة المشاريع ---
        item {
            DashboardAtAGlance(
                uiState = uiState,
                onNavigateToProjectList = onNavigateToProjectList,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // --- 2. قسم الخريطة التفاعلي ---
        item {
            DashboardMapSection(
                // 🟢 (تعديل) تمرير ViewModel بالكامل
                projectViewModel = projectViewModel,
                uiState = uiState,
                onNavigateToBorehole = onNavigateToBorehole,
                hasLocationPermission = hasLocationPermission,
                onMapTouch = { isMapTouched = it }
            )
        }

        // --- 3. الإجراءات السريعة (الخدمات) ---
        item {
            DashboardQuickServices(
                onNavigate = onNavigate,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // --- 4. النشاط الأخير ---
        item {
            DashboardRecentActivity(
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun DashboardAtAGlance(
    uiState: com.example.soillab.project.ProjectListUiState,
    onNavigateToProjectList: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionTitle(title = stringResource(R.string.dashboard_at_a_glance))
        StatsHeader(uiState = uiState)
        OutlinedButton(
            onClick = onNavigateToProjectList,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Domain, contentDescription = null)
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.dashboard_manage_projects))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardMapSection(
    projectViewModel: ProjectViewModel, // 🟢 (تعديل) استقبال الـ ViewModel
    uiState: com.example.soillab.project.ProjectListUiState,
    onNavigateToBorehole: (boreholeId: String, projectId: String) -> Unit,
    hasLocationPermission: Boolean,
    onMapTouch: (Boolean) -> Unit
) {
    val kmlFileUri by remember(uiState.mapDrawingState.pinnedKmlUri) {
        mutableStateOf(uiState.mapDrawingState.pinnedKmlUri)
    }

    // -------------------------------------------------------------------
    // 🟢 (احترافي) تم "رفع" الحالة إلى الـ ViewModel
    // -------------------------------------------------------------------
    // 🟢 (إزالة) تم حذف الحالات المحلية
    // var mapStyleMode by remember { mutableStateOf(MapStyleMode.NORMAL) }
    // var showHeatmap by remember { mutableStateOf(false) }
    // var is3dMode by remember { mutableStateOf(false) }

    // 🟢 (ملاحظة) هذه الحالات خاصة بالنوافذ المؤقتة، يمكن إبقاؤها هنا
    var areaToEdit by remember { mutableStateOf<NamedArea?>(null) }
    var showNameAreaDialog by remember { mutableStateOf(false) }


    val context = LocalContext.current

    val kmlFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    projectViewModel.setPinnedKmlUri(uri)
                } catch (e: SecurityException) {
                    Log.e("DashboardMapSection", "Failed to take persistable URI permission", e)
                }
            }
        }
    )

    if (showNameAreaDialog) {
        NameAreaDialog(
            onDismiss = { showNameAreaDialog = false },
            onConfirm = { name ->
                projectViewModel.saveAreaAndApplyFilter(name)
                showNameAreaDialog = false
            }
        )
    }

    if (areaToEdit != null) {
        val currentArea = areaToEdit!!
        EditOrDeleteAreaDialog(
            area = currentArea,
            onDismiss = { areaToEdit = null },
            onUpdateName = { newName ->
                projectViewModel.updateAreaName(currentArea.id, newName)
                areaToEdit = null
            },
            onDelete = {
                projectViewModel.deleteArea(currentArea.id)
                areaToEdit = null
            }
        )
    }


    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. صف العنوان وزر KML ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(
                title = stringResource(R.string.borehole_location)
            )
            TextButton(
                onClick = {
                    kmlFilePickerLauncher.launch(
                        arrayOf(
                            "application/vnd.google-earth.kmz", // KMZ
                            "application/vnd.google-earth.kml+xml", // KML
                            "application/octet-stream" // KMZ (fallback)
                        )
                    )
                }
            ) {
                Icon(
                    Icons.Default.Public,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.load_kml))
            }
        }

        // --- 2. شريط KML المثبت ---
        AnimatedVisibility(kmlFileUri != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = "ملف مثبت",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(R.string.kml_pin_it_prompt),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    IconButton(
                        onClick = {
                            try {
                                kmlFileUri?.let {
                                    context.contentResolver.releasePersistableUriPermission(
                                        it,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    )
                                }
                            } catch (e: Exception) {
                                Log.w("DashboardMapSection", "Failed to release persistable URI permission (normal on restart)", e)
                            }
                            projectViewModel.setPinnedKmlUri(null)
                        }
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.unload_kml),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // --- 3. (ملاحظة) تم نقل عناصر تحكم الرسم لداخل الـ Box ---

        // 🟢 --- 4. (احترافي) الخريطة وعناصر التحكم العائمة ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(450.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            // --- الخريطة الفعلية ---
            val filteredBoreholes = uiState.visibleProjects.flatMap { it.boreholes }
            MapSection(
                boreholes = filteredBoreholes,
                modifier = Modifier.fillMaxSize(),
                onBoreholeClick = { boreholeId ->
                    val projectItem = uiState.visibleProjects.find { project ->
                        project.boreholes.any { it.id == boreholeId }
                    }
                    val projectId = projectItem?.project?.id

                    if (projectId != null) {
                        onNavigateToBorehole(boreholeId, projectId)
                    } else {
                        Log.e("DashboardScreen", "Project ID not found for Borehole ID: $boreholeId")
                    }
                },
                hasLocationPermission = hasLocationPermission,
                // 🟢 (تعديل) القراءة من uiState
                mapType = if (uiState.mapStyleMode == MapStyleMode.SATELLITE) MapType.SATELLITE else MapType.NORMAL,
                isMapStyleDark = uiState.mapStyleMode == MapStyleMode.DARK,
                showHeatmap = uiState.showHeatmap,
                drawingMode = uiState.mapDrawingState.drawingMode,
                drawnPoints = uiState.mapDrawingState.drawnPoints,
                onMapClick = { latLng: LatLng ->
                    if (uiState.mapDrawingState.drawingMode != DrawingMode.NONE) {
                        projectViewModel.addDrawingPoint(latLng)
                    }
                },
                totalDistance = uiState.mapDrawingState.totalDistance,
                area = uiState.mapDrawingState.area,
                namedAreas = uiState.namedAreas,
                onAreaClick = { area -> areaToEdit = area },
                // 🟢 (تعديل) القراءة من uiState
                is3dMode = uiState.is3dMode,
                kmlUri = kmlFileUri,
                onMapTouch = onMapTouch
            )

            // --- 5. عناصر تحكم نوع الخريطة (عائمة) ---
            MapTypeControls(
                // 🟢 (تعديل) القراءة من uiState
                currentStyleMode = uiState.mapStyleMode,
                showHeatmap = uiState.showHeatmap,
                is3dMode = uiState.is3dMode,
                // 🟢 (تعديل) تمرير دوال الـ ViewModel
                onMapStyleModeChange = projectViewModel::setMapStyleMode,
                onShowHeatmapChange = projectViewModel::toggleHeatmap,
                onIs3dModeChange = projectViewModel::toggle3dMode,
                modifier = Modifier
                    .align(Alignment.TopStart) // 🟢 (احترافي) تم النقل إلى أعلى اليسار
                    .padding(8.dp)
            )

            // --- 6. 🟢 (احترافي) عناصر تحكم الرسم العائمة (FAB) ---
            FloatingMapControls(
                drawingState = uiState.mapDrawingState,
                isFilterActive = uiState.isPolygonFilterActive,
                onSetDrawingMode = { projectViewModel.setDrawingMode(it) },
                onClearDrawing = { projectViewModel.clearDrawing() },
                onClearFilter = { projectViewModel.clearPolygonFilter() },
                modifier = Modifier
                    .align(Alignment.BottomEnd) // 🟢 (احترافي) المكان الأفضل
                    .padding(16.dp)
            )

            // --- 7. ز ر تثبيت المنطقة العائم ---
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.mapDrawingState.drawnPoints.isNotEmpty() &&
                        (uiState.mapDrawingState.drawingMode == DrawingMode.POLYGON ||
                                uiState.mapDrawingState.drawingMode == DrawingMode.RECTANGLE),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Button(
                    onClick = {
                        showNameAreaDialog = true
                    },
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(text = stringResource(R.string.place_area))
                }
            }
        }
    }
}

@Composable
private fun DashboardQuickServices(
    onNavigate: (AppScreen, Any?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionTitle(title = stringResource(R.string.dashboard_quick_services_title))
        Text(
            text = stringResource(R.string.dashboard_info),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(modifier = Modifier.height(660.dp)) {
            TestGridComponent(
                onNavigate = onNavigate,
                isEnabled = true
            )
        }
    }
}

@Composable
private fun DashboardRecentActivity(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionTitle(title = stringResource(R.string.dashboard_recent_activity))
        PlaceholderCard(
            icon = Icons.Default.History,
            text = stringResource(R.string.dashboard_no_recent_activity)
        )
    }
}

// =============================================
// 2. مكونات مساعدة
// =============================================

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
    )
}

@Composable
fun PlaceholderCard(icon: ImageVector, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapTypeControls(
    currentStyleMode: MapStyleMode,
    showHeatmap: Boolean,
    is3dMode: Boolean,
    onMapStyleModeChange: (MapStyleMode) -> Unit,
    onShowHeatmapChange: () -> Unit, // 🟢 (تعديل) أصبحت (Boolean) -> Unit
    onIs3dModeChange: () -> Unit, // 🟢 (تعديل) أصبحت (Boolean) -> Unit
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // --- 1. تبديل ثلاثي (عادي، داكن، قمر صناعي) ---
        Card(
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            // 🟢 (إصلاح) العودة إلى الصف الأفقي، وهو الاستخدام الصحيح
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
            ) {
                SegmentedButton(
                    selected = currentStyleMode == MapStyleMode.NORMAL,
                    onClick = { onMapStyleModeChange(MapStyleMode.NORMAL) },
                    // 🟢 (إصلاح) إزالة 'vertical = true'
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = { Icon(Icons.Outlined.LightMode, contentDescription = "عادي", modifier = Modifier.size(18.dp)) },
                    label = { } // 🟢 Label فارغ أفضل
                )
                SegmentedButton(
                    selected = currentStyleMode == MapStyleMode.DARK,
                    onClick = { onMapStyleModeChange(MapStyleMode.DARK) },
                    // 🟢 (إصلاح) إزالة 'vertical = true'
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = { Icon(Icons.Outlined.DarkMode, contentDescription = "داكن", modifier = Modifier.size(18.dp)) },
                    label = { }
                )
                SegmentedButton(
                    selected = currentStyleMode == MapStyleMode.SATELLITE,
                    onClick = { onMapStyleModeChange(MapStyleMode.SATELLITE) },
                    // 🟢 (إصلاح) إزالة 'vertical = true'
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = { Icon(Icons.Outlined.Satellite, contentDescription = "قمر صناعي", modifier = Modifier.size(18.dp)) },
                    label = { }
                )
            }
        }

        // --- 2. تبديل الخريطة الحرارية ---
        SmallFloatingActionButton(
            onClick = { onShowHeatmapChange() }, // 🟢 (تعديل) استدعاء مباشر
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = if (showHeatmap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Icon(
                imageVector = Icons.Default.Whatshot,
                contentDescription = "تبديل الخريطة الحرارية"
            )
        }

        // --- 3. تبديل وضع 3D ---
        SmallFloatingActionButton(
            onClick = { onIs3dModeChange() }, // 🟢 (تعديل) استدعاء مباشر
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = if (is3dMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Icon(
                imageVector = Icons.Default.ViewInAr,
                contentDescription = "تبديل وضع 3D"
            )
        }
    }
}


/**
 * 🟢 (احترافي) عناصر تحكم الرسم العائمة (Speed Dial FAB)
 * هذا يحل محل `MapDrawingControls` القديم
 */
@Composable
private fun FloatingMapControls(
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentMode = drawingState.drawingMode
    val hasPoints = drawingState.drawnPoints.isNotEmpty()

    // --- إذا كان الفلتر مفعلاً، أظهر زر "إلغاء الفلتر" فقط ---
    if (isFilterActive) {
        FloatingActionButton(
            onClick = onClearFilter,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            modifier = modifier
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Icon(Icons.Default.FilterAltOff, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.clear_filter))
            }
        }
        return
    }

    // --- إذا لم يكن الفلتر مفعلاً، أظهر الـ FAB الخاص بالرسم ---
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. الأزرار الفرعية (تظهر عند التوسيع) ---
        AnimatedVisibility(visible = isExpanded) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // زر المسح
                if (hasPoints) {
                    SmallFloatingActionButton(
                        onClick = {
                            onClearDrawing()
                            isExpanded = false
                        },
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.clear_drawing))
                    }
                }
                // زر القياس
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.MEASURE) },
                    containerColor = if (currentMode == DrawingMode.MEASURE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = stringResource(R.string.drawing_mode_measure))
                }
                // زر المستطيل
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.RECTANGLE) },
                    containerColor = if (currentMode == DrawingMode.RECTANGLE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.CropSquare, contentDescription = stringResource(R.string.drawing_mode_rectangle))
                }
                // زر المضلع
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.POLYGON) },
                    containerColor = if (currentMode == DrawingMode.POLYGON) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.drawing_mode_draw))
                }
            }
        }

        // --- 2. الزر الرئيسي (FAB) ---
        FloatingActionButton(
            onClick = {
                // إذا كان المستخدم يرسم، يصبح الزر "إغلاق"
                if (currentMode != DrawingMode.NONE) {
                    onSetDrawingMode(DrawingMode.NONE)
                    isExpanded = false
                } else {
                    // إذا لم يكن يرسم، يفتح القائمة
                    isExpanded = !isExpanded
                }
            },
            containerColor = if (currentMode != DrawingMode.NONE) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
        ) {
            AnimatedContent(targetState = currentMode != DrawingMode.NONE) { isDrawing ->
                if (isDrawing) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق الرسم")
                } else {
                    Icon(Icons.Default.Edit, contentDescription = "فتح أدوات الرسم")
                }
            }
        }
    }
}


// --- 🟢 (جديد) نافذة لتعديل أو حذف منطقة ---
@Composable
private fun EditOrDeleteAreaDialog(
    area: NamedArea,
    onDismiss: () -> Unit,
    onUpdateName: (name: String) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(area.name) }
    val isNameValid = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_area_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.area_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onUpdateName(name) },
                enabled = isNameValid && name != area.name
            ) {
                Text(stringResource(R.string.save_changes))
            }
        },
        dismissButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete_area))
                }

                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}


@Composable
private fun NameAreaDialog(
    onDismiss: () -> Unit,
    onConfirm: (name:String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val isNameValid = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.name_area_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.area_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = isNameValid
            ) {
                Text(stringResource(R.string.save_and_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}