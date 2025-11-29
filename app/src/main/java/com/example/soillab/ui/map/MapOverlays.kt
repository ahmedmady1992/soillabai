package com.example.soillab.ui.map

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.MapDrawingState
import com.example.soillab.ui.DrawingMode
import java.util.Locale

@Composable
fun EnhancedMapOverlayControls(
    modifier: Modifier = Modifier,
    uiState: DashboardUiState,
    onMapStyleChange: (com.example.soillab.project.MapStyle) -> Unit,
    onToggleHeatmap: () -> Unit,
    onHeatmapSettingsClick: () -> Unit,
    onToggle3D: () -> Unit,
    onRequestLocation: () -> Unit,
    onLoadKml: () -> Unit,
    isKmlLoaded: Boolean,
    onUnloadKml: () -> Unit,
    onExportClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Location Button
        FloatingActionButton(
            onClick = onRequestLocation,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "My Location")
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Layers Menu (Expandable)
        var layersExpanded by remember { mutableStateOf(false) }

        Column(horizontalAlignment = Alignment.End) {
            AnimatedVisibility(
                visible = layersExpanded,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                    elevation = CardDefaults.cardElevation(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp).width(180.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            "Map Type",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

                        MapStyleOption("Standard", com.example.soillab.project.MapStyle.STANDARD, onMapStyleChange)
                        MapStyleOption("Satellite", com.example.soillab.project.MapStyle.SATELLITE, onMapStyleChange)
                        MapStyleOption("Hybrid", com.example.soillab.project.MapStyle.HYBRID, onMapStyleChange)

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Overlays & Tools",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))

                        OverlayToggleOption("3D Buildings", uiState.is3dMode, onToggle3D)

                        OverlayToggleOption(
                            name = "Heatmap",
                            isSelected = uiState.isHeatmapEnabled,
                            onToggle = onToggleHeatmap,
                            onSettingsClick = if (uiState.isHeatmapEnabled) onHeatmapSettingsClick else null
                        )

                        // KML Control
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if(isKmlLoaded) onUnloadKml() else onLoadKml() }
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                if(isKmlLoaded) Icons.Default.LayersClear else Icons.Default.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if(isKmlLoaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if(isKmlLoaded) "Unload KML" else "Load KML",
                                style = MaterialTheme.typography.bodySmall,
                                color = if(isKmlLoaded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Export Option
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onExportClick() }
                                .padding(vertical = 8.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Export Map Data",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { layersExpanded = !layersExpanded },
                containerColor = if (layersExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                contentColor = if (layersExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Layers, contentDescription = "Layers")
            }
        }
    }
}

@Composable
private fun MapStyleOption(
    name: String,
    style: com.example.soillab.project.MapStyle,
    onSelect: (com.example.soillab.project.MapStyle) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(style) }
            .padding(vertical = 6.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun OverlayToggleOption(
    name: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onSettingsClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 6.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, style = MaterialTheme.typography.bodySmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onSettingsClick != null) {
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(24.dp).padding(end = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun FloatingDrawingControls(
    modifier: Modifier = Modifier,
    drawingState: MapDrawingState,
    isFilterActive: Boolean,
    onSetDrawingMode: (DrawingMode) -> Unit,
    onUndo: () -> Unit,
    onClearDrawing: () -> Unit,
    onClearFilter: () -> Unit,
    onSaveArea: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Filter Active Indicator ---
        AnimatedVisibility(
            visible = isFilterActive,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Button(
                onClick = onClearFilter,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                elevation = ButtonDefaults.buttonElevation(4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.FilterAltOff, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(8.dp))
                Text("Clear Filter", color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }

        // --- Active Drawing Actions (Undo/Clear/Save) ---
        AnimatedVisibility(
            visible = drawingState.drawingMode != DrawingMode.NONE && drawingState.drawnPoints.isNotEmpty(),
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Undo Button
                SmallFloatingActionButton(
                    onClick = onUndo,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(Icons.Default.Undo, contentDescription = "Undo")
                }

                // Clear Button
                SmallFloatingActionButton(
                    onClick = onClearDrawing,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                }

                // Save Button (Only if valid shape)
                val isValid = when (drawingState.drawingMode) {
                    DrawingMode.POLYGON -> drawingState.drawnPoints.size >= 3
                    DrawingMode.CIRCLE -> drawingState.drawnPoints.size >= 2
                    DrawingMode.POLYLINE -> drawingState.drawnPoints.size >= 2
                    else -> false
                }

                AnimatedVisibility(visible = isValid) {
                    ExtendedFloatingActionButton(
                        onClick = onSaveArea,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = { Icon(Icons.Default.Check, null) },
                        text = { Text("Save Area") }
                    )
                }
            }
        }

        // --- Drawing Tools Palette ---
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Expanded Tools
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(8.dp)
                ) {
                    ToolButton(
                        icon = Icons.Outlined.Hexagon,
                        label = "Polygon",
                        isSelected = drawingState.drawingMode == DrawingMode.POLYGON,
                        onClick = { onSetDrawingMode(DrawingMode.POLYGON); isExpanded = false }
                    )
                    ToolButton(
                        icon = Icons.Outlined.ShowChart,
                        label = "Distance",
                        isSelected = drawingState.drawingMode == DrawingMode.POLYLINE,
                        onClick = { onSetDrawingMode(DrawingMode.POLYLINE); isExpanded = false }
                    )
                    ToolButton(
                        icon = Icons.Outlined.Circle,
                        label = "Circle",
                        isSelected = drawingState.drawingMode == DrawingMode.CIRCLE,
                        onClick = { onSetDrawingMode(DrawingMode.CIRCLE); isExpanded = false }
                    )

                    HorizontalDivider(modifier = Modifier.width(40.dp).padding(vertical = 4.dp))

                    ToolButton(
                        icon = Icons.Default.PanTool,
                        label = "Stop",
                        isSelected = drawingState.drawingMode == DrawingMode.NONE,
                        onClick = { onSetDrawingMode(DrawingMode.NONE); isExpanded = false }
                    )
                }
            }

            // Main Toggle Button
            FloatingActionButton(
                onClick = { isExpanded = !isExpanded },
                containerColor = if (drawingState.drawingMode != DrawingMode.NONE) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface,
                contentColor = if (drawingState.drawingMode != DrawingMode.NONE) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.primary,
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.Edit,
                    contentDescription = "Drawing Tools"
                )
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(end = 8.dp)
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun EnhancedMapSearchBar(
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit,
    onVoiceSearchClick: () -> Unit, // 🟢 معامل جديد للبحث الصوتي
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    // تصميم احترافي عائم مثل تطبيقات الخرائط الكبرى
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(28.dp), clip = false) // ظل قوي
            .clickable { onSearchClick() },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // زر القائمة الجانبية
            IconButton(onClick = { /* فتح القائمة الجانبية */ }) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            // نص البحث
            Text(
                text = stringResource(R.string.search_projects_boreholes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                maxLines = 1
            )

            // 🎤 أيقونة البحث الصوتي
            IconButton(onClick = onVoiceSearchClick) { // 🟢 تفعيل الزر
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Voice Search",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // ⚙️ أيقونة التصفية/الإعدادات
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // صورة الملف الشخصي
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable { onProfileClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun MeasurementInfoOverlay(
    modifier: Modifier = Modifier,
    drawingState: MapDrawingState
) {
    AnimatedVisibility(
        visible = drawingState.drawingMode != DrawingMode.NONE && drawingState.drawnPoints.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
            elevation = CardDefaults.cardElevation(6.dp),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val valueStyle = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val labelStyle = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (drawingState.drawingMode) {
                    DrawingMode.POLYGON, DrawingMode.RECTANGLE -> {
                        val areaHectares = drawingState.area / 10000.0
                        Text(
                            text = String.format(Locale.US, "%.0f m²", drawingState.area),
                            style = valueStyle
                        )
                        Text(
                            text = String.format(Locale.US, "(%.2f ha)", areaHectares),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("TOTAL AREA", style = labelStyle, modifier = Modifier.padding(top = 4.dp))
                    }
                    DrawingMode.POLYLINE -> {
                        val distanceKm = drawingState.totalDistance / 1000.0
                        Text(
                            text = if (drawingState.totalDistance > 1000)
                                String.format(Locale.US, "%.2f km", distanceKm)
                            else
                                String.format(Locale.US, "%.0f m", drawingState.totalDistance),
                            style = valueStyle
                        )
                        Text("TOTAL LENGTH", style = labelStyle, modifier = Modifier.padding(top = 4.dp))
                    }
                    DrawingMode.CIRCLE -> {
                        Text(
                            text = String.format(Locale.US, "%.0f m", drawingState.radius),
                            style = valueStyle
                        )
                        Text("RADIUS", style = labelStyle, modifier = Modifier.padding(top = 4.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "Area: %.0f m²", drawingState.area),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}