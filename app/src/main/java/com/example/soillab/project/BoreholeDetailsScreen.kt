package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Iso
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.AppScreen
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.reports.* // 🟢 (جديد) استيراد جميع بطاقات التقارير
import com.example.soillab.ui.DrawingMode // 🟢 (إضافة) استيراد التعداد
import com.example.soillab.ui.MapSection
import com.example.soillab.ui.SectionTitle
import com.example.soillab.ui.TestGridComponent
import com.google.android.gms.maps.model.* // 🟢 (إضافة) استيراد نوع الخريطة
// 🟢 (جديد) استيراد المنطقة المسماة
import com.example.soillab.project.NamedArea
import com.google.maps.android.compose.MapType
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 🟢 (معدلة بالكامل)
 * شاشة عرض تفاصيل الجسّة (Borehole) كلوحة بيانات.
 * تعرض الخريطة، وفلاتر، وقائمة بالتقارير المنجزة.
 * تحتوي على زر عائم (FAB) لفتح نافذة سفلية لإضافة اختبارات جديدة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeDetailsScreen(
    viewModel: BoreholeViewModel,
    boreholeId: String,
    onNavigateToTest: (AppScreen, Any?) -> Unit, // (Any? = args)
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val borehole = uiState.borehole
    // 🟢 (جديد) حالة لتتبع ما إذا كانت الخريطة ملموسة
    var isMapTouched by remember { mutableStateOf(false) }

    // --- حالات النافذة السفلية (BottomSheet) ---
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }

    // 1. تحميل بيانات الجسّة والتقارير عند الدخول
    LaunchedEffect(boreholeId) {
        viewModel.loadBoreholeDetails(boreholeId)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showBottomSheet = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_borehole), tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding), // 🟢 استخدام الحشو من Scaffold
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = !isMapTouched // 🟢 (جديد) تعطيل التمرير
        ) {
            // 1. عرض معلومات الجسّة الأساسية
            item {
                if (borehole != null) {
                    BoreholeInfoCard(borehole = borehole)
                } else if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }

            // 2. عرض الخريطة (فقط لهذه الجسّة)
            item {
                MapSection(
                    boreholes = listOfNotNull(borehole), // تمرير قائمة بالجسّة الحالية فقط
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    onBoreholeClick = {}, // لا حاجة للنقر هنا
                    hasLocationPermission = false, // (يمكن تحسينها لاحقاً)
                    mapType = MapType.NORMAL,
                    // --- 🟢 (إصلاح) إضافة المعاملات المفقودة بقيم افتراضية ---
                    showHeatmap = false,
                    drawingMode = DrawingMode.NONE,
                    drawnPoints = emptyList(),
                    onMapClick = {},
                    totalDistance = 0.0,
                    area = 0.0,
                    namedAreas = emptyList(),
                    onMapTouch = { isMapTouched = it },
                    isMapStyleDark = false,
                    onAreaClick = {}, // 🟢 إضافة: قيمة افتراضية
                    onAreaLongClick = {}, // 🟢 إضافة: قيمة افتراضية
                    is3dMode = false, // 🟢 إضافة: قيمة افتراضية
                    kmlUri = null // 🟢 إضافة: قيمة افتراضية
                    // 🟢 (جديد) تمرير الحالة

                    // --- نهاية الإصلاح ---
                )
            }

            // 3. عرض فلاتر البحث والفرز
            item {
                BoreholeSearchAndFilterControls(
                    searchTerm = uiState.searchTerm,
                    onSearchTermChange = viewModel::onSearchTermChange,
                    filterType = uiState.filterType,
                    onFilterChange = viewModel::onFilterChange,
                    sortState = uiState.sortState,
                    onSortChange = viewModel::onSortChange
                )
            }

            // 4. عرض قائمة التقارير المنجزة
            item {
                SectionTitle(title = stringResource(R.string.completed_tests))
                Divider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // --- (جديد) عرض جميع بطاقات التقارير ---

            items(items = uiState.atterbergReports, key = { "att_${it.id}" }) { report ->
                AtterbergReportCard(report = report.summary, onLoad = { onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, report.id) }, onDelete = { viewModel.deleteAtterbergReport(report.id) })
            }
            items(items = uiState.cbrReports, key = { "cbr_${it.id}" }) { report ->
                CBRReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.CBR_TEST, report.id) }, onDelete = { viewModel.deleteCBRReport(report.id) })
            }
            items(items = uiState.resilientModulusReports, key = { "mr_${it.id}" }) { report ->
                ResilientModulusReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.RESILIENT_MODULUS, report.id) }, onDelete = { viewModel.deleteResilientModulusReport(report.id) })
            }
            items(items = uiState.sieveReports, key = { "sieve_${it.id}" }) { report ->
                SieveReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.SIEVE_ANALYSIS, report.id) }, onDelete = { viewModel.deleteSieveAnalysisReport(report.id) })
            }
            items(items = uiState.proctorReports, key = { "proctor_${it.id}" }) { report ->
                ProctorReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.PROCTOR_TEST, report.id) }, onDelete = { viewModel.deleteProctorReport(report.id) })
            }
            items(items = uiState.gsReports, key = { "gs_${it.id}" }) { report ->
                SpecificGravityReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, report.id) }, onDelete = { viewModel.deleteSpecificGravityReport(report.id) })
            }
            items(items = uiState.sandConeReports, key = { "sandcone_${it.id}" }) { report ->
                SandConeReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.FIELD_DENSITY, report.id) }, onDelete = { viewModel.deleteSandConeReport(report.id) })
            }
            items(items = uiState.laAbrasionReports, key = { "la_${it.id}" }) { report ->
                LAAbrasionReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.LA_ABRASION_TEST, report.id) }, onDelete = { viewModel.deleteLAAbrasionReport(report.id) })
            }
            items(items = uiState.particleShapeReports, key = { "shape_${it.id}" }) { report ->
                ParticleShapeReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, report.id) }, onDelete = { viewModel.deleteParticleShapeReport(report.id) })
            }
            items(items = uiState.soundnessReports, key = { "soundness_${it.id}" }) { report ->
                SoundnessReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.SOUNDNESS_TEST, report.id) }, onDelete = { viewModel.deleteSoundnessReport(report.id) })
            }
            items(items = uiState.clayLumpsReports, key = { "clay_${it.id}" }) { report ->
                ClayLumpsReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.CLAY_LUMPS_TEST, report.id) }, onDelete = { viewModel.deleteClayLumpsReport(report.id) })
            }
            items(items = uiState.sandEquivalentReports, key = { "sandeq_${it.id}" }) { report ->
                SandEquivalentReportCard(report = report, onLoad = { onNavigateToTest(AppScreen.SAND_EQUIVALENT_TEST, report.id) }, onDelete = { viewModel.deleteSandEquivalentReport(report.id) })
            }

            // --- رسالة عند عدم وجود تقارير ---
            if (uiState.isLoading) {
                item { CircularProgressIndicator() }
            } else if (
                uiState.atterbergReports.isEmpty() && uiState.cbrReports.isEmpty() && uiState.sieveReports.isEmpty() &&
                uiState.proctorReports.isEmpty() && uiState.gsReports.isEmpty() && uiState.sandConeReports.isEmpty() &&
                uiState.laAbrasionReports.isEmpty() && uiState.particleShapeReports.isEmpty() &&
                uiState.soundnessReports.isEmpty() && uiState.clayLumpsReports.isEmpty() && uiState.sandEquivalentReports.isEmpty() &&
                uiState.resilientModulusReports.isEmpty()
            ) {
                item {
                    Text(
                        text = stringResource(R.string.borehole_hub_info), // "اختر اختباراً لإضافته..."
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    // --- النافذة السفلية (Bottom Sheet) لإضافة اختبار جديد ---
    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SectionTitle(title = stringResource(R.string.dashboard_quick_services_title))
                Text(
                    text = stringResource(R.string.borehole_hub_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                // 🟢 (تصحيح) حساب الارتفاع الصحيح لـ 13 اختباراً
                // (5 صفوف * 100 ارتفاع) + (4 فواصل * 12) = 548
                Box(modifier = Modifier.height(548.dp)) {
                    TestGridComponent(
                        onNavigate = { screen, args ->
                            scope.launch { sheetState.hide() }.invokeOnCompletion {
                                if (!sheetState.isVisible) {
                                    showBottomSheet = false
                                }
                            }
                            // تمرير boreholeId كـ args
                            onNavigateToTest(screen, args ?: boreholeId)
                        },
                        isEnabled = true
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

/**
 * 🟢 (جديد) بطاقة معلومات الجسّة في أعلى الشاشة.
 */
@Composable
fun BoreholeInfoCard(borehole: Borehole) {
    Column {
        Text(
            text = borehole.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${stringResource(R.string.depth_label)}: ${borehole.depth} m | ${stringResource(R.string.location_label)}: ${borehole.latitude?.format(5)}, ${borehole.longitude?.format(5)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// دالة مساعدة لتنسيق خطوط الطول والعرض
private fun Double.format(digits: Int) = "%.${digits}f".format(Locale.US, this)


/**
 * 🟢 (جديد) نسخة من فلاتر البحث مخصصة لهذه الشاشة.
 * (منسوخة من ReportsHubScreen.kt ومعدلة لاستخدام BoreholeViewModel)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoreholeSearchAndFilterControls(
    searchTerm: String,
    onSearchTermChange: (String) -> Unit,
    filterType: BoreholeFilterType,
    onFilterChange: (BoreholeFilterType) -> Unit,
    sortState: BoreholeSortState,
    onSortChange: (BoreholeSortState) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = searchTerm,
            onValueChange = onSearchTermChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(selected = filterType == BoreholeFilterType.ALL, onClick = { onFilterChange(BoreholeFilterType.ALL) }, shape = MaterialTheme.shapes.small) { Text(stringResource(R.string.all)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.ATTERBERG, onClick = { onFilterChange(BoreholeFilterType.ATTERBERG) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.CBR, onClick = { onFilterChange(BoreholeFilterType.CBR) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.SIEVE, onClick = { onFilterChange(BoreholeFilterType.SIEVE) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Grain, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.PROCTOR, onClick = { onFilterChange(BoreholeFilterType.PROCTOR) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.LineWeight, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.GS, onClick = { onFilterChange(BoreholeFilterType.GS) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Iso, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.FIELD_DENSITY, onClick = { onFilterChange(BoreholeFilterType.FIELD_DENSITY) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Grass, contentDescription = null, modifier = Modifier.size(18.dp)) }
                SegmentedButton(selected = filterType == BoreholeFilterType.AGG_QUALITY, onClick = { onFilterChange(BoreholeFilterType.AGG_QUALITY) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Diamond, contentDescription = null, modifier = Modifier.size(18.dp)) }
            }

            Box {
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(Icons.Default.Sort, stringResource(R.string.sort_options), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.date_newest_first)) }, onClick = { onSortChange(BoreholeSortState(BoreholeSortOption.DATE, BoreholeSortDirection.DESC)); sortMenuExpanded = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.date_oldest_first)) }, onClick = { onSortChange(BoreholeSortState(BoreholeSortOption.DATE, BoreholeSortDirection.ASC)); sortMenuExpanded = false })
                }
            }
        }
    }
}