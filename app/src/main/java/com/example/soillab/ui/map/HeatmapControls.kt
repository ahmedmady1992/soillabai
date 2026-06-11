package com.example.soillab.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import com.example.soillab.ui.components.LockedProFeatureOverlay
import java.util.Locale

@Composable
fun HeatmapSettingsDialog(
    isEnabled: Boolean,
    currentRadius: Int,
    currentOpacity: Double,
    currentCriterion: HeatmapCriterion,
    isPro: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onOpacityChange: (Double) -> Unit,
    onCriterionChange: (HeatmapCriterion) -> Unit,
    onUpgradeClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.heatmap_settings_drawer)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Main Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Show Heatmap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onEnabledChange
                    )
                }

                HorizontalDivider()

                // Analysis Criterion
                Column {
                    Text(
                        "Analysis Criterion",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    HeatmapCriterion.entries.forEach { criterion ->
                        val isLocked = false
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLocked) { onCriterionChange(criterion) }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = currentCriterion == criterion,
                                onClick = { onCriterionChange(criterion) },
                                enabled = !isLocked
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(criterion.labelResId),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isLocked) Color.Gray else Color.Unspecified
                            )
                            if (isLocked) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    
                    if (false) { // No longer showing upgrade prompt
                        Spacer(Modifier.height(8.dp))
                        LockedProFeatureOverlay(
                            label = "Geotechnical Layers",
                            onUpgradeClick = onUpgradeClick
                        )
                    }
                }

                HorizontalDivider()

                // Radius Control
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BlurOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.radius_label), style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(
                            "$currentRadius px",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = currentRadius.toFloat().coerceIn(10f, 50f),
                        onValueChange = { onRadiusChange(it.toInt()) },
                        valueRange = 10f..50f,
                        steps = 7
                    )
                }

                HorizontalDivider()

                // Opacity Control
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Opacity, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.opacity_label), style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(
                            String.format(Locale.US, "%.0f%%", currentOpacity * 100),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = currentOpacity.toFloat(),
                        onValueChange = { onOpacityChange(it.toDouble()) },
                        valueRange = 0.1f..1.0f,
                        steps = 9
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.done))
            }
        }
    )
}
