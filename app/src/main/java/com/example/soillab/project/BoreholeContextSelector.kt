package com.example.soillab.project

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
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
    // نحصل على الحالة الكاملة من الـ ViewModel
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0: Existing, 1: New

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.ime) // التعامل مع لوحة المفاتيح
        ) {
            Text(
                text = stringResource(R.string.borehole_link_optional_desc),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // تبويبات الاختيار
            TabRow(selectedTabIndex = selectedTabIndex) {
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
                // 🟢 استدعاء المكون (الذي أصبح معرفاً بالأسفل)
                ExistingBoreholeSelector(
                    uiState = uiState,
                    onBoreholeSelected = onBoreholeSelected
                )
            } else {
                // 🟢 استدعاء مكون الإنشاء
                AddProjectAndBoreholeDialogContent(
                    onConfirm = { projName, client, projLoc, bhName, bhDepth, lat, lon ->
                        scope.launch {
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
            Spacer(modifier = Modifier.height(50.dp))
        }
    }
}

// --- 🟢 تعريف ExistingBoreholeSelector ---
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
        // فلتر المشروع
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedProject?.name ?: stringResource(R.string.all),
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                label = { Text(stringResource(R.string.context_select_existing_project)) }
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.all)) },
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

        // البحث
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))

        // القائمة
        val filteredItems = remember(boreholes, projects, selectedProject, searchQuery) {
            boreholes.mapNotNull { bh ->
                val proj = projects.find { it.id == bh.projectId }
                if (proj != null) proj to bh else null
            }.filter { (proj, bh) ->
                (selectedProject == null || proj.id == selectedProject?.id) &&
                        (bh.name.contains(searchQuery, ignoreCase = true) || proj.name.contains(searchQuery, ignoreCase = true))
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
                modifier = Modifier.heightIn(max = 350.dp)
            ) {
                items(filteredItems) { (proj, bh) ->
                    Card(
                        onClick = { onBoreholeSelected(proj, bh) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = bh.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(text = "${proj.name} • Depth: ${bh.depth}m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.ArrowForwardIos, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

// --- 🟢 تعريف AddProjectAndBoreholeDialogContent (للاستخدام المضمن) ---
@Composable
fun AddProjectAndBoreholeDialogContent(
    onConfirm: (projName: String, client: String, projLoc: String, bhName: String, bhDepth: String, lat: String, lon: String) -> Unit
) {
    var projName by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var projLoc by remember { mutableStateOf("") }
    var bhName by remember { mutableStateOf("") }
    var bhDepth by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("New Project Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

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

        HorizontalDivider()

        Text("Borehole Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

        OutlinedTextField(
            value = bhName, onValueChange = { bhName = it },
            label = { Text(stringResource(R.string.borehole_name_label)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        OutlinedTextField(
            value = bhDepth, onValueChange = { bhDepth = it },
            label = { Text(stringResource(R.string.borehole_depth_m_label)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = { onConfirm(projName, client, projLoc, bhName, bhDepth, "", "") },
            modifier = Modifier.fillMaxWidth(),
            enabled = projName.isNotBlank() && bhName.isNotBlank()
        ) {
            Text(stringResource(R.string.save_and_apply))
        }
    }
}