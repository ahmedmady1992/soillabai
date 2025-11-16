package com.example.soillab.ui.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.project.NamedArea
import com.example.soillab.ui.components.NeuralInput
import java.util.Locale

@Composable
fun NameAreaDialog(onDismiss: () -> Unit, onConfirm: (name: String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.name_area_title)) },
        text = { NeuralInput(value = name, onValueChange = { name = it }, label = stringResource(R.string.area_name_label), keyboardType = KeyboardType.Text) },
        confirmButton = { Button(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save_and_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun AreaInfoDialog(area: NamedArea, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(area.name) },
        text = {
            Column {
                Text("Area:", style = MaterialTheme.typography.labelMedium)
                Text(String.format(Locale.US, "%.2f m²", area.areaHectares * 10000), style = MaterialTheme.typography.bodyLarge, fontSize = 18.sp)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}