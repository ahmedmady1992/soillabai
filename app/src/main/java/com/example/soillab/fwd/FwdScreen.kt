package com.example.soillab.fwd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    viewModel: FwdViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(), // للتوافق إذا أردت إضافة Linker
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { snackbarHostState.showSnackbar("Operation Update") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.fwd_title)) },
                navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                actions = { IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = "Save") } }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TestInfoSection(
                    info = uiState.testInfo,
                    onInfoChange = viewModel::onTestInfoChange,
                    isEnabled = true
                )
            }

            // Fixed parameters
            item {
                DataPanel("Test Configuration") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 🟢 استخدام المسارات الصحيحة للمتغيرات
                        NeuralInput(
                            value = uiState.data.plateRadius,
                            onValueChange = viewModel::onRadiusChange,
                            label = "Plate Radius (mm)",
                            modifier = Modifier.weight(1f)
                        )
                        NeuralInput(
                            value = uiState.data.appliedLoad,
                            onValueChange = viewModel::onLoadChange,
                            label = "Load (kN)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Text("Deflection Sensors (microns)", style = MaterialTheme.typography.titleMedium) }

            // 🟢 استخدام readings بدلاً من sensorReadings
            itemsIndexed(uiState.readings) { index, reading ->
                FwdSensorRow(
                    index = index,
                    reading = reading,
                    onUpdate = { viewModel.updateReading(index, it) }
                )
            }

            item {
                Button(
                    onClick = viewModel::calculate,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Calculate Modulus") }
            }

            if (uiState.result != null) {
                item {
                    DataPanel("Results") {
                        ResultDisplay(
                            title = "Surface Modulus (E0)",
                            value = "${String.format(Locale.US, "%.1f", uiState.result!!.elasticModulus)} MPa",
                            isPrimary = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FwdSensorRow(
    index: Int,
    reading: FwdSensorReading, // 🟢 استخدام الكلاس الصحيح
    onUpdate: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "D$index (${reading.offsetMm} mm):",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(100.dp)
        )
        OutlinedTextField(
            value = reading.deflectionMicrons,
            onValueChange = onUpdate,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Deflection") },
            singleLine = true
        )
    }
}