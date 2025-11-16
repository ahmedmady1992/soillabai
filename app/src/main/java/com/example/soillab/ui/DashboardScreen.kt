package com.example.soillab.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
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
// 🟢 (جديد) أيقونة أداة الدائرة
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.soillab.R
import com.example.soillab.project.MapDrawingState
import com.example.soillab.project.NamedArea
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.StatsHeader
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapType
import com.example.soillab.project.ProjectListUiState
import androidx.compose.ui.unit.sp
// 🟢 (إضافة) استيراد TestGridComponent و TestItem
import com.example.soillab.ui.components.TestGridComponent
import com.example.soillab.ui.components.TestItem
import java.util.Locale
// ❌ (حذف) إزالة الاستيرادات غير الصحيحة
// import androidx.compose.ui.res.*
// import androidx.compose.ui.res.vectorResource

enum class MapStyleMode {
    NORMAL,
    DARK,
    SATELLITE
}
enum class AppScreen {
    ATTERBERG_LIMITS_TEST,
    SIEVE_ANALYSIS,
    CBR_TEST,
    PROCTOR_TEST,
    SPECIFIC_GRAVITY,
    FIELD_DENSITY, // (Sand Cone)
    LA_ABRASION_TEST,
    PARTICLE_SHAPE_TEST,
    SOUNDNESS_TEST,
    CLAY_LUMPS_TEST,
    SAND_EQUIVALENT_TEST,
    RESILIENT_MODULUS,
    OVERSIZE_CORRECTION,
    DIRECT_SHEAR,
    UNCONFINED_TEST,
    TRIAXIAL_TEST,
    CONSOLIDATION_TEST,
    // 🟢 (إضافة) الاختبارات الجديدة
    HYDROMETER,
    PERMEABILITY,
    DCP,
    MATERIAL_STRENGTH,
    FWD,
    AGGREGATE_SG,
    AGGREGATE_UNIT_WEIGHT,
    RELATIVE_DENSITY // 🟢 (إضافة) التأكد من وجود هذا أيضاً
}
/**
 * 🟢 (شاشة مُعاد هيكلتها بالكامل)
 * تستخدم BottomSheetScaffold لعرض الخريطة في الخلفية
 * وعرض المحتوى في لوحة سفلية قابلة للسحب.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    // 🟢 (تعديل) onNavigate أصبحت onTestClick لتطابق
    onTestClick: (String) -> Unit, // 🟢 (تعديل) هذه الدالة تُستخدم الآن بواسطة TestGridComponent
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (boreholeId: String, projectId: String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    // 🟢 (إضافة) جميع دوال النقر الجديدة
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    val uiState by projectViewModel.uiState.collectAsState()
    val context = LocalContext.current
    var isMapTouched by remember { mutableStateOf(false) }

    // --- إدارة الأذونات --- (بدون تغيير)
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

    // --- 🟢 (احترافي) استخدام BottomSheetScaffold --- (بدون تغيير)
    val sheetState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            skipHiddenState = true
        )
    )

    // 🟢 (إضافة جديدة) تغليف الواجهة بـ Scaffold لإضافة الشريط العلوي
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.dashboard_title), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.search_hub_title)
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings_title)
                        )
                    }
                }
            )
        }
    ) { scaffoldPadding -> // 🟢 استخدام الحشوة (padding) من الـ Scaffold الخارجي

        BottomSheetScaffold(
            // 🟢 تمرير الحشوة (padding) إلى هنا
            modifier = Modifier.padding(scaffoldPadding),
            scaffoldState = sheetState,
            sheetPeekHeight = 240.dp,
            // 🟢 المحتوى السفلي (القابل للسحب)
            sheetContent = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.9f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // ... (جميع items محتوى الـ BottomSheet بدون تغيير) ...
                    // --- 1. "مقبض السحب" (اختياري) ---
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            )
                        }
                    }

                    // --- 2. نظرة سريعة (محتوى الـ Peek) ---
                    item {
                        DashboardAtAGlance(
                            uiState = uiState,
                            onNavigateToProjectList = onNavigateToProjectList,
                            modifier = Modifier.padding(horizontal = 0.dp)
                        )
                    }

                    // --- 3. الإجراءات السريعة (الخدمات) ---
                    item {
                        DashboardQuickServices(
                            onTestClick = onTestClick, // 🟢 (تعديل)
                            // 🟢 (إضافة) تمرير جميع دوال النقر
                            onHydrometerClick = onHydrometerClick,
                            onPermeabilityClick = onPermeabilityClick,
                            onDcpClick = onDcpClick,
                            onMaterialStrengthClick = onMaterialStrengthClick,
                            onFwdClick = onFwdClick,
                            onAggregateSgClick = onAggregateSgClick,
                            onUnitWeightClick = onUnitWeightClick,
                            modifier = Modifier.padding(horizontal = 0.dp)
                        )
                    }

                    // --- 4. النشاط الأخير ---
                    item {
                        DashboardRecentActivity(
                            modifier = Modifier.padding(horizontal = 0.dp)
                        )
                    }

                    // إضافة مسافة في الأسفل لتجنب تداخل شريط التنقل السفلي
                    item {
                        Spacer(modifier = Modifier.height(60.dp))
                    }
                }
            },
            // 🟢 المحتوى الرئيسي (الخريطة في الخلفية)
            content = { padding -> // 'padding' هذا من الـ BottomSheetScaffold الداخلي
                // 🟢 (تعديل) تمرير uiState بالكامل
                DashboardMapSection(
                    projectViewModel = projectViewModel,
                    uiState = uiState, // 🟢 تمرير uiState بالكامل
                    onNavigateToBorehole = onNavigateToBorehole,
                    hasLocationPermission = hasLocationPermission,
                    onMapTouch = { isMapTouched = it }
                )
            }
        )
    }
}

// ... (Composables بدون تغيير: DashboardAtAGlance, DashboardRecentActivity, SectionTitle, PlaceholderCard) ...
@Composable
private fun DashboardAtAGlance(
    uiState: ProjectListUiState,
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
@Composable
private fun DashboardQuickServices(
    // 🟢 (تعديل) استقبال جميع دوال النقر
    onTestClick: (String) -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 🟢 (تعديل) قائمة TestItems أصبحت الآن هنا، كما هو متوقع في ملفك
    // 🟢 (تصحيح) استبدال `Companion.vectorResource` بـ `Icons.Filled.*`
    val testItems = listOf(
        TestItem(stringResource(R.string.sieve_analysis), Icons.Filled.Grain, "sieve"),
        TestItem(stringResource(R.string.atterberg_limits), Icons.Filled.WaterDrop, "atterberg"),
        TestItem(stringResource(R.string.proctor_test), Icons.Filled.LineWeight, "proctor"),
        TestItem(stringResource(R.string.cbr_test), Icons.Filled.Compress, "cbr"),
        TestItem(stringResource(R.string.specific_gravity), Icons.Filled.Iso, "specific_gravity"),
        TestItem(stringResource(R.string.sand_cone_test), Icons.Filled.Grass, "sand_cone"),

        // --- 🟢 (إضافة 7 اختبارات جديدة) ---
        TestItem(stringResource(id = R.string.hydrometer_analysis), Icons.Filled.Science, "hydrometer"),
        TestItem(stringResource(id = R.string.permeability_test), Icons.Filled.FilterAlt, "permeability"),
        TestItem(stringResource(id = R.string.dcp_test), Icons.Filled.TrendingDown, "dcp"),
        TestItem(stringResource(id = R.string.material_strength_test), Icons.Filled.Bolt, "strength"),
        TestItem(stringResource(id = R.string.fwd_test), Icons.Filled.Waves, "fwd"),
        TestItem(stringResource(id = R.string.agg_sg_test), Icons.Filled.ScatterPlot, "agg_sg"),
        TestItem(stringResource(id = R.string.agg_unit_weight_test), Icons.Filled.FitnessCenter, "agg_unit_weight"),
        // --- (نهاية الإضافة) ---

        TestItem(stringResource(R.string.direct_shear_test), Icons.Filled.ContentCut, "direct_shear"),
        TestItem(stringResource(R.string.consolidation_test), Icons.Filled.ArrowDownward, "consolidation"),
        TestItem(stringResource(R.string.unconfined_compression_test), Icons.Filled.VerticalAlignCenter, "unconfined"),
        TestItem(stringResource(R.string.triaxial_test_uu), Icons.Filled.DonutLarge, "triaxial"),
        TestItem(stringResource(R.string.oversize_correction_title), Icons.Filled.Calculate, "correction"),
        TestItem(stringResource(R.string.relative_density), Icons.Filled.DensityMedium, "relative_density"), // 🟢 (تصحيح)

        TestItem(stringResource(R.string.agg_la_abrasion_title), Icons.Filled.Diamond, "la_abrasion"),
        TestItem(stringResource(R.string.soundness_title), Icons.Filled.AcUnit, "soundness"),
        TestItem(stringResource(R.string.sand_equivalent_title), Icons.Filled.Science, "sand_equivalent"),
        TestItem(stringResource(R.string.particle_shape_title), Icons.Filled.AspectRatio, "particle_shape"),
        TestItem(stringResource(R.string.clay_lumps_title), Icons.Filled.BubbleChart, "clay_lumps"),
        TestItem(stringResource(R.string.mr_title), Icons.Filled.Analytics, "resilient_modulus")
    )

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

        // 🟢 (تعديل) استدعاء TestGridComponent بالمنطق الصحيح
        TestGridComponent(
            modifier = Modifier.fillMaxWidth(),
            testItems = testItems,
            onTestClick = { test ->
                // 🟢 (تعديل) هذا الـ when block هو الذي يربط كل شيء
                when (test.route) {
                    // 🟢 ========== (بداية التصحيح) ==========
                    // أنت تستخدم .name هنا، وهو صحيح 100%
                    "sieve" -> onTestClick(AppScreen.SIEVE_ANALYSIS.name)
                    "atterberg" -> onTestClick(AppScreen.ATTERBERG_LIMITS_TEST.name)
                    "proctor" -> onTestClick(AppScreen.PROCTOR_TEST.name)
                    "cbr" -> onTestClick(AppScreen.CBR_TEST.name)
                    "specific_gravity" -> onTestClick(AppScreen.SPECIFIC_GRAVITY.name)
                    "sand_cone" -> onTestClick(AppScreen.FIELD_DENSITY.name)
                    // 🟢 ========== (نهاية التصحيح) ==========

                    // --- 🟢 (إضافة 7 حالات جديدة) ---
                    "hydrometer" -> onHydrometerClick()
                    "permeability" -> onPermeabilityClick()
                    "dcp" -> onDcpClick()
                    "strength" -> onMaterialStrengthClick()
                    "fwd" -> onFwdClick()
                    "agg_sg" -> onAggregateSgClick()
                    "agg_unit_weight" -> onUnitWeightClick()
                    // --- (نهاية الإضافة) ---

                    "direct_shear" -> onTestClick(AppScreen.DIRECT_SHEAR.name)
                    "consolidation" -> onTestClick(AppScreen.CONSOLIDATION_TEST.name)
                    "unconfined" -> onTestClick(AppScreen.UNCONFINED_TEST.name)
                    "triaxial" -> onTestClick(AppScreen.TRIAXIAL_TEST.name)
                    "correction" -> onTestClick(AppScreen.OVERSIZE_CORRECTION.name)
                    "relative_density" -> onTestClick(AppScreen.RELATIVE_DENSITY.name)
                    "la_abrasion" -> onTestClick(AppScreen.LA_ABRASION_TEST.name)
                    "soundness" -> onTestClick(AppScreen.SOUNDNESS_TEST.name)
                    "sand_equivalent" -> onTestClick(AppScreen.SAND_EQUIVALENT_TEST.name)
                    "particle_shape" -> onTestClick(AppScreen.PARTICLE_SHAPE_TEST.name)
                    "clay_lumps" -> onTestClick(AppScreen.CLAY_LUMPS_TEST.name)
                    "resilient_modulus" -> onTestClick(AppScreen.RESILIENT_MODULUS.name)
                }
            }
        )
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
/**
 * 🟢 (مُعاد هيكلته)
 * هذا المكون الآن يضع الخريطة كخلفية كاملة
 * يرسم عناصر التحكم كطبقات عائمة فوقها.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardMapSection(
    projectViewModel: ProjectViewModel,
    uiState: ProjectListUiState, // 🟢 (تعديل) استقبال uiState بالكامل
    onNavigateToBorehole: (boreholeId: String, projectId: String) -> Unit,
    hasLocationPermission: Boolean,
    onMapTouch: (Boolean) -> Unit
) {
    // 🟢 (تعديل) قراءة حالة الرسم من uiState
    val drawingState = uiState.mapDrawingState
    val kmlFileUri by remember(drawingState.pinnedKmlUri) {
        mutableStateOf(drawingState.pinnedKmlUri)
    }

    // ... (الحالات الداخلية ومربعات الحوار بدون تغيير) ...
    var areaToEdit by remember { mutableStateOf<NamedArea?>(null) }
    var areaToDelete by remember { mutableStateOf<NamedArea?>(null) }
    var showNameAreaDialog by remember { mutableStateOf(false) }
    var showTooltips by remember { mutableStateOf(true) }
    var areaToInspect by remember { mutableStateOf<NamedArea?>(null) } // لعرض المعلومات
    var areaToManage by remember { mutableStateOf<NamedArea?>(null) }  // للتعديل أو الحذف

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
    val isKmlLoaded = kmlFileUri != null
    val onLoadKml = {
        kmlFilePickerLauncher.launch(
            arrayOf(
                "application/vnd.google-earth.kmz", // KMZ
                "application/vnd.google-earth.kml+xml", // KML
                "application/octet-stream" // KMZ (fallback)
            )
        )
    }
    val onUnloadKml = {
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

    if (showNameAreaDialog) {
        NameAreaDialog(
            onDismiss = { showNameAreaDialog = false },
            onConfirm = { name ->
                projectViewModel.saveAreaAndApplyFilter(name)
                showNameAreaDialog = false
            }
        )
    }
    // ... (باقي مربعات الحوار بدون تغيير) ...
    if (areaToInspect != null) {
        AreaInfoDialog(
            area = areaToInspect!!,
            onDismiss = { areaToInspect = null }
        )
    }
    if (areaToManage != null) {
        ManageAreaDialog(
            area = areaToManage!!,
            onDismiss = { areaToManage = null },
            onEdit = {
                areaToEdit = areaToManage // فتح مربع حوار التعديل
                areaToManage = null
            },
            onDelete = {
                areaToDelete = areaToManage // فتح مربع حوار الحذف
                areaToManage = null
            }
        )
    }
    if (areaToEdit != null) {
        val currentArea = areaToEdit!!
        EditAreaDialog(
            area = currentArea,
            onDismiss = { areaToEdit = null },
            onUpdateName = { newName ->
                projectViewModel.updateAreaName(currentArea.id, newName)
                areaToEdit = null
            }
        )
    }
    if (areaToDelete != null) {
        val areaName = areaToDelete!!.name
        DeleteAreaConfirmationDialog(
            areaName = areaName,
            onDismiss = { areaToDelete = null },
            onConfirm = {
                projectViewModel.deleteArea(areaToDelete!!.id)
                areaToDelete = null
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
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
            mapType = if (uiState.mapStyleMode == MapStyleMode.SATELLITE) MapType.SATELLITE else MapType.NORMAL,
            isMapStyleDark = uiState.mapStyleMode == MapStyleMode.DARK,
            showHeatmap = uiState.showHeatmap,
            // 🟢 (تعديل) تمرير بيانات الرسم المحدثة
            drawingMode = drawingState.drawingMode,
            drawnPoints = drawingState.drawnPoints,
            totalDistance = drawingState.totalDistance,
            area = drawingState.area,
            segments = drawingState.segments, // 🟢 (جديد) تمرير القطع
            radius = drawingState.radius,     // 🟢 (جديد) تمرير نصف القطر
            //
            namedAreas = uiState.namedAreas,
            onAreaClick = { area -> areaToInspect = area },
            onAreaLongClick = { area -> areaToManage = area },
            is3dMode = uiState.is3dMode,
            kmlUri = kmlFileUri,
            onMapClick = { latLng: LatLng ->
                // 🟢 (تعديل) استخدام drawingState
                if (drawingState.drawingMode != DrawingMode.NONE) {
                    projectViewModel.addDrawingPoint(latLng)
                }
            },
            onMapTouch = {
                onMapTouch(it)
                if (it && showTooltips) {
                    showTooltips = false
                }
            }
        )

        // 🟢 (احترافي) إضافة شريط معلومات القياس
        MeasurementInfoOverlay(
            drawingState = drawingState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                // 🟢 (تعديل) إزاحته للأسفل ليناسب الشريط العلوي الجديد
                .padding(top = 8.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // ... (MapTypeControls بدون تغيير) ...
            MapTypeControls(
                currentStyleMode = uiState.mapStyleMode,
                showHeatmap = uiState.showHeatmap,
                is3dMode = uiState.is3dMode,
                isKmlLoaded = isKmlLoaded,
                onMapStyleModeChange = projectViewModel::setMapStyleMode,
                onShowHeatmapChange = projectViewModel::toggleHeatmap,
                onIs3dModeChange = projectViewModel::toggle3dMode,
                onLoadKml = onLoadKml,
                onUnloadKml = onUnloadKml,
                showTooltips = showTooltips
            )
            // 🟢 (تعديل) تمرير drawingState المحدثة
            FloatingMapControls(
                drawingState = drawingState,
                isFilterActive = uiState.isPolygonFilterActive,
                onSetDrawingMode = { projectViewModel.setDrawingMode(it) },
                onClearDrawing = { projectViewModel.clearDrawing() },
                onClearFilter = { projectViewModel.clearPolygonFilter() },
                showTooltips = showTooltips
            )
        }

        // 🟢 (تعديل) استخدام drawingState
        AnimatedVisibility(
            visible = drawingState.drawnPoints.isNotEmpty() &&
                    (drawingState.drawingMode == DrawingMode.POLYGON ||
                            drawingState.drawingMode == DrawingMode.RECTANGLE),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 264.dp) // 240dp (peek) + 24dp (margin)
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


// ... (MapTypeControls بدون تغيير) ...
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapTypeControls(
    currentStyleMode: MapStyleMode,
    showHeatmap: Boolean,
    is3dMode: Boolean,
    isKmlLoaded: Boolean,
    onMapStyleModeChange: (MapStyleMode) -> Unit,
    onShowHeatmapChange: () -> Unit,
    onIs3dModeChange: () -> Unit,
    onLoadKml: () -> Unit,
    onUnloadKml: () -> Unit,
    showTooltips: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Card(
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                ) {
                    SegmentedButton(
                        selected = currentStyleMode == MapStyleMode.NORMAL,
                        onClick = { onMapStyleModeChange(MapStyleMode.NORMAL) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.Outlined.LightMode, contentDescription = "عادي", modifier = Modifier.size(18.dp)) },
                        label = { Text("عادي") }
                    )
                    SegmentedButton(
                        selected = currentStyleMode == MapStyleMode.DARK,
                        onClick = { onMapStyleModeChange(MapStyleMode.DARK) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Outlined.DarkMode, contentDescription = "داكن", modifier = Modifier.size(18.dp)) },
                        label = { Text("داكن") }
                    )
                    SegmentedButton(
                        selected = currentStyleMode == MapStyleMode.SATELLITE,
                        onClick = { onMapStyleModeChange(MapStyleMode.SATELLITE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = { Icon(Icons.Outlined.Satellite, contentDescription = "قمر صناعي", modifier = Modifier.size(18.dp)) },
                        label = { Text("قمر") }
                    )
                }
            }
            AnimatedVisibility(visible = showTooltips, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                TooltipChip(stringResource(R.string.tooltip_map_type))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallFloatingActionButton(
                onClick = { onShowHeatmapChange() },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = if (showHeatmap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = "تبديل الخريطة الحرارية"
                )
            }
            AnimatedVisibility(visible = showTooltips, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                TooltipChip(stringResource(R.string.tooltip_heatmap))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallFloatingActionButton(
                onClick = { onIs3dModeChange() },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = if (is3dMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(
                    imageVector = Icons.Default.ViewInAr,
                    contentDescription = "تبديل وضع 3D"
                )
            }
            AnimatedVisibility(visible = showTooltips, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                TooltipChip(stringResource(R.string.tooltip_3d_mode))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = {
                    PlainTooltip {
                        Text(
                            if (isKmlLoaded) stringResource(R.string.unload_kml)
                            else stringResource(R.string.load_kml)
                        )
                    }
                },
                state = rememberTooltipState()
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        if (isKmlLoaded) {
                            onUnloadKml()
                        } else {
                            onLoadKml()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = if (isKmlLoaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = if (isKmlLoaded) stringResource(R.string.unload_kml) else stringResource(R.string.load_kml)
                    )
                }
            }
            AnimatedVisibility(visible = showTooltips, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                TooltipChip(stringResource(R.string.tooltip_kml))
            }
        }
    }
}

// ----------------------------------------------------
// 🟢 (احترافي) شريط معلومات القياس
// ----------------------------------------------------
@Composable
private fun MeasurementInfoOverlay(
    drawingState: MapDrawingState,
    modifier: Modifier = Modifier
) {
    // إظهار الشريط فقط إذا كان هناك رسم نشط
    AnimatedVisibility(
        visible = drawingState.drawnPoints.isNotEmpty() && drawingState.drawingMode != DrawingMode.NONE,
        modifier = modifier,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically()
    ) {
        Card(
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // عرض المعلومات بناءً على وضع الرسم
                when (drawingState.drawingMode) {
                    DrawingMode.MEASURE -> {
                        Text(
                            text = "المسافة الإجمالية",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f م", drawingState.totalDistance),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DrawingMode.POLYGON, DrawingMode.RECTANGLE -> {
                        Text(
                            text = "المساحة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f م²", drawingState.area),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        // عرض الهكتار إذا كانت المساحة كبيرة
                        if (drawingState.area > 1000) {
                            Text(
                                text = String.format(Locale.US, "(%.2f هكتار)", drawingState.area / 10000),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    DrawingMode.CIRCLE -> {
                        Text(
                            text = "نصف القطر: ${String.format(Locale.US, "%.1f م", drawingState.radius)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المساحة: ${String.format(Locale.US, "%.1f م²", drawingState.area)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DrawingMode.NONE -> {
                        // لا يعرض شيء (مغطى بـ AnimatedVisibility)
                    }
                }
            }
        }
    }
}


@Composable
private fun FloatingMapControls(
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    showTooltips: Boolean,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentMode = drawingState.drawingMode
    val hasPoints = drawingState.drawnPoints.isNotEmpty()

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

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AnimatedVisibility(visible = isExpanded) {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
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
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.MEASURE) },
                    containerColor = if (currentMode == DrawingMode.MEASURE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = stringResource(R.string.drawing_mode_measure))
                }
                // ----------------------------------------------------
                // 🟢 (مبتكر) إضافة زر أداة الدائرة
                // ----------------------------------------------------
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.CIRCLE) },
                    containerColor = if (currentMode == DrawingMode.CIRCLE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Adjust, contentDescription = "قياس دائرة")
                }
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.RECTANGLE) },
                    containerColor = if (currentMode == DrawingMode.RECTANGLE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.CropSquare, contentDescription = stringResource(R.string.drawing_mode_rectangle))
                }
                SmallFloatingActionButton(
                    onClick = { onSetDrawingMode(DrawingMode.POLYGON) },
                    containerColor = if (currentMode == DrawingMode.POLYGON) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.drawing_mode_draw))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FloatingActionButton(
                onClick = {
                    if (currentMode != DrawingMode.NONE) {
                        onSetDrawingMode(DrawingMode.NONE) // الضغط عليه أثناء الرسم يلغي الوضع
                        isExpanded = false
                    } else {
                        isExpanded = !isExpanded // الضغط عليه وهو مغلق يفتح الأدوات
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
            AnimatedVisibility(visible = showTooltips && !isExpanded, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                TooltipChip(stringResource(R.string.tooltip_draw_tools))
            }
        }
    }
}


// ... (جميع مربعات الحوار المتبقية بدون تغيير) ...
@Composable
private fun EditAreaDialog(
    area: NamedArea,
    onDismiss: () -> Unit,
    onUpdateName: (name: String) -> Unit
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
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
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

@Composable
private fun DeleteAreaConfirmationDialog(
    areaName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_area_title)) },
        text = {
            Text(
                text = stringResource(R.string.delete_area_confirmation_message, areaName)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun AreaInfoDialog(
    area: NamedArea,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(area.name) },
        text = {
            Text(
                // 🟢 التصحيح الأخير: استخدام area.areaHectares وتحويله
                text = stringResource(R.string.area_info_message, String.format("%.2f", area.areaHectares * 10000)),
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 18.sp
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun ManageAreaDialog(
    area: NamedArea,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Build, contentDescription = null) },
        title = { Text(area.name) },
        text = {
            // 🟢 (تعديل) استخدام Column لعرض الخيارات كقائمة
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.manage_area_prompt))
                Spacer(modifier = Modifier.height(16.dp))
                // زر تعديل الاسم
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.edit_name))
                        Spacer(Modifier.weight(1f)) // لدفع النص لليسار
                    }
                }
                // زر الحذف
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete))
                        Spacer(Modifier.weight(1f)) // لدفع النص لليسار
                    }
                }
            }
        },
        confirmButton = {
            // زر واحد فقط للإغلاق
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        dismissButton = null // لا نحتاج زر إلغاء إضافي
    )
}


@Composable
private fun TooltipChip(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = CircleShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            textAlign = TextAlign.Center
        )
    }
}