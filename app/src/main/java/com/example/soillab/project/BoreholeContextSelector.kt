package com.example.soillab.project

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.* 
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.soillab.R
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.util.fetchPreciseLocationWithProgress
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.model.LatLng // 🟢 لدعم الإحداثيات
import kotlinx.coroutines.launch

/**
 * نافذة منبثقة (Bottom Sheet) شاملة لاختيار أو إنشاء الجسات والمشاريع.
 * تستخدم لربط الاختبارات بالجسات.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeContextSelector(
    viewModel: ProjectViewModel,
    sheetState: SheetState,
    initialLocation: LatLng? = null, // 🟢 لدعم الإحداثيات الأولية (من الخريطة)
    onDismiss: () -> Unit,
    onBoreholeSelected: (Project, Borehole) -> Unit,
    onBoreholeCreated: (Borehole) -> Unit
) {
    // نحصل على الحالة الكاملة من الـ ViewModel
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    // إذا تم تمرير إحداثيات (من الضغط المطول على الخريطة)، نفتح تبويب "إنشاء جديد" تلقائياً
    var selectedTabIndex by remember { mutableIntStateOf(if (initialLocation != null) 1 else 0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.ime) // التعامل الذكي مع لوحة المفاتيح
        ) {
            Text(
                text = stringResource(R.string.borehole_link_optional_desc), // "Select or Create Context"
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // تبويبات الاختيار (Existing / New)
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text(stringResource(R.string.context_select_existing)) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text(stringResource(R.string.context_create_new)) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTabIndex == 0) {
                // 🟢 التبويب الأول: اختيار من الموجود
                ExistingBoreholeSelector(
                    uiState = uiState,
                    onBoreholeSelected = onBoreholeSelected
                )
            } else {
                // 🟢 التبويب الثاني: إنشاء جديد
                AddProjectAndBoreholeDialogContent(
                    initialLat = initialLocation?.latitude?.toString() ?: "",
                    initialLon = initialLocation?.longitude?.toString() ?: "",
                    onConfirm = { projName, client, projLoc, bhName, bhDepth, lat, lon ->
                        scope.launch {
                            // استدعاء الدالة الذكية في ViewModel
                            val newBorehole = viewModel.createProjectAndOrBorehole(
                                existingProjectId = null,
                                newProjectName = projName,
                                newProjectClient = client,
                                newProjectLocation = projLoc,
                                newProjectLat = lat,
                                newProjectLon = lon,
                                boreholeName = bhName,
                                boreholeDepth = bhDepth
                            )
                            onBoreholeCreated(newBorehole)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(50.dp)) // مسافة أمان سفلية
        }
    }
}

// --- 🟢 المكون الفرعي: ExistingBoreholeSelector ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExistingBoreholeSelector(
    uiState: DashboardUiState,
    onBoreholeSelected: (Project, Borehole) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val projects = uiState.projects
    val boreholes = uiState.boreholes

    var selectedProject by remember { mutableStateOf<Project?>(null) }
    var expanded by remember { mutableStateOf(false) }

    Column {
        // 1. فلتر المشروع (Dropdown)
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedProject?.projectName ?: stringResource(R.string.all_projects), // "All Projects"
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                label = { Text(stringResource(R.string.filter_by_project)) },
                colors = OutlinedTextFieldDefaults.colors()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.all_projects)) },
                    onClick = { selectedProject = null; expanded = false }
                )
                projects.forEach { project ->
                    DropdownMenuItem(
                        text = { Text(project.projectName) },
                        onClick = { selectedProject = project; expanded = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. البحث (Search)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.search_borehole_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3. القائمة المفلترة (Filtered List)
        val filteredItems = remember(boreholes, projects, selectedProject, searchQuery) {
            boreholes.mapNotNull { bh ->
                val proj = projects.find { it.id == bh.projectId } 
                if (proj != null) proj to bh else null
            }.filter { (proj, bh) ->
                (selectedProject == null || proj.id == selectedProject?.id) && 
                        (bh.boreholeName.contains(searchQuery, ignoreCase = true) || proj.projectName.contains(searchQuery, ignoreCase = true))
            }
        }

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.no_boreholes_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 400.dp)
            ) {
                items(filteredItems) { (proj, bh) ->
                    Card(
                        onClick = { onBoreholeSelected(proj, bh) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = bh.boreholeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${proj.projectName} • Depth: ${bh.depth}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.ArrowForwardIos, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// --- 🟢 المكون الفرعي: AddProjectAndBoreholeDialogContent (نموذج مدمج) ---
@Composable
fun AddProjectAndBoreholeDialogContent(
    initialLat: String = "",
    initialLon: String = "",
    onConfirm: (projName: String, client: String, projLoc: String, bhName: String, bhDepth: String, lat: String, lon: String) -> Unit
) {
    var projName by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var projLoc by remember { mutableStateOf("") }
    var bhName by remember { mutableStateOf("") }
    var bhDepth by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf(initialLat) }
    var lon by remember { mutableStateOf(initialLon) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFetchingLocation by remember { mutableStateOf(false) }
    var locationAccuracy by remember { mutableFloatStateOf(0f) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || 
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            
            isFetchingLocation = true
            scope.launch {
                val tokenSource = CancellationTokenSource()
                val result = fetchPreciseLocationWithProgress(
                    fusedLocationClient, 
                    tokenSource,
                    onProgress = { _, acc -> locationAccuracy = acc }
                )
                if (result != null) {
                    lat = result.first.toString()
                    lon = result.second.toString()
                    Toast.makeText(context, "Location updated (Acc: ${String.format("%.1fm", result.third)})", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to get location", Toast.LENGTH_SHORT).show()
                }
                isFetchingLocation = false
            }
        } else {
            Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New Project Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = projName, onValueChange = { projName = it },
            label = { Text(stringResource(R.string.project_name)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        OutlinedTextField(
            value = client, onValueChange = { client = it },
            label = { Text(stringResource(R.string.client_name)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        OutlinedTextField(
            value = projLoc, onValueChange = { projLoc = it },
            label = { Text(stringResource(R.string.location)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Text("Borehole Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = bhName, onValueChange = { bhName = it },
            label = { Text(stringResource(R.string.borehole_name_label)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bhDepth, onValueChange = { bhDepth = it },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = lat, onValueChange = { lat = it },
                label = { Text("Lat") }, modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = lon, onValueChange = { lon = it },
                label = { Text("Lon") }, modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            IconButton(
                onClick = {
                     if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                         isFetchingLocation = true
                         scope.launch {
                             val tokenSource = CancellationTokenSource()
                             val result = fetchPreciseLocationWithProgress(
                                 fusedLocationClient,
                                 tokenSource,
                                 onProgress = { _, acc -> locationAccuracy = acc }
                             )
                             if (result != null) {
                                 lat = result.first.toString()
                                 lon = result.second.toString()
                                 Toast.makeText(context, "Location updated (Acc: ${String.format("%.1fm", result.third)})", Toast.LENGTH_SHORT).show()
                             } else {
                                 Toast.makeText(context, "Failed to get location", Toast.LENGTH_SHORT).show()
                             }
                             isFetchingLocation = false
                         }
                     } else {
                         permissionLauncher.launch(arrayOf(
                             Manifest.permission.ACCESS_FINE_LOCATION,
                             Manifest.permission.ACCESS_COARSE_LOCATION
                         ))
                     }
                },
                modifier = Modifier.padding(top = 8.dp),
                enabled = !isFetchingLocation
            ) {
                 if (isFetchingLocation) {
                     CircularProgressIndicator(modifier = Modifier.size(24.dp))
                 } else {
                     Icon(Icons.Outlined.MyLocation, contentDescription = "Get Location", tint = MaterialTheme.colorScheme.primary)
                 }
            }
        }
        if (isFetchingLocation && locationAccuracy > 0) {
            Text("Updating location... Accuracy: ${String.format("%.1f", locationAccuracy)}m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = { onConfirm(projName, client, projLoc, bhName, bhDepth, lat, lon) },
            modifier = Modifier.fillMaxWidth(),
            enabled = projName.isNotBlank() && bhName.isNotBlank() && !isFetchingLocation
        ) {
            Text(stringResource(R.string.save_and_apply))
        }
    }
}