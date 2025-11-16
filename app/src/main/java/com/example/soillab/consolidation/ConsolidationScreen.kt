package com.example.soillab.consolidation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.di.AppViewModelProvider // 🟢 (إضافة)
import com.example.soillab.R // 🟢 (إضافة)
import com.example.soillab.data.ConsolidationData
import com.example.soillab.data.ConsolidationReading
import com.example.soillab.data.ConsolidationResult
import com.example.soillab.ui.components.ExpandableInfoCard // 🟢 (إضافة)
import com.example.soillab.ui.components.ReadOnlyTextField // 🟢 (إضافة)
import com.example.soillab.ui.components.TestInfoSection
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsolidationScreen(
    onNavigateUp: () -> Unit,
    viewModel: ConsolidationViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val report by viewModel.reportState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.consolidation_test_astm_d2435)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.saveReport()
                        onNavigateUp()
                    }) {
                        Icon(Icons.Filled.Done, contentDescription = "Save")
                    }
                }
            )
        },
        floatingActionButton = {
            SmallFloatingActionButton(onClick = { viewModel.addReading() }) {
                Icon(Icons.Default.Add, contentDescription = "Add Reading")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
        ) {
            item {
                TestInfoSection(
                   info = report.testInfo,
                    onInfoChange = { viewModel.onTestInfoChanged(it) } // 🟢 (تصحيح)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                ConsolidationInputCard(
                    data = report.data,
                    onDataChanged = { viewModel.onDataChanged(it) },
                    onReadingChanged = { index, reading ->
                        viewModel.onReadingChanged(index, reading)
                    },
                    onRemoveReading = { index -> viewModel.removeReading(index) }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                Button(
                    onClick = { viewModel.calculate() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.compute)) // 🟢 (تصحيح)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                report.result?.let {
                    ConsolidationResultCard(result = it)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun ConsolidationInputCard(
    data: ConsolidationData,
    onDataChanged: (ConsolidationData) -> Unit,
    onReadingChanged: (Int, ConsolidationReading) -> Unit,
    onRemoveReading: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.sample_parameters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = data.sampleDiameter,
                    onValueChange = { onDataChanged(data.copy(sampleDiameter = it)) },
                    label = { Text(stringResource(R.string.mr_sample_diameter)) }, // 🟢 (تصحيح)
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = data.sampleHeight,
                    onValueChange = { onDataChanged(data.copy(sampleHeight = it)) },
                    label = { Text(stringResource(R.string.mr_sample_height)) }, // 🟢 (تصحيح)
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = data.specificGravity,
                    onValueChange = { onDataChanged(data.copy(specificGravity = it)) },
                    label = { Text(stringResource(R.string.specific_gravity_gs)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = data.initialMoisture,
                    onValueChange = { onDataChanged(data.copy(initialMoisture = it)) },
                    label = { Text(stringResource(R.string.initial_moisture_percent)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = data.finalMoisture,
                onValueChange = { onDataChanged(data.copy(finalMoisture = it)) },
                label = { Text(stringResource(R.string.final_moisture_percent)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(R.string.consolidation_readings),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            data.readings.forEachIndexed { index, reading ->
                ConsolidationReadingInputRow(
                    reading = reading,
                    onReadingChanged = { onReadingChanged(index, it) },
                    onRemoveReading = { onRemoveReading(index) },
                    canRemove = data.readings.size > 1
                )
                if (index < data.readings.size - 1) {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
fun ConsolidationReadingInputRow(
    reading: ConsolidationReading,
    onReadingChanged: (ConsolidationReading) -> Unit,
    onRemoveReading: () -> Unit,
    canRemove: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = reading.pressure,
            onValueChange = { onReadingChanged(reading.copy(pressure = it)) },
            label = { Text(stringResource(R.string.pressure_kpa)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = reading.finalDialReading,
            onValueChange = { onReadingChanged(reading.copy(finalDialReading = it)) },
            label = { Text(stringResource(R.string.final_dial_reading_mm)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        if (canRemove) {
            IconButton(onClick = onRemoveReading) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove Reading",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun ConsolidationResultCard(result: ConsolidationResult) {
    val df = DecimalFormat("#.###")

    ExpandableInfoCard(
        title = stringResource(R.string.analysis_results) // 🟢 (تصحيح)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadOnlyTextField(
                label = stringResource(R.string.initial_void_ratio_e0),
                value = df.format(result.initialVoidRatio),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReadOnlyTextField(
                    label = stringResource(R.string.compression_index_cc),
                    value = df.format(result.compressionIndex),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyTextField(
                    label = stringResource(R.string.recompression_index_cr),
                    value = df.format(result.recompressionIndex),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            ReadOnlyTextField(
                label = stringResource(R.string.preconsolidation_pressure_pc_kpa),
                value = df.format(result.preconsolidationPressure),
                modifier = Modifier.fillMaxWidth()
            )
            // يمكن إضافة رسم بياني e-log(P) هنا
        }
    }
}