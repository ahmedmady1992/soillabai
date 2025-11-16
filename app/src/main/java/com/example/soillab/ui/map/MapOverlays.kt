package com.example.soillab.ui.map

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.MapDrawingState
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.MapStyleMode
import java.util.Locale

/**
 * زر عائم موحد لإعدادات الخريطة (الطبقات، النمط، 3D، KML).
 * يفتح قائمة عند النقر عليه.
 */
@Composable
fun MapSettingsFab(
    currentStyleMode: MapStyleMode,
    showHeatmap: Boolean,
    is3dMode: Boolean,
    isKmlLoaded: Boolean,
    onMapStyleModeChange: (MapStyleMode) -> Unit,
    onShowHeatmapChange: () -> Unit,
    onIs3dModeChange: () -> Unit,
    onLoadKml: () -> Unit,
    onUnloadKml: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // القائمة المنبثقة
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. اختيار نمط الخريطة
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(8.dp)) {
                        Text("Map Type", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
                        SingleChoiceSegmentedButtonRow {
                            SegmentedButton(
                                selected = currentStyleMode == MapStyleMode.NORMAL,
                                onClick = { onMapStyleModeChange(MapStyleMode.NORMAL) },
                                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                                label = { Text("Normal") }
                            )
                            SegmentedButton(
                                selected = currentStyleMode == MapStyleMode.SATELLITE,
                                onClick = { onMapStyleModeChange(MapStyleMode.SATELLITE) },
                                shape = RoundedCornerShape(0.dp),
                                label = { Text("Sat") }
                            )
                            SegmentedButton(
                                selected = currentStyleMode == MapStyleMode.DARK,
                                onClick = { onMapStyleModeChange(MapStyleMode.DARK) },
                                shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp),
                                label = { Text("Dark") }
                            )
                        }
                    }
                }

                // 2. الأزرار الفرعية (Heatmap, 3D, KML)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlChip(
                        icon = Icons.Default.Whatshot,
                        label = "Heatmap",
                        isActive = showHeatmap,
                        onClick = onShowHeatmapChange
                    )
                    ControlChip(
                        icon = Icons.Default.ViewInAr,
                        label = "3D",
                        isActive = is3dMode,
                        onClick = onIs3dModeChange
                    )
                }

                // زر KML المستقل
                SmallFloatingActionButton(
                    onClick = if (isKmlLoaded) onUnloadKml else onLoadKml,
                    containerColor = if (isKmlLoaded) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                ) {
                    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Public, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isKmlLoaded) "Unload KML" else "Load KML", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // الزر الرئيسي (طبقات)
        FloatingActionButton(
            onClick = { expanded = !expanded },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(if (expanded) Icons.Default.Close else Icons.Default.Layers, contentDescription = "Map Layers")
        }
    }
}

@Composable
fun ControlChip(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * زر أدوات الرسم (قائمة قابلة للطي).
 */
@Composable
fun FloatingDrawingControls(
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentMode = drawingState.drawingMode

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
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (drawingState.drawnPoints.isNotEmpty()) {
                    SmallFloatingActionButton(
                        onClick = { onClearDrawing(); isExpanded = false },
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Icon(Icons.Default.Delete, null)
                    }
                }

                DrawingOptionFab(
                    icon = Icons.Default.Timeline,
                    label = "Measure Distance",
                    isSelected = currentMode == DrawingMode.MEASURE,
                    onClick = { onSetDrawingMode(DrawingMode.MEASURE) }
                )
                DrawingOptionFab(
                    icon = Icons.Default.Adjust,
                    label = "Measure Circle",
                    isSelected = currentMode == DrawingMode.CIRCLE,
                    onClick = { onSetDrawingMode(DrawingMode.CIRCLE) }
                )
                DrawingOptionFab(
                    icon = Icons.Default.CropSquare, // Using square icon for polygon/area
                    label = "Measure Area",
                    isSelected = currentMode == DrawingMode.POLYGON,
                    onClick = { onSetDrawingMode(DrawingMode.POLYGON) }
                )
            }
        }

        FloatingActionButton(
            onClick = {
                if (currentMode != DrawingMode.NONE) {
                    onSetDrawingMode(DrawingMode.NONE)
                    isExpanded = false
                } else {
                    isExpanded = !isExpanded
                }
            },
            containerColor = if (currentMode != DrawingMode.NONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (currentMode != DrawingMode.NONE) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(if (currentMode != DrawingMode.NONE) Icons.Default.Close else Icons.Default.Edit, contentDescription = "Tools")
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
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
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
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ),
            elevation = CardDefaults.cardElevation(6.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (drawingState.drawingMode) {
                    DrawingMode.MEASURE -> {
                        LabelValueRow("Total Distance", String.format(Locale.US, "%.1f m", drawingState.totalDistance))
                    }
                    DrawingMode.POLYGON, DrawingMode.RECTANGLE -> {
                        LabelValueRow("Area", String.format(Locale.US, "%.1f m²", drawingState.area))
                        if (drawingState.area > 1000) {
                            Text(
                                text = String.format(Locale.US, "(%.2f Hectares)", drawingState.area / 10000),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    DrawingMode.CIRCLE -> {
                        LabelValueRow("Radius", String.format(Locale.US, "%.1f m", drawingState.radius))
                        LabelValueRow("Area", String.format(Locale.US, "%.1f m²", drawingState.area))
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