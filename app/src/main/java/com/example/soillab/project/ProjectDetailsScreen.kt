package com.example.soillab.project

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.di.AppViewModelProvider

/**
 * 🟢 (ملف مصحح بالكامل)
 * هذه الشاشة تعرض تفاصيل مشروع واحد (اسمه، عميله)
 * وتعرض قائمة بالجسّات (Boreholes) المرتبطة به.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
    viewModel: ProjectDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onNavigateToBorehole: (String) -> Unit,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddBoreholeDialog by remember { mutableStateOf(false) }

    // --- نافذة إضافة جسّة جديدة ---
    if (showAddBoreholeDialog) {
        // (استخدام الحوار من ProjectDialogs.kt)
        AddBoreholeDialog(
            onDismiss = { showAddBoreholeDialog = false },
            onConfirm = { name, depth ->
                // 🟢 (تصحيح) إرسال nulls للإحداثيات لأن هذا الحوار لا يدعمها
                viewModel.addBorehole(name, depth, null, null)
                showAddBoreholeDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.project?.name ?: stringResource(R.string.project_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddBoreholeDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_borehole),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.project == null) {
                Text(
                    text = "Project not found.", // 🟢 (تصحيح) نص احتياطي
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                ProjectDetailsContent(
                    project = uiState.project!!,
                    boreholes = uiState.boreholes,
                    onBoreholeClick = onNavigateToBorehole,
                    onDeleteBorehole = { viewModel.deleteBorehole(it) }
                )
            }
        }
    }
}

@Composable
private fun ProjectDetailsContent(
    project: Project,
    boreholes: List<Borehole>,
    onBoreholeClick: (String) -> Unit,
    onDeleteBorehole: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. بطاقة معلومات المشروع ---
        item {
            ProjectInfoCard(project = project)
        }

        // --- 2. عنوان قائمة الجسّات ---
        item {
            Text(
                text = stringResource(R.string.total_boreholes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
            Divider()
        }

        // --- 3. قائمة الجسّات ---
        if (boreholes.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_boreholes_found),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(boreholes, key = { it.id }) { borehole ->
                BoreholeCard(
                    borehole = borehole,
                    onClick = { onBoreholeClick(borehole.id) },
                    onDelete = { onDeleteBorehole(borehole.id) }
                )
            }
        }
    }
}

@Composable
private fun ProjectInfoCard(project: Project) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = project.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${stringResource(R.string.client_label)}: ${project.client}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.location_label)}: ${project.location}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                text = "Created: ${project.dateCreated}", // 🟢 (تصحيح) نص احتياطي
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun BoreholeCard(
    borehole: Borehole,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_borehole)) },
            text = { Text(stringResource(R.string.confirm_deletion_message)) }, // 🟢 (تصحيح)
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete)) // 🟢 (تصحيح)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Default.PinDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text(
                        text = borehole.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${stringResource(R.string.depth_label)}: ${borehole.depth} m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_borehole),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}