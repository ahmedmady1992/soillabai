package com.example.soillab.ui.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.soillab.R

enum class ExportFormat { KML, KMZ, GEOJSON, CSV }

@Composable
fun ExportMapDialog(
    onDismiss: () -> Unit,
    onExport: (ExportFormat, Boolean, Boolean) -> Unit // format, includeBoreholes, includeAreas
) {
    var selectedFormat by remember { mutableStateOf(ExportFormat.KML) }
    var includeBoreholes by remember { mutableStateOf(true) }
    var includeAreas by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Share, contentDescription = null) },
        title = { Text(stringResource(R.string.export_map_data_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // تنسيق الملف
                Column {
                    Text(stringResource(R.string.select_format), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormatChip(
                            format = ExportFormat.KML,
                            selected = selectedFormat == ExportFormat.KML,
                            onSelect = { selectedFormat = it }
                        )
                        FormatChip(
                            format = ExportFormat.KMZ,
                            selected = selectedFormat == ExportFormat.KMZ,
                            onSelect = { selectedFormat = it }
                        )
                        FormatChip(
                            format = ExportFormat.GEOJSON,
                            selected = selectedFormat == ExportFormat.GEOJSON,
                            onSelect = { selectedFormat = it }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // 🟢 تم التصحيح: وضعنا الشريحة داخل Row لتوفير RowScope
                    Row(modifier = Modifier.fillMaxWidth()) {
                        FormatChip(
                            format = ExportFormat.CSV,
                            selected = selectedFormat == ExportFormat.CSV,
                            onSelect = { selectedFormat = it }
                        )
                    }
                }

                HorizontalDivider()

                // اختيار البيانات
                Column {
                    Text(stringResource(R.string.include_data), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { includeBoreholes = !includeBoreholes },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = includeBoreholes, onCheckedChange = { includeBoreholes = it })
                        Text(stringResource(R.string.boreholes_tests), style = MaterialTheme.typography.bodyMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { includeAreas = !includeAreas },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = includeAreas, onCheckedChange = { includeAreas = it })
                        Text(stringResource(R.string.saved_areas_polygons), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onExport(selectedFormat, includeBoreholes, includeAreas) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.export_file_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun RowScope.FormatChip(
    format: ExportFormat,
    selected: Boolean,
    onSelect: (ExportFormat) -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = { onSelect(format) },
        label = { Text(format.name, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp)) }
        } else null,
        modifier = Modifier.weight(1f) // يتطلب RowScope
    )
}