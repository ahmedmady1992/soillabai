package com.example.soillab.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.MapStyle // 🟢 الاستيراد الصحيح للـ Enum

@Composable
fun MapSearchBar(
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, RoundedCornerShape(28.dp))
            .clickable { onSearchClick() },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = stringResource(R.string.search_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { onProfileClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun MapOverlayControls(
    modifier: Modifier = Modifier,
    uiState: DashboardUiState,
    onMapStyleChange: (MapStyle) -> Unit,
    onToggleHeatmap: () -> Unit,
    onToggle3D: () -> Unit,
    onRequestLocation: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 8.dp,
            modifier = Modifier.width(56.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                MapToolButton(
                    icon = if (uiState.is3dMode) Icons.Default.ViewInAr else Icons.Outlined.ViewInAr,
                    isActive = uiState.is3dMode,
                    onClick = onToggle3D,
                    contentDescription = "Toggle 3D Buildings"
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp))

                MapToolButton(
                    icon = Icons.Default.Whatshot,
                    isActive = uiState.isHeatmapEnabled,
                    onClick = onToggleHeatmap,
                    contentDescription = "Toggle Heatmap"
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp))

                var showLayersMenu by remember { mutableStateOf(false) }
                Box {
                    MapToolButton(
                        icon = Icons.Default.Layers,
                        onClick = { showLayersMenu = true },
                        contentDescription = "Map Layers"
                    )

                    DropdownMenu(
                        expanded = showLayersMenu,
                        onDismissRequest = { showLayersMenu = false },
                        offset = androidx.compose.ui.unit.DpOffset((-140).dp, 0.dp),
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        // 🟢 الآن القيم (STANDARD, SATELLITE...) ستعمل بشكل صحيح لأننا استوردنا الـ Enum
                        DropdownMenuItem(
                            text = { Text("Standard") },
                            onClick = { onMapStyleChange(MapStyle.STANDARD); showLayersMenu = false },
                            leadingIcon = { Icon(Icons.Default.Map, null) },
                            trailingIcon = { if (uiState.mapStyle == MapStyle.STANDARD) Icon(Icons.Default.Check, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Satellite") },
                            onClick = { onMapStyleChange(MapStyle.SATELLITE); showLayersMenu = false },
                            leadingIcon = { Icon(Icons.Default.Satellite, null) },
                            trailingIcon = { if (uiState.mapStyle == MapStyle.SATELLITE) Icon(Icons.Default.Check, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Terrain") },
                            onClick = { onMapStyleChange(MapStyle.TERRAIN); showLayersMenu = false },
                            leadingIcon = { Icon(Icons.Default.Terrain, null) },
                            trailingIcon = { if (uiState.mapStyle == MapStyle.TERRAIN) Icon(Icons.Default.Check, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Hybrid") },
                            onClick = { onMapStyleChange(MapStyle.HYBRID); showLayersMenu = false },
                            leadingIcon = { Icon(Icons.Default.Public, null) },
                            trailingIcon = { if (uiState.mapStyle == MapStyle.HYBRID) Icon(Icons.Default.Check, null) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onRequestLocation,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(56.dp),
            elevation = FloatingActionButtonDefaults.elevation(8.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "My Location")
        }
    }
}

@Composable
private fun MapToolButton(
    icon: ImageVector,
    isActive: Boolean = false,
    onClick: () -> Unit,
    contentDescription: String? = null
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp)
        )
    }
}