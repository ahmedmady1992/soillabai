package com.example.soillab.project

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewModelScope // 🟢 (إضافة)
import com.example.soillab.AppScreen
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.util.GpsUiState
import com.example.soillab.util.fetchPreciseLocationWithProgress
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
// 🟢 (تصحيح) استيراد الدالة المساعدة الجديدة
import kotlinx.coroutines.launch // 🟢 (إضافة)

/**
 * النافذة المنبثقة (Bottom Sheet) لاختيار سياق الجسّة
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeContextSelector(
    viewModel: ProjectViewModel,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onBoreholeSelected: (Project, Borehole) -> Unit,
    onBoreholeCreated: (Borehole) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.context_select_existing),
        stringResource(R.string.context_create_new)
    )

    // --- منطق جلب الموقع (GPS) ---
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val coroutineScope = rememberCoroutineScope()
    var gpsUiState by remember { mutableStateOf(GpsUiState()) }
    // 🟢 (جديد) CancellationTokenSource لإدارة طلبات GPS
    var cancellationTokenSource by remember { mutableStateOf<CancellationTokenSource?>(null) }


    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            coroutineScope.launch {
                // 🟢 (إصلاح) تمرير المعاملات الصحيحة
                cancellationTokenSource = CancellationTokenSource()
                fetchPreciseLocationWithProgress(
                    fusedLocationClient = fusedLocationClient,
                    cancellationTokenSource = cancellationTokenSource!!,
                    onProgress = { progress, accuracy ->
                        gpsUiState = GpsUiState(
                            status = GpsUiState.Status.PROGRESS,
                            progress = progress,
                            accuracy = accuracy,
                            isFetching = true
                        )
                    }
                )?.let { (lat, lon, acc) ->
                    gpsUiState = GpsUiState(
                        status = GpsUiState.Status.COMPLETE,
                        accuracy = acc,
                        latitude = lat,
                        longitude = lon,
                        isFetching = false
                    )
                }
            }
        } else {
            gpsUiState = GpsUiState(status = GpsUiState.Status.DENIED)
        }
    }

    val fetchLocation: () -> Unit = {
        // 🟢 (إصلاح) إلغاء الطلب السابق إذا كان موجوداً
        cancellationTokenSource?.cancel()
        cancellationTokenSource = CancellationTokenSource()
        gpsUiState = GpsUiState(status = GpsUiState.Status.FETCHING, isFetching = true)

        if (ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION // 🟢 (تعديل) طلب دقة عالية
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            coroutineScope.launch {
                // 🟢 (إصلاح) تمرير المعاملات الصحيحة
                fetchPreciseLocationWithProgress(
                    fusedLocationClient = fusedLocationClient,
                    cancellationTokenSource = cancellationTokenSource!!,
                    onProgress = { progress, accuracy ->
                        gpsUiState = GpsUiState(
                            status = GpsUiState.Status.PROGRESS,
                            progress = progress,
                            accuracy = accuracy,
                            isFetching = true
                        )
                    }
                )?.let { (lat, lon, acc) ->
                    gpsUiState = GpsUiState(
                        status = GpsUiState.Status.COMPLETE,
                        accuracy = acc,
                        latitude = lat,
                        longitude = lon,
                        isFetching = false
                    )
                } ?: run {
                    // (إذا رجعت null بسبب الإلغاء أو الخطأ)
                    if (gpsUiState.status == GpsUiState.Status.FETCHING || gpsUiState.status == GpsUiState.Status.PROGRESS) {
                        gpsUiState = GpsUiState(status = GpsUiState.Status.IDLE)
                    }
                }
            }
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) // 🟢 (تعديل) طلب دقة عالية
        }
    }
    // --- نهاية منطق الموقع ---

    // --- (جديد) تحديث حالة العرض للنص
    val locationStatusText = when (gpsUiState.status) {
        GpsUiState.Status.FETCHING -> stringResource(R.string.gps_fetching_location)
        GpsUiState.Status.PROGRESS -> stringResource(
            R.string.gps_fetching_progress,
            gpsUiState.progress,
            gpsUiState.accuracy
            // 🟢 (إصلاح) تم حذف المعامل الثالث الخاطئ
        )
        GpsUiState.Status.COMPLETE -> stringResource(
            R.string.gps_fetch_complete,
            gpsUiState.accuracy
        )
        GpsUiState.Status.DENIED -> stringResource(R.string.gps_permission_denied)
        else -> stringResource(R.string.get_gps_location)
    }


    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(bottom = 32.dp)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                        icon = {
                            Icon(
                                if (index == 0) Icons.Default.ListAlt else Icons.Default.CreateNewFolder,
                                contentDescription = title
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- محتوى التبويبات ---
            when (selectedTab) {
                // 1. تبويب "اختيار جسّة حالية"
                0 -> SelectExistingBorehole(
                    // 🟢 (إصلاح) استخدام visibleProjects بدلاً من projects
                    projects = uiState.visibleProjects,
                    onBoreholeSelected = { project, borehole ->
                        onBoreholeSelected(project, borehole)
                        onDismiss()
                    }
                )
                // 2. تبويب "إنشاء جسّة جديدة"
                1 -> CreateNewBorehole(
                    // 🟢 (إصلاح) استخدام visibleProjects بدلاً من projects
                    projects = uiState.visibleProjects,
                    // 🟢 (تعديل) تمرير الحالة المحدثة
                    gpsStatus = locationStatusText,
                    initialLatitude = gpsUiState.latitude?.let { String.format(Locale.US, "%.7f", it) } ?: "",
                    initialLongitude = gpsUiState.longitude?.let { String.format(Locale.US, "%.7f", it) } ?: "",
                    isFetchingLocation = gpsUiState.isFetching,
                    onGetLocation = fetchLocation,
                    onCreate = { projId, projName, projClient, projLoc, bhName, bhDepth, lat, lon ->
                        viewModel.viewModelScope.launch {
                            val newBorehole = viewModel.createProjectAndOrBorehole(
                                projId,
                                projName,
                                projClient,
                                projLoc, // 🟢 تمرير الموقع النصي
                                lat.toDoubleOrNull(), // 🟢 تمرير الإحداثيات
                                lon.toDoubleOrNull(), // 🟢 تمرير الإحداثيات
                                bhName,
                                bhDepth
                            )
                            onBoreholeCreated(newBorehole)
                            onDismiss()
                        }
                    }
                )
            }
        }
    }
}

/**
 * تبويب "اختيار جسّة حالية"
 */
@Composable
fun SelectExistingBorehole(
    projects: List<ProjectItemUiState>,
    onBoreholeSelected: (Project, Borehole) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 🟢 (إصلاح) استخدام `projects`
        if (projects.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_projects_found_context),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // 🟢 (إصلاح) استخدام `projects`
        projects.forEach { projectItem ->
            item {
                Text(
                    projectItem.project.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Divider(modifier = Modifier.padding(bottom = 8.dp))
            }
            if (projectItem.boreholes.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.no_boreholes_in_project),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )
                }
            } else {
                items(projectItem.boreholes, key = { it.id }) { borehole ->
                    BoreholeSelectItem(
                        borehole = borehole,
                        onClick = { onBoreholeSelected(projectItem.project, borehole) }
                    )
                }
            }
        }
    }
}

/**
 * عنصر جسّة واحد قابل للاختيار
 */
@Composable
fun BoreholeSelectItem(
    borehole: Borehole,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.PinDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(borehole.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/**
 * تبويب "إنشاء جسّة جديدة"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateNewBorehole(
    projects: List<ProjectItemUiState>,
    // 🟢 (تعديل) استقبال المعاملات الجديدة
    gpsStatus: String,
    initialLatitude: String,
    initialLongitude: String,
    isFetchingLocation: Boolean,
    onGetLocation: () -> Unit,
    // 🟢 (تعديل) إرجاع المعاملات الجديدة
    onCreate: (projectId: String?, projName: String?, projClient: String?, projLoc: String?, bhName: String, bhDepth: String, lat: String, lon: String) -> Unit
) {
    var selectedProject by remember { mutableStateOf<Project?>(null) }

    // نافذة منبثقة لإنشاء مشروع جديد بالكامل
    var showAddProjectAndBoreholeDialog by remember { mutableStateOf(false) }
    if (showAddProjectAndBoreholeDialog) {
        AddProjectAndBoreholeDialog(
            // 🟢 (تعديل) تمرير المعاملات الصحيحة
            gpsStatus = gpsStatus,
            initialLatitude = initialLatitude,
            initialLongitude = initialLongitude,
            isFetchingLocation = isFetchingLocation,
            onGetLocation = onGetLocation,
            onDismiss = { showAddProjectAndBoreholeDialog = false },
            onConfirm = { projName, client, projLoc, bhName, bhDepth, lat, lon ->
                onCreate(null, projName, client, projLoc, bhName, bhDepth, lat, lon)
                showAddProjectAndBoreholeDialog = false
            }
        )
    }

    // نافذة منبثقة لإضافة جسّة لمشروع حالي
    var showAddBoreholeDialog by remember { mutableStateOf(false) }
    if (showAddBoreholeDialog) {
        AddBoreholeDialog(
            onDismiss = { showAddBoreholeDialog = false },
            onConfirm = { name, depth ->
                // 🟢 (تعديل) إرسال nulls للإحداثيات لأن هذا الحوار لا يدعمها
                onCreate(selectedProject?.id, null, null, null, name, depth, "", "")
                showAddBoreholeDialog = false
            }
        )
    }

    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. زر إنشاء مشروع + جسّة جديدة (مع GPS)
        Button(
            onClick = {
                onGetLocation() // جلب الموقع أولاً
                showAddProjectAndBoreholeDialog = true // فتح النافذة المدمجة
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.context_create_project_and_borehole))
        }

        Divider(modifier = Modifier.padding(vertical = 8.dp))

        // 2. اختيار مشروع حالي لإضافة الجسّة إليه
        var projectMenuExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = projectMenuExpanded,
            onExpandedChange = { projectMenuExpanded = !projectMenuExpanded }
        ) {
            OutlinedTextField(
                value = selectedProject?.name ?: stringResource(R.string.context_select_project_prompt),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.context_select_existing_project)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )
            ExposedDropdownMenu(
                expanded = projectMenuExpanded,
                onDismissRequest = { projectMenuExpanded = false }
            ) {
                // 🟢 (إصلاح) استخدام `projects`
                projects.forEach { projectItem ->
                    DropdownMenuItem(
                        text = { Text(projectItem.project.name) },
                        onClick = {
                            selectedProject = projectItem.project
                            projectMenuExpanded = false
                            showAddBoreholeDialog = true
                        }
                    )
                }
            }
        }
    }
}