package com.example.soillab.hydrometer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.ui.components.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrometerScreen(
    modifier: Modifier = Modifier,
    viewModel: HydrometerViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.hydrometer_analysis)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearData() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Data")
                    }
                    IconButton(onClick = { /* Save action */ }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Report")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- 1. قسم الإعداد الأولي ---
            item {
                Text(
                    text = "1. Test Setup",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Soil Weight (Ws)",
                        value = uiState.soilWeight,
                        onValueChange = viewModel::onSoilWeightChange,
                        unit = "g"
                    )
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Specific Gravity (Gs)",
                        value = uiState.specificGravity,
                        onValueChange = viewModel::onSpecificGravityChange
                    )
                }
            }
            item {
                Text(
                    text = "Corrections",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Meniscus (Cm)",
                        value = uiState.meniscusCorrection,
                        onValueChange = viewModel::onMeniscusCorrectionChange
                    )
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Zero (Cz)",
                        value = uiState.zeroCorrection,
                        onValueChange = viewModel::onZeroCorrectionChange
                    )
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Dispersing (Cd)",
                        value = uiState.dispersingAgentCorrection,
                        onValueChange = viewModel::onDispersingAgentCorrectionChange
                    )
                }
            }

            // --- 2. قسم القراءات ---
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "2. Hydrometer Readings",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.addReading() }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Reading")
                    }
                }
            }

            // رؤوس جدول القراءات
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Time (min)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Reading (R)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Temp (°C)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(40.dp)) // For delete icon
                }
            }

            // قائمة القراءات الديناميكية
            items(uiState.readings, key = { it.id }) { reading ->
                HydrometerReadingInputRow(
                    reading = reading,
                    onValueChange = { time, r, temp ->
                        viewModel.onReadingChanged(reading.id, time, r, temp)
                    },
                    onDelete = { viewModel.removeReading(reading.id) }
                )
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateResults() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate Results")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated) {
                item {
                    Text(
                        text = "3. Calculated Results",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                item { ResultsHeader(headers = listOf("Time", "D (mm)", "% Finer")) }
                items(uiState.results) { result ->
                    HydrometerResultRow(result = result)
                }
            }
        }
    }
}

@Composable
fun HydrometerReadingInputRow(
    reading: HydrometerReading,
    onValueChange: (String, String, String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = reading.elapsedTime,
            onValueChange = { onValueChange(it, reading.hydrometerReading, reading.temperature) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = reading.hydrometerReading,
            onValueChange = { onValueChange(reading.elapsedTime, it, reading.temperature) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = reading.temperature,
            onValueChange = { onValueChange(reading.elapsedTime, reading.hydrometerReading, it) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Delete Reading")
        }
    }
}

@Composable
fun HydrometerResultRow(result: HydrometerResult) {
    val df3 = DecimalFormat("#0.000")
    val df2 = DecimalFormat("#0.00")
    val df1 = DecimalFormat("#0.0")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = df1.format(result.reading.elapsedTime.toDoubleOrNull() ?: 0.0), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df3.format(result.particleDiameter), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df2.format(result.percentFiner), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}