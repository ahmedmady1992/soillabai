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
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.ui.components.ModernProjectCard

// 🟢 (هام) نموذج حالة القائمة المستخرج من ViewModel
// هذا يضمن أننا نستخدم البيانات المتوفرة في DashboardUiState
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    viewModel: ProjectViewModel,
    onNavigateToProject: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // All, Active, Completed

    // فلترة المشاريع محلياً (لأن ViewModel يوفر القائمة الكاملة)
    // نستخدم projectItems التي قمنا بإعدادها في ViewModel
    val filteredItems = uiState.projectItems.filter { item ->
        val matchesSearch = searchQuery.isBlank() ||
                item.project.name.contains(searchQuery, ignoreCase = true) ||
                item.project.client.contains(searchQuery, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "Active" -> item.status == "Active" // أو حسب منطق الحالة لديك
            "Completed" -> item.status == "Completed"
            else -> true
        }
        matchesSearch && matchesFilter
    }

    // حالة الحوار
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddProjectDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, client, loc ->
                viewModel.saveProject(name, client, loc)
                showAddDialog = false
            },
            onGetLocation = { /* يمكن إضافة منطق GPS هنا لاحقاً */ }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.projects_title), fontWeight = FontWeight.Bold) },
                actions = {
                    // يمكن إضافة زر فلترة إضافي هنا
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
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
            // 1. شريط البحث والفلترة
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search projects...") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Chips Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedFilter == "All",
                        onClick = { selectedFilter = "All" },
                        label = { Text(stringResource(R.string.all)) }
                    )
                    FilterChip(
                        selected = selectedFilter == "Active",
                        onClick = { selectedFilter = "Active" },
                        label = { Text("Active") }
                    )
                    FilterChip(
                        selected = selectedFilter == "Completed",
                        onClick = { selectedFilter = "Completed" },
                        label = { Text(stringResource(R.string.completed)) }
                    )
                }
            }

            // 2. قائمة المشاريع
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.no_projects_found),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredItems, key = { it.project.id }) { item ->
                        ModernProjectCard(
                            projectItem = item,
                            onClick = { onNavigateToProject(item.project.id) },
                            onDelete = { viewModel.deleteProject(item.project.id) }
                        )
                    }
                }
            }
        }
    }
}