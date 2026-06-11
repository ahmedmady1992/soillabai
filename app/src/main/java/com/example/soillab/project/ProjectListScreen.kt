package com.example.soillab.project

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.R
import com.example.soillab.ui.components.ModernProjectCard
import com.example.soillab.ui.components.ProjectItemUiState as ComponentProjectItemUiState
import kotlinx.coroutines.launch
// 🟢 إزالة الاستيراد الخاطئ إذا كان موجوداً، والاعتماد على ProjectItemUiState الموجود في نفس الحزمة (project)
// import com.example.soillab.ui.components.ProjectItemUiState ❌

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    viewModel: ProjectViewModel,
    onNavigateToProject: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()


    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredItems = remember(uiState.projectItems, searchQuery, selectedFilter) {
        uiState.projectItems.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                    item.project.projectName.contains(searchQuery, ignoreCase = true) ||
                    (item.project.clientName?.contains(searchQuery, ignoreCase = true) ?: false)

            val matchesFilter = when (selectedFilter) {
                "Active" -> item.status == "Active"
                "Completed" -> item.status == "Completed"
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddProjectDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, client, loc ->
                showAddDialog = false
                coroutineScope.launch {
                    val newProject = viewModel.saveProject(name, client, loc)
                    onNavigateToProject(newProject.id.toString())
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.projects_title), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_project))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search & Filter
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedFilter == "All", onClick = { selectedFilter = "All" }, label = { Text("All") })
                    FilterChip(selected = selectedFilter == "Active", onClick = { selectedFilter = "Active" }, label = { Text("Active") })
                    FilterChip(selected = selectedFilter == "Completed", onClick = { selectedFilter = "Completed" }, label = { Text("Completed") })
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_projects_found), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(items = filteredItems, key = { it.project.id }) { item ->
                        ModernProjectCard(
                            projectItem = ComponentProjectItemUiState(
                                project = item.project,
                                progress = item.progress,
                                status = item.status
                            ),
                            onClick = { onNavigateToProject(item.project.id.toString()) }
                        )
                    }
                }
            }
        }
    }
}