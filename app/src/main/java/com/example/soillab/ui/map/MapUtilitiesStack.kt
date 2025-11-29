package com.example.soillab.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MapUtilitiesStack(
    modifier: Modifier = Modifier,
    is3dMode: Boolean,
    onMapStyleChange: () -> Unit,
    onToggle3D: () -> Unit,
    onOfflineMapsClick: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FloatingActionButton(
            onClick = onMapStyleChange,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(Icons.Default.Layers, contentDescription = "Change Map Style")
        }
        FloatingActionButton(
            onClick = onToggle3D,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(Icons.Default.ViewInAr, contentDescription = "Toggle 3D")
        }
        FloatingActionButton(
            onClick = onOfflineMapsClick,
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = FloatingActionButtonDefaults.elevation(4.dp)
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = "Offline Maps")
        }
    }
}
