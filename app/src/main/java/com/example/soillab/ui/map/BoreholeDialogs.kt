package com.example.soillab.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import com.example.soillab.project.Project
import com.example.soillab.ui.components.NeuralInput
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBoreholeDialog(
    lat: Double,
    lng: Double,
    projects: List<Project>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, projectId: String) -> Unit
) {
    var name by remember { mutableStateOf("BH-${System.currentTimeMillis() % 1000}") }
    var selectedProject by remember { mutableStateOf<Project?>(projects.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_new_borehole_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "${stringResource(R.string.location_label)}: ${String.format(Locale.US, "%.5f, %.5f", lat, lng)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                NeuralInput(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.borehole_name_placeholder)
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedProject?.projectName ?: stringResource(R.string.select_project),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.project_label)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        projects.forEach { project ->
                            DropdownMenuItem(
                                text = { Text(project.projectName) },
                                onClick = {
                                    selectedProject = project
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedProject?.let { onConfirm(name, it.id.toString()) } },
                enabled = name.isNotBlank() && selectedProject != null
            ) {
                Text(stringResource(R.string.create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
