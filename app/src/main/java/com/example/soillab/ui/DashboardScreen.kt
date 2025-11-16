package com.example.soillab.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.data.Project
// 🟢 استيراد DrawingMode الصحيح
import com.example.soillab.ui.DrawingMode
import com.example.soillab.project.MapStyle
import com.example.soillab.project.NamedArea
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.ProjectCard
import com.example.soillab.ui.components.ProjectItemUiState
import com.example.soillab.ui.TestGridComponent
import com.example.soillab.ui.navigation.AppScreen
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    // Callbacks
    onHydrometerClick: () -> Unit = {},
    onPermeabilityClick: () -> Unit = {},
    onDcpClick: () -> Unit = {},
    onMaterialStrengthClick: () -> Unit = {},
    onFwdClick: () -> Unit = {},
    onAggregateSgClick: () -> Unit = {},
    onUnitWeightClick: () -> Unit = {}
) {
    val uiState by projectViewModel.uiState.collectAsState()

    // حالة الـ BottomSheet
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
    )

    // إعدادات الكاميرا الافتراضية (على الرياض كمثال)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f)
    }

    // حالات الحوارات (Dialogs)
    var showSaveAreaDialog by remember { mutableStateOf(false) }
    var areaNameInput by remember { mutableStateOf("") }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 180.dp,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetContent = {
            // محتوى اللوحة السفلية (Tests + Projects)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f) // تأخذ 85% من الشاشة عند التوسيع الكامل
                    .padding(16.dp)
            ) {
                // مقبض السحب (Handle bar)
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(Color.LightGray, RoundedCornerShape(2.dp))
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.available_tests),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // شبكة الاختبارات (Test Grid)
                TestGridComponent(
                    onTestClick = onTestClick
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Projects",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToProjectList) {
                        Text("View All")
                    }
                }

                // قائمة المشاريع المختصرة
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.filteredProjects.take(5)) { project ->
                        ProjectCard(
                            project = project,
                            onClick = {
                                onNavigateToProjectList()
                            },
                            onDelete = { projectViewModel.deleteProject(project.id) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // محتوى الشاشة الرئيسية (الخريطة وأدوات التحكم)
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

            // --- 1. Google Map ---
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    mapType = when (uiState.mapStyle) {
                        MapStyle.STANDARD -> MapType.NORMAL
                        MapStyle.SATELLITE -> MapType.SATELLITE
                        MapStyle.TERRAIN -> MapType.TERRAIN
                        MapStyle.HYBRID -> MapType.HYBRID
                    },
                    isBuildingEnabled = uiState.is3dMode
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    compassEnabled = true
                ),
                onMapClick = { latLng ->
                    // 🟢 تصحيح الوصول: uiState.drawingState.drawingMode
                    if (uiState.drawingState.drawingMode != DrawingMode.NONE) {
                        projectViewModel.addDrawingPoint(latLng)
                    }
                }
            ) {
                // رسم المضلع الحالي أثناء الرسم
                // 🟢 تصحيح الوصول: uiState.drawingState.drawingMode
                if (uiState.drawingState.drawingMode == DrawingMode.POLYGON && uiState.currentDrawingPoints.isNotEmpty()) {
                    Polygon(
                        points = uiState.currentDrawingPoints,
                        fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        strokeColor = MaterialTheme.colorScheme.primary,
                        strokeWidth = 5f
                    )
                    // نقاط الارتكاز
                    uiState.currentDrawingPoints.forEach { point ->
                        Circle(
                            center = point,
                            radius = 10.0, // meters
                            fillColor = MaterialTheme.colorScheme.secondary,
                            strokeColor = Color.White
                        )
                    }
                }

                // رسم المناطق المحفوظة (Saved Areas)
                uiState.savedAreas.forEach { area ->
                    Polygon(
                        points = area.points,
                        fillColor = if (uiState.activeFilterArea == area)
                            Color.Green.copy(alpha = 0.3f)
                        else Color.Gray.copy(alpha = 0.2f),
                        strokeColor = if (uiState.activeFilterArea == area) Color.Green else Color.Gray,
                        strokeWidth = 3f,
                        clickable = true,
                        onClick = {
                            // يمكن تفعيل الفلتر عند النقر على المنطقة
                        }
                    )
                }

                // رسم دبابيس الجسات (Borehole Markers)
                uiState.boreholes.forEach { borehole ->
                    if (borehole.latitude != 0.0 && borehole.longitude != 0.0) {
                        Marker(
                            state = MarkerState(position = LatLng(borehole.latitude!!, borehole.longitude!!)),
                            title = borehole.name,
                            snippet = "Depth: ${borehole.depth}m",
                            onClick = {
                                onNavigateToBorehole(borehole.id, borehole.projectId)
                                true
                            }
                        )
                    }
                }
            }

            // --- 2. أدوات التحكم العائمة (Floating Controls) ---
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 50.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // زر البحث
                FloatingActionButton(
                    onClick = onNavigateToSearch,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search")
                }

                // زر الإعدادات
                FloatingActionButton(
                    onClick = onNavigateToSettings,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                }

                // زر التحكم في طبقات الخريطة
                MapControlFab(
                    icon = Icons.Default.Layers,
                    onClick = {
                        val nextStyle = when(uiState.mapStyle) {
                            MapStyle.STANDARD -> MapStyle.SATELLITE
                            else -> MapStyle.STANDARD
                        }
                        projectViewModel.setMapStyleMode(nextStyle)
                    }
                )

                // زر الوضع ثلاثي الأبعاد
                MapControlFab(
                    icon = if (uiState.is3dMode) Icons.Default.ViewInAr else Icons.Default.Map,
                    onClick = { projectViewModel.toggle3dMode() }
                )

                // أدوات الرسم (قلم)
                MapControlFab(
                    icon = Icons.Default.Edit,
                    // 🟢 تصحيح الوصول: uiState.drawingState.drawingMode
                    isActive = uiState.drawingState.drawingMode == DrawingMode.POLYGON,
                    onClick = {
                        if (uiState.drawingState.drawingMode == DrawingMode.POLYGON) {
                            // إنهاء الرسم وفتح حوار الحفظ إذا كان هناك نقاط كافية
                            if (uiState.currentDrawingPoints.size >= 3) {
                                showSaveAreaDialog = true
                            } else {
                                projectViewModel.setDrawingMode(DrawingMode.NONE)
                            }
                        } else {
                            projectViewModel.setDrawingMode(DrawingMode.POLYGON)
                        }
                    }
                )

                // زر الإلغاء (يظهر فقط أثناء الرسم)
                // 🟢 تصحيح الوصول: uiState.drawingState.drawingMode
                if (uiState.drawingState.drawingMode != DrawingMode.NONE) {
                    MapControlFab(
                        icon = Icons.Default.Close,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = {
                            projectViewModel.clearDrawing()
                            projectViewModel.setDrawingMode(DrawingMode.NONE)
                        }
                    )
                }
            }

            // --- 3. شريط الحالة (عند تفعيل فلتر منطقة) ---
            if (uiState.activeFilterArea != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filtering: ${uiState.activeFilterArea?.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear Filter",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { projectViewModel.clearPolygonFilter() },
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---
    if (showSaveAreaDialog) {
        AlertDialog(
            onDismissRequest = { showSaveAreaDialog = false },
            title = { Text("Save Area") },
            text = {
                OutlinedTextField(
                    value = areaNameInput,
                    onValueChange = { areaNameInput = it },
                    label = { Text("Area Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    projectViewModel.saveAreaAndApplyFilter(areaNameInput)
                    showSaveAreaDialog = false
                    areaNameInput = ""
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAreaDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MapControlFab(
    icon: ImageVector,
    onClick: () -> Unit,
    isActive: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = if (isActive) MaterialTheme.colorScheme.primary else containerColor,
        contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary else contentColor,
        modifier = Modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
    }
}