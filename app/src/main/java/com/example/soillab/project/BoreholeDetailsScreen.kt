package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeDetailsScreen(
    viewModel: BoreholeViewModel = hiltViewModel(),
    boreholeId: String,
    onNavigateToTest: (AppScreen, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var reportToDelete by remember { mutableStateOf<ReportSummary?>(null) }
    var showNewTestDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.borehole?.boreholeName ?: "Borehole Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (uiState.borehole != null) {
                        IconButton(onClick = { viewModel.onEvent(BoreholeUiEvent.EditClicked) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Borehole")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewTestDialog = true },
                icon = { Icon(Icons.Default.Add, "Add Test") },
                text = { Text("Add Test") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. معلومات الجسّة (مع إمكانية التعديل)
            item {
                uiState.borehole?.let {
                    BoreholeInfoCard(
                        borehole = it,
                        isEditing = uiState.isEditing,
                        uiState = uiState,
                        onEvent = viewModel::onEvent
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Tests History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // 2. قائمة التقارير السابقة
            items(uiState.reports) { report ->
                ReportSummaryCard(
                    report = report,
                    onClick = {
                        try {
                            val screen = AppScreen.valueOf(report.testType)
                            onNavigateToTest(screen, report.reportId)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            // Optionally show a toast for unknown test type
                        }
                    },
                    onDelete = { reportToDelete = report }
                )
            }
        }
    }

    if (reportToDelete != null) {
        AlertDialog(
            onDismissRequest = { reportToDelete = null },
            title = { Text("Delete Report?") },
            text = { Text("Are you sure you want to delete this test report?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteReport(reportToDelete!!)
                        reportToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { reportToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showNewTestDialog) {
        NewTestSelectionDialog(
            onDismiss = { showNewTestDialog = false },
            onTestSelected = { screen ->
                showNewTestDialog = false
                onNavigateToTest(screen, "new")
            }
        )
    }
}

@Composable
fun ReportSummaryCard(
    report: ReportSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Use AppScreen title directly for cleaner display
                    text = try { AppScreen.valueOf(report.testType).title } catch (e: Exception) { report.testType.replace("_", " ").trim() },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = report.summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${report.testDate} • Sample: ${report.sampleNo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTestSelectionDialog(
    onDismiss: () -> Unit,
    onTestSelected: (AppScreen) -> Unit
) {
    val availableTests = listOf(
        AppScreen.SIEVE_ANALYSIS,
        AppScreen.ATTERBERG_LIMITS_TEST,
        AppScreen.PROCTOR_TEST,
        AppScreen.CBR_TEST,
        AppScreen.FIELD_DENSITY,
        AppScreen.SPECIFIC_GRAVITY,
        AppScreen.AGGREGATE_SG,
        AppScreen.AGGREGATE_UNIT_WEIGHT,
        AppScreen.HYDROMETER,
        AppScreen.PERMEABILITY,
        AppScreen.DCP,
        AppScreen.DIRECT_SHEAR,
        AppScreen.TRIAXIAL_TEST,
        AppScreen.UNCONFINED_TEST,
        AppScreen.CONSOLIDATION_TEST,
        AppScreen.RESILIENT_MODULUS,
        AppScreen.OVERSIZE_CORRECTION,
        AppScreen.LA_ABRASION_TEST,
        AppScreen.PARTICLE_SHAPE_TEST,
        AppScreen.SOUNDNESS_TEST,
        AppScreen.CLAY_LUMPS_TEST,
        AppScreen.SAND_EQUIVALENT_TEST,
        AppScreen.RELATIVE_DENSITY
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = "Select New Test",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxHeight(0.7f)
            ) {
                items(availableTests) { screen ->
                    OutlinedButton(
                        onClick = { onTestSelected(screen) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(screen.title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
