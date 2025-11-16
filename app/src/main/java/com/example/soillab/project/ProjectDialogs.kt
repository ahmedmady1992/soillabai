package com.example.soillab.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
 * (تُستخدم في ProjectListScreen)
 */
@Composable
fun AddProjectDialog(
    initialLocation: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, client: String, location: String) -> Unit,
    onGetLocation: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf(initialLocation) }

    // تحديث حقل الموقع إذا تم جلبه عبر GPS
    LaunchedEffect(initialLocation) {
        if (initialLocation.isNotBlank()) {
            location = initialLocation
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(stringResource(R.string.add_new_project), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.client_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.location)) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = onGetLocation) {
                            Icon(
                                Icons.Default.MyLocation,
                                contentDescription = stringResource(R.string.get_gps_location), // (نص جديد مطلوب)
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
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

/**
 * نافذة منبثقة لإضافة "جسّة" جديدة
 * (تُستخدم في ProjectDetailsScreen)
 */
@Composable
fun AddBoreholeDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, depth: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("0.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(stringResource(R.string.add_new_borehole), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.borehole_name_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it },
                    label = { Text(stringResource(R.string.borehole_depth_m_label)) },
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
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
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
    // 🟢 (إصلاح) تعديل المعاملات لتطابق الاستدعاء
    gpsStatus: String,
    initialLatitude: String,
    initialLongitude: String,
    isFetchingLocation: Boolean,
    onGetLocation: () -> Unit,
    onDismiss: () -> Unit,
    // 🟢 (إصلاح) تعديل دالة onConfirm لتطابق الاستدعاء
    onConfirm: (projName: String, client: String, projLoc: String, bhName: String, bhDepth: String, lat: String, lon: String) -> Unit
) {
    // حالة المشروع
    var projName by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var projLoc by remember { mutableStateOf("") } // 🟢 هذا لموقع المشروع (نصي)
    // حالة الجسّة
    var bhName by remember { mutableStateOf("BH-01") } // قيمة افتراضية
    var bhDepth by remember { mutableStateOf("1.5") } // قيمة افتراضية
    // 🟢 (جديد) حالات خطوط الطول والعرض للجسّة
    var lat by remember { mutableStateOf(initialLatitude) }
    var lon by remember { mutableStateOf(initialLongitude) }


    // 🟢 (تعديل) تحديث خطوط الطول والعرض عند جلبها
    LaunchedEffect(initialLatitude, initialLongitude) {
        if (initialLatitude.isNotBlank()) lat = initialLatitude
        if (initialLongitude.isNotBlank()) lon = initialLongitude
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(stringResource(R.string.context_create_project_and_borehole), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // قسم المشروع
                Text(stringResource(R.string.project_details_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Divider(modifier = Modifier.padding(bottom = 8.dp))
                OutlinedTextField(
                    value = projName,
                    onValueChange = { projName = it },
                    label = { Text(stringResource(R.string.project_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text(stringResource(R.string.client_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                OutlinedTextField(
                    value = projLoc,
                    onValueChange = { projLoc = it },
                    // 🟢 (تعديل) توضيح أن هذا حقل نصي
                    label = { Text(stringResource(R.string.project_location_desc)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // قسم الجسّة
                Text(stringResource(R.string.borehole_details_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Divider(modifier = Modifier.padding(bottom = 8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bhName,
                        onValueChange = { bhName = it },
                        label = { Text(stringResource(R.string.borehole_name_label)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next)
                    )
                    OutlinedTextField(
                        value = bhDepth,
                        onValueChange = { bhDepth = it },
                        label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // 🟢 (جديد) حقول خطوط الطول والعرض
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lat,
                        onValueChange = { lat = it },
                        label = { Text(stringResource(R.string.borehole_latitude)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
                    )
                    OutlinedTextField(
                        value = lon,
                        onValueChange = { lon = it },
                        label = { Text(stringResource(R.string.borehole_longitude)) },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done)
                    )
                }
                // 🟢 (جديد) زر وحالة GPS
                Button(
                    onClick = onGetLocation,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    enabled = !isFetchingLocation,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    if (isFetchingLocation) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.get_gps_location))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // 🟢 (إصلاح) استخدام gpsStatus
                    Text(gpsStatus)
                }
                // 🟢 (جديد) عرض حالة الدقة
                if (gpsStatus.isNotBlank() && !isFetchingLocation) {
                    Text(
                        gpsStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(projName, client, projLoc, bhName, bhDepth, lat, lon) },
                enabled = projName.isNotBlank() && bhName.isNotBlank() && bhDepth.toDoubleOrNull() != null
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}