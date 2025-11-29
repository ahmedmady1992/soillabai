package com.example.soillab.project

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BoreholeDetailsScreen(
    viewModel: BoreholeViewModel = hiltViewModel(),
    boreholeId: String, // (يتم استلامه لكن الاعتماد الأساسي على ViewModel)
    onNavigateToTest: (AppScreen, String) -> Unit,
    onNavigateBack: () -> Unit
) {
    // مراقبة الحالة الجديدة (المبسطة)
    val uiState by viewModel.uiState.collectAsState()

    // حالة للتحكم في نافذة اختيار الاختبار الجديد
    var showTestSelectionSheet by remember { mutableStateOf(false) }
    // حالة للتحكم في وضع تحرير بيانات الجسّة
    var isEditing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.borehole?.name ?: stringResource(R.string.borehole_details_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        uiState.borehole?.let {
                            Text(
                                text = "Depth: ${it.depth}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // زر التعديل (يظهر فقط إذا كانت بيانات الجسّة محملة)
                    if (uiState.borehole != null) {
                        IconButton(onClick = { isEditing = !isEditing }) {
                            Icon(
                                imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                                contentDescription = if (isEditing) "Cancel Edit" else "Edit Borehole"
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("New Test") },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = { showTestSelectionSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            // 🟢 تجميع التقارير حسب نوع الاختبار (Grouping)
            // هذا هو جوهر النظام الجديد: قائمة واحدة تحتوي على كل شيء
            val groupedReports = uiState.reports.groupBy { it.testType }

            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. بطاقة معلومات الجسّة
                item {
                    uiState.borehole?.let { borehole ->
                        BoreholeInfoCard(
                            borehole = borehole,
                            isEditing = isEditing,
                            onSave = { name, depth, lat, lon ->
                                viewModel.updateBorehole(name, depth, lat, lon)
                                isEditing = false
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // 2. حالة عدم وجود تقارير
                if (uiState.reports.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tests added yet. Tap + to start.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // 3. عرض القوائم باستخدام Sticky Header
                groupedReports.forEach { (type, reports) ->
                    stickyHeader {
                        TestTypeHeader(type)
                    }
                    items(reports, key = { it.reportId }) { report ->
                        ReportSummaryCard(
                            report = report,
                            onClick = { onNavigateToTest(report.testType, report.reportId) },
                            onDelete = { viewModel.deleteReport(report) }
                        )
                    }
                }

                // مسافة سفلية للـ FAB
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }

        // نافذة اختيار الاختبار (BottomSheet)
        if (showTestSelectionSheet) {
            ModalBottomSheet(
                onDismissRequest = { showTestSelectionSheet = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                TestSelectionContent(
                    onTestSelected = { screen ->
                        showTestSelectionSheet = false
                        onNavigateToTest(screen, "new")
                    }
                )
            }
        }
    }
}

@Composable
fun TestTypeHeader(type: AppScreen) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            // تحويل اسم الـ Enum إلى نص مقروء
            text = type.name.replace("_", " ").replace("TEST", "").trim(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun ReportSummaryCard(
    report: ReportSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.confirm_deletion)) },
            text = { Text("Are you sure you want to delete this report? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Sample: ${report.sampleNo}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = report.testDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = report.summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun TestSelectionContent(
    onTestSelected: (AppScreen) -> Unit
) {
    LazyColumn(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                "Select Test Type",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // قائمة بجميع الاختبارات المتاحة
        val tests = listOf(
            AppScreen.ATTERBERG_LIMITS_TEST to "Atterberg Limits",
            AppScreen.SIEVE_ANALYSIS to "Sieve Analysis",
            AppScreen.PROCTOR_TEST to "Proctor Compaction",
            AppScreen.CBR_TEST to "CBR Test",
            AppScreen.FIELD_DENSITY to "Field Density (Sand Cone)",
            AppScreen.SPECIFIC_GRAVITY to "Specific Gravity",
            AppScreen.AGGREGATE_SG to "Aggregate Specific Gravity",
            AppScreen.AGGREGATE_UNIT_WEIGHT to "Unit Weight",
            AppScreen.HYDROMETER to "Hydrometer",
            AppScreen.UNCONFINED_TEST to "Unconfined Compression",
            AppScreen.DIRECT_SHEAR to "Direct Shear",
            AppScreen.TRIAXIAL_TEST to "Triaxial Test",
            AppScreen.CONSOLIDATION_TEST to "Consolidation",
            AppScreen.MATERIAL_STRENGTH to "Material Strength",
            AppScreen.PERMEABILITY to "Permeability",
            AppScreen.CLAY_LUMPS_TEST to "Clay Lumps",
            AppScreen.LA_ABRASION_TEST to "LA Abrasion",
            AppScreen.PARTICLE_SHAPE_TEST to "Particle Shape",
            AppScreen.SAND_EQUIVALENT_TEST to "Sand Equivalent",
            AppScreen.SOUNDNESS_TEST to "Soundness",
            AppScreen.DCP to "DCP",
            AppScreen.FWD to "FWD",
            AppScreen.OVERSIZE_CORRECTION to "Oversize Correction",
            AppScreen.RESILIENT_MODULUS to "Resilient Modulus"
        )

        items(tests) { (screen, title) ->
            Button(
                onClick = { onTestSelected(screen) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(title)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}