package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.project.Borehole // Corrected import
import java.util.Locale

@Composable
fun BoreholeInfoCard(
    borehole: Borehole,
    isEditing: Boolean,
    onSave: (name: String, depth: String, lat: String, lon: String) -> Unit
) {
    // حالات محلية لتخزين القيم أثناء التعديل
    var name by remember(borehole.boreholeName) { mutableStateOf(borehole.boreholeName) } // Corrected borehole.name
    var depth by remember(borehole.depth) { mutableStateOf(borehole.depth?.toString() ?: "") } // Added null check and default
    var lat by remember(borehole.latitude) { mutableStateOf(borehole.latitude?.toString() ?: "") } // Added null check and default
    var lon by remember(borehole.longitude) { mutableStateOf(borehole.longitude?.toString() ?: "") } // Added null check and default

    // تحديث القيم عند تغيير الجسّة أو إلغاء التعديل
    LaunchedEffect(isEditing, borehole) {
        if (!isEditing) {
            name = borehole.boreholeName // Corrected borehole.name
            depth = borehole.depth?.toString() ?: "" // Added null check and default
            lat = borehole.latitude?.toString() ?: "" // Added null check and default
            lon = borehole.longitude?.toString() ?: "" // Added null check and default
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isEditing) {
                // --- وضع التعديل ---
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Borehole Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = depth,
                        onValueChange = { depth = it },
                        label = { Text("Depth (m)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lat,
                        onValueChange = { lat = it },
                        label = { Text("Latitude") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = lon,
                        onValueChange = { lon = it },
                        label = { Text("Longitude") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        singleLine = true
                    )
                }

                Button(
                    onClick = { onSave(name, depth, lat, lon) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Changes")
                }

            } else {
                // --- وضع العرض ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = borehole.boreholeName, // Corrected borehole.name
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Depth: ${borehole.depth} m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // أيقونة الموقع
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${String.format(Locale.US, "%.4f", borehole.latitude)}, ${String.format(Locale.US, "%.4f", borehole.longitude)}", // Added Locale.US
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}