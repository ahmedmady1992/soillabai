package com.example.soillab.ui.map

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Satellite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.project.MapDrawingState
import com.example.soillab.ui.DrawingMode
import com.example.soillab.ui.MapStyleMode
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapTypeControls(
    currentStyleMode: MapStyleMode,
    showHeatmap: Boolean,
    is3dMode: Boolean,
    isKmlLoaded: Boolean,
    onMapStyleModeChange: (MapStyleMode) -> Unit,
    onShowHeatmapChange: () -> Unit,
    onIs3dModeChange: () -> Unit,
    onLoadKml: () -> Unit,
    onUnloadKml: () -> Unit,
    showTooltips: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // أزرار التحكم في نوع الخريطة (عادي/داكن/قمر صناعي)
        Card(elevation = CardDefaults.cardElevation(4.dp), shape = RoundedCornerShape(8.dp)) {
            SingleChoiceSegmentedButtonRow {
                SegmentedButton(selected = currentStyleMode == MapStyleMode.NORMAL, onClick = { onMapStyleModeChange(
                    MapStyleMode.NORMAL) }, shape = SegmentedButtonDefaults.itemShape(0, 3), icon = { Icon(Icons.Outlined.LightMode, null) }, label = { Text("Normal") })
                SegmentedButton(selected = currentStyleMode == MapStyleMode.DARK, onClick = { onMapStyleModeChange(
                    MapStyleMode.DARK) }, shape = SegmentedButtonDefaults.itemShape(1, 3), icon = { Icon(Icons.Outlined.DarkMode, null) }, label = { Text("Dark") })
                SegmentedButton(selected = currentStyleMode == MapStyleMode.SATELLITE, onClick = { onMapStyleModeChange(
                    MapStyleMode.SATELLITE) }, shape = SegmentedButtonDefaults.itemShape(2, 3), icon = { Icon(Icons.Outlined.Satellite, null) }, label = { Text("Sat") })
            }
        }

        // أزرار Heatmap و 3D و KML
        SmallFabWithTooltip(onClick = onShowHeatmapChange, isActive = showHeatmap, icon = Icons.Default.Whatshot, tooltip = "Heatmap", showTooltip = showTooltips)
        SmallFabWithTooltip(onClick = onIs3dModeChange, isActive = is3dMode, icon = Icons.Default.ViewInAr, tooltip = "3D Mode", showTooltip = showTooltips)
        SmallFabWithTooltip(onClick = if (isKmlLoaded) onUnloadKml else onLoadKml, isActive = isKmlLoaded, icon = Icons.Default.Public, tooltip = if (isKmlLoaded) "Unload KML" else "Load KML", showTooltip = showTooltips)
    }
}

@Composable
fun FloatingMapControls(
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    showTooltips: Boolean,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val currentMode = drawingState.drawingMode

    if (isFilterActive) {
        ExtendedFloatingActionButton(onClick = onClearFilter, containerColor = MaterialTheme.colorScheme.errorContainer, modifier = modifier) {
            Icon(Icons.Default.FilterAltOff, null); Spacer(Modifier.width(8.dp)); Text("Clear Filter")
        }
        return
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (drawingState.drawnPoints.isNotEmpty()) {
                    SmallFloatingActionButton(onClick = { onClearDrawing(); isExpanded = false }, containerColor = MaterialTheme.colorScheme.errorContainer) { Icon(Icons.Default.Delete, null) }
                }
                SmallFloatingActionButton(onClick = { onSetDrawingMode(DrawingMode.MEASURE) }, containerColor = if (currentMode == DrawingMode.MEASURE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer) { Icon(Icons.Default.Timeline, null) }
                SmallFloatingActionButton(onClick = { onSetDrawingMode(DrawingMode.CIRCLE) }, containerColor = if (currentMode == DrawingMode.CIRCLE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer) { Icon(Icons.Default.Adjust, null) }
                SmallFloatingActionButton(onClick = { onSetDrawingMode(DrawingMode.POLYGON) }, containerColor = if (currentMode == DrawingMode.POLYGON) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer) { Icon(Icons.Default.Edit, null) }
            }
        }
        FloatingActionButton(onClick = { if (currentMode != DrawingMode.NONE) { onSetDrawingMode(DrawingMode.NONE); isExpanded = false } else isExpanded = !isExpanded }) {
            Icon(if (currentMode != DrawingMode.NONE) Icons.Default.Close else Icons.Default.Edit, null)
        }
    }
}

@Composable
fun SmallFabWithTooltip(onClick: () -> Unit, isActive: Boolean, icon: ImageVector, tooltip: String, showTooltip: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SmallFloatingActionButton(onClick = onClick, containerColor = MaterialTheme.colorScheme.surface, contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) {
            Icon(icon, contentDescription = tooltip)
        }
        AnimatedVisibility(visible = showTooltip) {
            Card(modifier = Modifier.padding(start = 8.dp), shape = CircleShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f))) {
                Text(tooltip, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
fun MeasurementInfoOverlay(drawingState: MapDrawingState, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = drawingState.drawnPoints.isNotEmpty() && drawingState.drawingMode != DrawingMode.NONE, modifier = modifier, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
        Card(elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                when (drawingState.drawingMode) {
                    DrawingMode.MEASURE -> { Text("Total Distance", style = MaterialTheme.typography.bodySmall); Text(String.format(Locale.US, "%.1f m", drawingState.totalDistance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    DrawingMode.POLYGON, DrawingMode.RECTANGLE -> { Text("Area", style = MaterialTheme.typography.bodySmall); Text(String.format(Locale.US, "%.1f m²", drawingState.area), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    DrawingMode.CIRCLE -> { Text("Radius: ${String.format(Locale.US, "%.1f m", drawingState.radius)}", style = MaterialTheme.typography.titleSmall); Text("Area: ${String.format(Locale.US, "%.1f m²", drawingState.area)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                    else -> {}
                }
            }
        }
    }
}