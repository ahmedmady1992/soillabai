package com.example.soillab.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R

/**
 * نافذة منبثقة لإضافة "مشروع" جديد
 */
@Composable
fun AddProjectDialog(
    initialLocation: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, client: String, location: String) -> Unit,
    onGetLocation: () -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(initialLocation) }

    // تحديث حقل الموقع إذا تغير (مثلاً تم جلبه من GPS)
    LaunchedEffect(initialLocation) {
        if (initialLocation.isNotBlank()) {
            location = initialLocation
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.add_new_project)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.client_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.location)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = onGetLocation) {
                            Icon(
                                Icons.Default.MyLocation,
                                contentDescription = stringResource(R.string.get_gps_location),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, client, location) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * نافذة منبثقة لإضافة "جسّة" جديدة
 */
@Composable
fun AddBoreholeDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, depth: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.add_new_borehole)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.borehole_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it },
                    label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, depth) },
                enabled = name.isNotBlank() && depth.toDoubleOrNull() != null
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * نافذة منبثقة مدمجة لإنشاء "مشروع" و "جسّة" معاً
 * (تُستخدم في BoreholeContextSelector)
 */
@Composable
fun AddProjectAndBoreholeDialog(
    gpsStatus: String = "",
    initialLatitude: String = "",
    initialLongitude: String = "",
    isFetchingLocation: Boolean = false,
    onGetLocation: () -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (projName: String, client: String, projLoc: String, bhName: String, bhDepth: String, lat: String, lon: String) -> Unit
) {
    // Project Fields
    var projName by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var projLoc by remember { mutableStateOf("") }

    // Borehole Fields
    var bhName by remember { mutableStateOf("BH-01") }
    var bhDepth by remember { mutableStateOf("1.5") }
    var lat by remember { mutableStateOf(initialLatitude) }
    var lon by remember { mutableStateOf(initialLongitude) }

    LaunchedEffect(initialLatitude, initialLongitude) {
        if (initialLatitude.isNotBlank()) lat = initialLatitude
        if (initialLongitude.isNotBlank()) lon = initialLongitude
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.context_create_project_and_borehole)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // --- Project Section ---
                Text(stringResource(R.string.project_details_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = projName,
                    onValueChange = { projName = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.client_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = projLoc,
                    onValueChange = { projLoc = it },
                    label = { Text(stringResource(R.string.project_location_desc)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                // --- Borehole Section ---
                Text(stringResource(R.string.borehole_details_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bhName,
                        onValueChange = { bhName = it },
                        label = { Text(stringResource(R.string.borehole_name_label)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bhDepth,
                        onValueChange = { bhDepth = it },
                        label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // GPS Coordinates
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lat,
                        onValueChange = { lat = it },
                        label = { Text("Lat") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = lon,
                        onValueChange = { lon = it },
                        label = { Text("Lon") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }

                // GPS Button
                Button(
                    onClick = onGetLocation,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    enabled = !isFetchingLocation,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    if (isFetchingLocation) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Fetching...")
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (gpsStatus.isBlank()) stringResource(R.string.get_gps_location) else gpsStatus)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(projName, client, projLoc, bhName, bhDepth, lat, lon) },
                enabled = projName.isNotBlank() && bhName.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}