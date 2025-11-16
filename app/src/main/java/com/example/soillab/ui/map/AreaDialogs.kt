package com.example.soillab.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.components.NeuralInput

@Composable
fun NameAreaDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val isNameValid = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.name_area_title)) },
        text = {
            NeuralInput(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.area_name_label),
                keyboardType = KeyboardType.Text
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = isNameValid
            ) {
                Text(stringResource(R.string.save_and_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun EditAreaDialog(
    area: NamedArea,
    onDismiss: () -> Unit,
    onUpdateName: (name: String) -> Unit
) {
    var name by remember { mutableStateOf(area.name) }
    val isNameValid = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_area_title)) },
        text = {
            NeuralInput(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.area_name_label),
                keyboardType = KeyboardType.Text
            )
        },
        confirmButton = {
            Button(
                onClick = { onUpdateName(name) },
                enabled = isNameValid && name != area.name
            ) {
                Text(stringResource(R.string.save_changes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun ManageAreaDialog(
    area: NamedArea,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Build, contentDescription = null) },
        title = { Text(area.name) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.manage_area_prompt))
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.edit_name))
                }

                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.delete))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun DeleteAreaConfirmationDialog(
    areaName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_area_title)) },
        text = {
            Text(stringResource(R.string.delete_area_confirmation_message, areaName))
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun AreaInfoDialog(
    area: NamedArea,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(area.name) },
        text = {
            Column {
                Text(
                    text = "المساحة:",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = String.format("%.2f متر مربع", area.areaHectares * 10000),
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 18.sp
                )
                if (area.areaHectares > 0.1) {
                    Text(
                        text = String.format("(%.4f هكتار)", area.areaHectares),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}