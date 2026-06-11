package com.example.soillab.project

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeDetailsScreen(
    viewModel: BoreholeViewModel = hiltViewModel(),
    boreholeId: String,
    onNavigateToTest: (AppScreen, String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToAI: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val aiViewModel: com.example.soillab.ui.ai.SpecAdvisorViewModel = hiltViewModel()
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tests History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    
                    if (uiState.reports.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                aiViewModel.sendMessage(viewModel.getBoreholeEngineeringContext())
                                onNavigateToAI()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Audit", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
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
                    onDelete = { reportToDelete = report },
                    onSyncClick = {
                        viewModel.syncReport(report)
                        Toast.makeText(context, "Syncing report...", Toast.LENGTH_SHORT).show()
                    }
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
    onDelete: () -> Unit,
    onPreviewClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onSyncClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = try { AppScreen.valueOf(report.testType).title } catch (e: Exception) { report.testType.replace("_", " ").trim() },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    
                    if (report.status == "DRAFT") {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = Color(0xFFFFF3E0),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "DRAFT",
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = Color(0xFFFF9800)
                            )
                        }
                    }

                    // Stage 5: Sync Indicator
                    val syncIcon = if (report.isSynced) {
                        if (report.hasLocalDetails) Icons.Default.CloudDone else Icons.Default.CloudDownload
                    } else Icons.Default.CloudOff
                    
                    val syncColor = if (report.isSynced) {
                        if (report.hasLocalDetails) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    } else MaterialTheme.colorScheme.error.copy(alpha = 0.6f)

                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onSyncClick,
                        modifier = Modifier.size(18.dp),
                        enabled = !report.isSynced || !report.hasLocalDetails
                    ) {
                        Icon(
                            imageVector = syncIcon,
                            contentDescription = "Sync Status",
                            modifier = Modifier.size(14.dp),
                            tint = syncColor
                        )
                    }
                }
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
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviewClick) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Preview",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                }
                IconButton(onClick = onExportClick) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Export PDF",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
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
        AppScreen.RELATIVE_DENSITY,
        AppScreen.MARSHALL_DESIGN,
        AppScreen.MARSHALL_TEST,
        AppScreen.EXTRACTION_TEST,
        AppScreen.EXTRACTED_SIEVE,
        AppScreen.AGGREGATE_BLEND,
        AppScreen.CORE_DENSITY,
        AppScreen.SPRAY_RATE,
        AppScreen.TSR_TEST,
        AppScreen.GMM_TEST,
        AppScreen.SGC_TEST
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
