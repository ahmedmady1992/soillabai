package com.example.soillab.ui.map

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.MapDrawingState
import com.example.soillab.project.MapStyle
import com.example.soillab.ui.DrawingMode
import java.util.Locale

// ... (MapSearchBar و MapOverlayControls كما هي في النسخ السابقة) ...

@Composable
fun FloatingDrawingControls(
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    onSaveArea: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentMode = drawingState.drawingMode

    // إذا كان هناك فلتر نشط، نعرض زر الإلغاء فقط
    if (isFilterActive) {
        ExtendedFloatingActionButton(
            onClick = onClearFilter,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            modifier = modifier,
            icon = { Icon(Icons.Default.FilterAltOff, null) },
            text = { Text("Clear Filter") }
        )
        return
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // القائمة المنبثقة لأدوات الرسم
        AnimatedVisibility(
            visible = isExpanded || currentMode != DrawingMode.NONE,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val canSave = (currentMode == DrawingMode.POLYGON && drawingState.drawnPoints.size >= 3) ||
                        (currentMode == DrawingMode.CIRCLE && drawingState.drawnPoints.size == 2)

                if (canSave) {
                    ExtendedFloatingActionButton(
                        onClick = onSaveArea,
                        containerColor = MaterialTheme.colorScheme.primary,
                        icon = { Icon(Icons.Default.Save, null) },
                        text = { Text("Save Area") }
                    )
                }

                // زر الحفظ (يظهر فقط عند رسم مضلع ووجود نقاط)
                if (drawingState.drawnPoints.size >= 3 && currentMode == DrawingMode.POLYGON) {
                    ExtendedFloatingActionButton(
                        onClick = onSaveArea,
                        containerColor = MaterialTheme.colorScheme.primary,
                        icon = { Icon(Icons.Default.Save, null) },
                        text = { Text("Save Area") }
                    )
                }

                // زر المسح
                if (drawingState.drawnPoints.isNotEmpty()) {
                    SmallFloatingActionButton(
                        onClick = onClearDrawing,
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Icon(Icons.Default.Delete, null)
                    }
                }

                // خيارات الرسم (تظهر فقط عند فتح القائمة)
                if (isExpanded) {
                    DrawingOptionFab(
                        icon = Icons.Default.Timeline,
                        label = "Measure Distance",
                        isSelected = currentMode == DrawingMode.MEASURE,
                        onClick = { onSetDrawingMode(DrawingMode.MEASURE); isExpanded = false }
                    )
                    DrawingOptionFab(
                        icon = Icons.Default.CropSquare,
                        label = "Measure Area",
                        isSelected = currentMode == DrawingMode.POLYGON,
                        onClick = { onSetDrawingMode(DrawingMode.POLYGON); isExpanded = false }
                    )
                    DrawingOptionFab(
                        icon = Icons.Default.Adjust,
                        label = "Measure Circle",
                        isSelected = currentMode == DrawingMode.CIRCLE,
                        onClick = { onSetDrawingMode(DrawingMode.CIRCLE); isExpanded = false }
                    )
                }
            }
        }

        // الزر الرئيسي (القلم)
        FloatingActionButton(
            onClick = {
                if (currentMode != DrawingMode.NONE) {
                    onSetDrawingMode(DrawingMode.NONE) // إغلاق وضع الرسم
                    onClearDrawing()
                } else {
                    isExpanded = !isExpanded // فتح/إغلاق القائمة
                }
            },
            containerColor = if (currentMode != DrawingMode.NONE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            contentColor = if (currentMode != DrawingMode.NONE) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = if (currentMode != DrawingMode.NONE) Icons.Default.Close else Icons.Default.Edit,
                contentDescription = "Drawing Tools"
            )
        }
    }
}

@Composable
fun DrawingOptionFab(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            shape = RoundedCornerShape(4.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.padding(end = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}

@Composable
fun MeasurementInfoOverlay(drawingState: MapDrawingState, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = drawingState.drawnPoints.isNotEmpty() && drawingState.drawingMode != DrawingMode.NONE,
        modifier = modifier,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically()
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
            elevation = CardDefaults.cardElevation(6.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (drawingState.drawingMode) {
                    DrawingMode.MEASURE -> {
                        // حساب المسافة (يمكن تحسينه ليأخذ القيمة المحسوبة من ViewModel)
                        LabelValueRow("Total Distance", "Calculating...")
                    }
                    DrawingMode.POLYGON -> {
                        LabelValueRow("Area", "Define 3+ points")
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun LabelValueRow(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}