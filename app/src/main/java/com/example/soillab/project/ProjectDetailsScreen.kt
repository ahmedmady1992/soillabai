package com.example.soillab.project

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.PinDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
//  🟢  (إضافة) استيراد مكون الخريطة الموحد
import com.example.soillab.ui.MapSection
// 🟢 (إضافة) استيرادات جديدة
import com.example.soillab.ui.DrawingMode
// 🟢 (جديد) استيراد المنطقة المسماة
import com.example.soillab.project.NamedArea
import com.google.maps.android.compose.MapType

/**
 * شاشة عرض تفاصيل المشروع وقائمة الجسّات (Project Details Screen)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsScreen(
    // 🟢 (تعديل) استخدام ViewModel المخصص لهذه الشاشة
    viewModel: ProjectDetailsViewModel,
    projectId: String,
    onNavigateToBorehole: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    // 🟢 (جديد) حالة لتتبع ما إذا كانت الخريطة ملموسة
    var isMapTouched by remember { mutableStateOf(false) }

    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    if (showAddDialog) {
        // 🟢 (تعديل) استدعاء الدالة المحدثة في ViewModel
        AddBoreholeDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, depth ->
                // 🟢 (ملاحظة) هذا الحوار لا يدعم جلب الموقع حالياً
                // سيتم حفظ الجسّة بدون إحداثيات
                viewModel.addBorehole(name, depth, null, null)
                showAddDialog = false
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_borehole), tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = !isMapTouched // 🟢 (جديد) تعطيل التمرير
        ) {

            // 1. عرض تفاصيل المشروع في الأعلى
            uiState.project?.let { project ->
                item {
                    ProjectInfoCard(project = project, totalBoreholes = uiState.boreholes.size)
                }
            }

            //  🟢  (تعديل) قسم الخريطة
            item {
                MapSection(
                    boreholes = uiState.boreholes, // 🟢 تمرير قائمة الجسّات
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    onBoreholeClick = onNavigateToBorehole,
                    // 🟢 (إضافات جديدة) هذه الشاشة لا تحتاج لإذن الموقع أو تبديل القمر الصناعي
                    // لذا نمرر لها قيماً افتراضية
                    hasLocationPermission = false,
                    mapType = MapType.NORMAL,
                    // --- 🟢 (إصلاح) إضافة المعاملات المفقودة بقيم افتراضية ---
                    isMapStyleDark = false, // 🟢 (إصلاح) إضافة المعلمة المفقودة
                    showHeatmap = false,
                    drawingMode = DrawingMode.NONE,
                    drawnPoints = emptyList(),
                    onMapClick = {},
                    totalDistance = 0.0,
                    area = 0.0,
                    namedAreas = emptyList(),
                    onMapTouch = { isMapTouched = it },
                    onAreaLongClick = {}// 🟢 (جديد) تمرير الحالة
                    // --- نهاية الإصلاح ---
                )
            }

            // 4. عرض قائمة الجسّات
            if (uiState.isLoading && uiState.boreholes.isEmpty())   {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (uiState.boreholes.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.no_boreholes_found),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item {
                    Text(
                        stringResource(R.string.total_boreholes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                }
                items(uiState.boreholes, key = { it.id }) { borehole ->
                    BoreholeCard(
                        borehole = borehole,
                        onClick = { onNavigateToBorehole(borehole.id) },
                        onDelete = { viewModel.deleteBorehole(borehole.id) }
                    )
                }
            }
        }
    }
}

// --- (مكونات الشاشة الأخرى: ProjectInfoCard, BoreholeCard) ---
@Composable
fun ProjectInfoCard(project: Project, totalBoreholes: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(project.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(stringResource(R.string.client_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    Text(project.client, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.location_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    Text(project.location, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
            Text("${stringResource(R.string.total_boreholes)}: $totalBoreholes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BoreholeCard(
    borehole: Borehole,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.PinDrop,
                contentDescription = "Borehole",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = borehole.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${stringResource(R.string.depth_label)}: ${String.format("%.1f", borehole.depth)} m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_borehole),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}