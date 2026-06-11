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
    initialLocation: LatLng? = null,
    onDismiss: () -> Unit,
    onBoreholeSelected: (Project, Borehole) -> Unit,
    onBoreholeCreated: (Borehole) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedTabIndex by remember { mutableIntStateOf(if (initialLocation != null) 1 else 0) }
    var isProcessing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = if (isProcessing) ({}) else onDismiss, // Prevent dismissal during processing
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.ime)
        ) {
            Text(
                text = stringResource(R.string.borehole_link_optional_desc),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { if (!isProcessing) selectedTabIndex = 0 },
                    text = { Text(stringResource(R.string.context_select_existing)) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { if (!isProcessing) selectedTabIndex = 1 },
                    text = { Text(stringResource(R.string.context_create_new)) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTabIndex == 0) {
                ExistingBoreholeSelector(
                    uiState = uiState,
                    onBoreholeSelected = { project, borehole ->
                        onBoreholeSelected(project, borehole)
                    }
                )
            } else {
                AddProjectAndBoreholeDialogContent(
                    initialLat = initialLocation?.latitude?.toString() ?: "",
                    initialLon = initialLocation?.longitude?.toString() ?: "",
                    onConfirm = { projName, client, projLoc, bhName, bhDepth, lat, lon ->
                        scope.launch {
                            isProcessing = true
                            try {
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
                                Toast.makeText(context, context.getString(R.string.success_report_saved), Toast.LENGTH_SHORT).show()
                                onBoreholeCreated(newBorehole)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            } finally {
                                isProcessing = false
                            }
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(50.dp))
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
                        text = { 
                            Column {
                                Text(project.projectName, fontWeight = FontWeight.Bold)
                                val subtext = buildString {
                                    project.clientName?.let { if(it.isNotEmpty()) append(it) }
                                    project.location?.let { if(it.isNotEmpty()) { if(isNotEmpty()) append(" • "); append(it) } }
                                }
                                if (subtext.isNotEmpty()) {
                                    Text(subtext, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        },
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
            boreholes.filter { bh ->
                // Filter by selected project ID
                val matchesProject = selectedProject == null || bh.projectId == selectedProject?.id
                
                // Filter by search query (match borehole name OR project name)
                val projName = projects.find { it.id == bh.projectId }?.projectName ?: ""
                val matchesSearch = bh.boreholeName.contains(searchQuery, ignoreCase = true) || 
                                   projName.contains(searchQuery, ignoreCase = true)
                
                matchesProject && matchesSearch
            }.map { bh ->
                // Pair with project (or fallback if project list is somehow missing it)
                val proj = projects.find { it.id == bh.projectId } ?: Project(
                    id = bh.projectId,
                    projectName = "Unknown Project",
                    clientName = null,
                    location = null
                )
                proj to bh
            }
        }

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (selectedProject != null || searchQuery.isNotEmpty()) 
                        "No matching boreholes found in this selection." 
                    else stringResource(R.string.no_boreholes_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                                val projectDetails = buildString {
                                    append(proj.projectName)
                                    proj.location?.let { if(it.isNotEmpty()) append(" • $it") }
                                    if (bh.depth != null) append(" • Depth: ${bh.depth}m")
                                }
                                Text(
                                    text = projectDetails,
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

    var isProcessing by remember { mutableStateOf(false) }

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
        Text(stringResource(R.string.add_new_project), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = projName, onValueChange = { projName = it },
            label = { Text(stringResource(R.string.project_name)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            enabled = !isProcessing
        )
        OutlinedTextField(
            value = client, onValueChange = { client = it },
            label = { Text(stringResource(R.string.client_name)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            enabled = !isProcessing
        )
        OutlinedTextField(
            value = projLoc, onValueChange = { projLoc = it },
            label = { Text(stringResource(R.string.location)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            enabled = !isProcessing
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Text(stringResource(R.string.borehole_details_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = bhName, onValueChange = { bhName = it },
            label = { Text(stringResource(R.string.borehole_name_label)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            enabled = !isProcessing
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bhDepth, onValueChange = { bhDepth = it },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                enabled = !isProcessing
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = lat, onValueChange = { lat = it },
                label = { Text("Lat") }, modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isProcessing
            )
            OutlinedTextField(
                value = lon, onValueChange = { lon = it },
                label = { Text("Lon") }, modifier = Modifier.weight(1f), singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = !isProcessing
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
                enabled = !isFetchingLocation && !isProcessing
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
            onClick = { 
                scope.launch {
                    isProcessing = true
                    try {
                        onConfirm(projName, client, projLoc, bhName, bhDepth, lat, lon)
                    } finally {
                        // isProcessing will be handled by the parent or callback
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = MaterialTheme.shapes.medium,
            enabled = projName.isNotBlank() && bhName.isNotBlank() && !isFetchingLocation && !isProcessing
        ) {
            if (isProcessing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.save))
            } else {
                Text(stringResource(R.string.save_and_apply), fontWeight = FontWeight.Bold)
            }
        }
    }
}
