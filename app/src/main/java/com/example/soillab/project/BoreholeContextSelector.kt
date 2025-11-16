package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.ui.components.NeuralInput
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()

    // Tab state: 0 = Select Existing, 1 = Create New
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Link Sample to Borehole",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Select Existing") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("Create New") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTabIndex == 0) {
                ExistingBoreholeSelector(
                    uiState = uiState,
                    onBoreholeSelected = onBoreholeSelected
                )
            } else {
                CreateNewBoreholeForm(
                    uiState = uiState,
                    onCreate = { projName, client, loc, bhName, bhDepth, existProjId ->
                        scope.launch {
                            val newBorehole = viewModel.createProjectAndOrBorehole(
                                existingProjectId = existProjId,
                                newProjectName = projName,
                                newProjectClient = client,
                                newProjectLocation = loc,
                                newProjectLat = null,
                                newProjectLon = null,
                                boreholeName = bhName,
                                boreholeDepth = bhDepth
                            )
                            onBoreholeCreated(newBorehole)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExistingBoreholeSelector(
    uiState: DashboardUiState, // تم التحديث لاستخدام DashboardUiState بدلاً من ProjectListUiState
    onBoreholeSelected: (Project, Borehole) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    // تصفية المشاريع والجسات من الحالة
    val projects = uiState.projects
    var selectedProject by remember { mutableStateOf<Project?>(null) }
    var expanded by remember { mutableStateOf(false) }

    Column {
        // Project Filter
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedProject?.name ?: "All Projects",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                label = { Text("Filter by Project") }
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("All Projects") },
                    onClick = { selectedProject = null; expanded = false }
                )
                projects.forEach { project ->
                    DropdownMenuItem(
                        text = { Text(project.name) },
                        onClick = { selectedProject = project; expanded = false }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search Borehole or Project...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // List Logic
        // ربط الجسات بمشاريعها للعرض
        val items = uiState.boreholes.mapNotNull { bh ->
            val proj = projects.find { it.id == bh.projectId }
            if (proj != null) proj to bh else null
        }.filter { (proj, bh) ->
            (selectedProject == null || proj.id == selectedProject?.id) &&
                    (bh.name.contains(searchQuery, ignoreCase = true) || proj.name.contains(searchQuery, ignoreCase = true))
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            items(items) { (proj, bh) ->
                Card(
                    onClick = { onBoreholeSelected(proj, bh) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                        Text(text = bh.name, fontWeight = FontWeight.Bold)
                        Text(text = proj.name, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateNewBoreholeForm(
    uiState: DashboardUiState, // تم التحديث لاستخدام DashboardUiState
    onCreate: (String?, String?, String?, String, String, String?) -> Unit
) {
    var isNewProject by remember { mutableStateOf(false) }
    var existingProject by remember { mutableStateOf<Project?>(null) }
    var expanded by remember { mutableStateOf(false) }

    // New Project Fields
    var projName by remember { mutableStateOf("") }
    var projClient by remember { mutableStateOf("") }
    var projLocation by remember { mutableStateOf("") }

    // Borehole Fields
    var bhName by remember { mutableStateOf("") }
    var bhDepth by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Project Selection Toggle
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Project:", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(
                selected = !isNewProject,
                onClick = { isNewProject = false },
                label = { Text("Existing") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            FilterChip(
                selected = isNewProject,
                onClick = { isNewProject = true },
                label = { Text("New Project") },
                leadingIcon = { Icon(Icons.Default.Add, null) }
            )
        }

        if (isNewProject) {
            NeuralInput(value = projName, onValueChange = { projName = it }, label = "Project Name")
            NeuralInput(value = projClient, onValueChange = { projClient = it }, label = "Client")
            NeuralInput(value = projLocation, onValueChange = { projLocation = it }, label = "Location")
        } else {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = existingProject?.name ?: "Select Project",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    uiState.projects.forEach { project ->
                        DropdownMenuItem(
                            text = { Text(project.name) },
                            onClick = { existingProject = project; expanded = false }
                        )
                    }
                }
            }
        }

        Divider()
        Text("Borehole Details", fontWeight = FontWeight.Bold)
        NeuralInput(value = bhName, onValueChange = { bhName = it }, label = "Borehole Name (e.g., BH-01)")
        NeuralInput(value = bhDepth, onValueChange = { bhDepth = it }, label = "Depth (m)")

        Button(
            onClick = {
                onCreate(
                    if (isNewProject) projName else null,
                    if (isNewProject) projClient else null,
                    if (isNewProject) projLocation else null,
                    bhName,
                    bhDepth,
                    if (isNewProject) null else existingProject?.id
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = bhName.isNotBlank() && (isNewProject || existingProject != null)
        ) {
            Text("Create & Link")
        }
    }
}