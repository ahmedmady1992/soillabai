package com.example.soillab.project

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.ui.components.StatsHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    viewModel: ProjectViewModel,
    onNavigateToProject: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("الكل") }

    val filteredProjects = uiState.visibleProjects.filter {
        (searchQuery.isBlank() || it.project.name.contains(searchQuery, ignoreCase = true)) &&
                (selectedFilter == "الكل" ||
                        (selectedFilter == "نشط" && it.status == "Active") ||
                        (selectedFilter == "مكتمل" && it.status == "Completed"))
    }

    Scaffold(
        topBar = {
            // ✅ استبدال SmallTopAppBar بـ CenterAlignedTopAppBar
            CenterAlignedTopAppBar(
                title = { Text("📊 المشاريع", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { /* TODO: Implement search */ }) {
                        Icon(Icons.Default.Search, contentDescription = "بحث")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { /* TODO: Add project */ },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "إضافة مشروع",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // 🔹 ملخص سريع
            StatsHeader(
                uiState = uiState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // 🔹 شريط البحث والتصفية
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("بحث عن مشروع...") },
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                FilterChipGroup(
                    selectedFilter = selectedFilter,
                    onSelect = { selectedFilter = it }
                )
            }

            // 🔹 قائمة المشاريع
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    uiState.isLoading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    filteredProjects.isEmpty() -> item {
                        Text(
                            text = "لا توجد مشاريع مطابقة",
                            modifier = Modifier
                                .padding(16.dp),
//                                .align(Alignment.CenterHorizontally), // This modifier is not available on item
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> items(filteredProjects, key = { it.project.id }) { projectItem ->
                        ProjectCard(
                            projectItem = projectItem,
                            onDelete = { viewModel.deleteProject(projectItem.project.id) },
                            onClick = { onNavigateToProject(projectItem.project.id) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 🔹 مكون لتصفية المشاريع
 */
@Composable
fun FilterChipGroup(selectedFilter: String, onSelect: (String) -> Unit) {
    val filters = listOf("الكل", "نشط", "مكتمل")

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        filters.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onSelect(filter) },
                label = { Text(filter) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    }
}

/**
 * 🔹 بطاقة عرض مشروع واحد (نسخة محسّنة)
 */
@Composable
fun ProjectCard(
    projectItem: ProjectItemUiState,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val project = projectItem.project

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Domain,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(
                        text = "العميل: ${project.client}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "الموقع: ${project.location}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "حذف المشروع",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth() // 🟢 (إضافة) ضمان شغل العرض الكامل
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(projectItem.status) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = when (projectItem.status) {
                            "Active", "نشط" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            "Completed", "مكتمل" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        },
                        labelColor = when (projectItem.status) {
                            "Active", "نشط" -> MaterialTheme.colorScheme.primary
                            "Completed", "مكتمل" -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.outline
                        }
                    )
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${(projectItem.progress * 100).toInt()}% مكتمل",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { projectItem.progress }, // 🟢 (تصحيح) استخدام lambda
                        modifier = Modifier.width(120.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}