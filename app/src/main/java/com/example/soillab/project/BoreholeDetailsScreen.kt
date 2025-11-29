package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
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
    onNavigateToTest: (AppScreen, String) -> Unit, // Callback: (ScreenType, ReportId)
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // حالة للتحكم في ظهور حوار "حذف التقرير"
    var reportToDelete by remember { mutableStateOf<ReportSummary?>(null) }

    // حالة للتحكم في ظهور "قائمة الاختبارات الجديدة" (Bottom Sheet أو Dialog)
    var showNewTestDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.borehole?.boreholeName ?: "Borehole Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
            // 1. معلومات الجسّة
            item {
                uiState.borehole?.let { bh ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Depth: ${bh.depth}m", style = MaterialTheme.typography.bodyLarge)
                            if (bh.latitude != null && bh.longitude != null) {
                                Text("Location: ${bh.latitude}, ${bh.longitude}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Tests History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            // 2. قائمة التقارير السابقة
            items(uiState.reports) { report ->
                ReportSummaryCard(
                    report = report,
                    onClick = {
                        // 🟢 تصحيح: تحويل String (من قاعدة البيانات) إلى Enum بأمان
                        try {
                            // نحاول أولاً المطابقة المباشرة
                            var screen = try {
                                AppScreen.valueOf(report.testType)
                            } catch (e: IllegalArgumentException) {
                                // محاولة معالجة الأسماء القديمة أو المختلفة قليلاً إذا لزم الأمر
                                // هنا نفترض التطابق التام، أو يمكن إضافة logic للتحويل
                                null
                            }

                            if (screen != null) {
                                onNavigateToTest(screen, report.reportId)
                            } else {
                                // (اختياري) إظهار رسالة خطأ أو تجاهل
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    onDelete = { reportToDelete = report }
                )
            }
        }
    }

    // نافذة حذف التقرير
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

    // نافذة اختيار اختبار جديد
    if (showNewTestDialog) {
        NewTestSelectionDialog(
            onDismiss = { showNewTestDialog = false },
            onTestSelected = { screen ->
                showNewTestDialog = false
                // عند إنشاء اختبار جديد، نمرر المعرف فارغاً أو "new" حسب اتفاق NavHost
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
                // عرض اسم الاختبار بشكل مقروء
                Text(
                    text = report.testType.replace("_", " ").replace("TEST", "").trim(),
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
    // قائمة الاختبارات المتاحة للإضافة
    val availableTests = listOf(
        AppScreen.SIEVE_ANALYSIS to "Sieve Analysis",
        AppScreen.ATTERBERG_LIMITS_TEST to "Atterberg Limits",
        AppScreen.PROCTOR_TEST to "Proctor Compaction",
        AppScreen.CBR_TEST to "CBR Test",
        AppScreen.FIELD_DENSITY to "Field Density (Sand Cone)",
        AppScreen.SPECIFIC_GRAVITY to "Specific Gravity (Soil)",
        AppScreen.AGGREGATE_SG to "Aggregate Specific Gravity",
        AppScreen.AGGREGATE_UNIT_WEIGHT to "Aggregate Unit Weight",
        AppScreen.HYDROMETER to "Hydrometer Analysis",
        AppScreen.PERMEABILITY to "Permeability Test",
        AppScreen.DCP to "DCP Test",
        AppScreen.FWD to "FWD Test",
        AppScreen.MATERIAL_STRENGTH to "Material Strength (UCS/ITS)",
        AppScreen.DIRECT_SHEAR to "Direct Shear",
        AppScreen.TRIAXIAL_TEST to "Triaxial Test",
        AppScreen.UNCONFINED_TEST to "Unconfined Compression",
        AppScreen.CONSOLIDATION_TEST to "Consolidation",
        AppScreen.RESILIENT_MODULUS to "Resilient Modulus",
        AppScreen.OVERSIZE_CORRECTION to "Oversize Correction",
        AppScreen.LA_ABRASION_TEST to "L.A. Abrasion",
        AppScreen.PARTICLE_SHAPE_TEST to "Particle Shape",
        AppScreen.SOUNDNESS_TEST to "Soundness",
        AppScreen.CLAY_LUMPS_TEST to "Clay Lumps",
        AppScreen.SAND_EQUIVALENT_TEST to "Sand Equivalent"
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
                modifier = Modifier.fillMaxHeight(0.7f) // تحديد ارتفاع القائمة
            ) {
                items(availableTests) { (screen, title) ->
                    OutlinedButton(
                        onClick = { onTestSelected(screen) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(title, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}