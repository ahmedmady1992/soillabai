package com.example.soillab.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.Project
import com.example.soillab.ui.components.NeuralInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateBoreholeDialog(
    lat: Double,
    lng: Double,
    projects: List<Project>, // قائمة المشاريع لاختيار المشروع
    onDismiss: () -> Unit,
    onConfirm: (name: String, projectId: String) -> Unit
) {
    var name by remember { mutableStateOf("BH-${System.currentTimeMillis() % 1000}") }
    var selectedProject by remember { mutableStateOf<Project?>(projects.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Borehole") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Location: ${String.format("%.5f, %.5f", lat, lng)}")

                NeuralInput(
                    value = name,
                    onValueChange = { name = it },
                    label = "Borehole Name"
                )

                // قائمة منسدلة لاختيار المشروع
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedProject?.name ?: "Select Project",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Project") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        projects.forEach { project ->
                            DropdownMenuItem(
                                text = { Text(project.name) },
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
                onClick = {
                    selectedProject?.let { project ->
                        onConfirm(name, project.id)
                    }
                },
                enabled = name.isNotBlank() && selectedProject != null
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}