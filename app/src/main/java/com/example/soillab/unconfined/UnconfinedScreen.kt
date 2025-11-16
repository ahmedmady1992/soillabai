package com.example.soillab.unconfined

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.di.AppViewModelProvider // 🟢 (إضافة)
import com.example.soillab.R // 🟢 (إضافة)
import com.example.soillab.data.UnconfinedTestData
import com.example.soillab.data.UnconfinedTestReport
import com.example.soillab.data.UnconfinedTestResult
import com.example.soillab.ui.components.ExpandableInfoCard // 🟢 (إضافة)
import com.example.soillab.ui.components.ReadOnlyTextField // 🟢 (إضافة)
import com.example.soillab.ui.components.TestInfoSection
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnconfinedScreen(
    onNavigateUp: () -> Unit,
    viewModel: UnconfinedViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val report by viewModel.reportState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.unconfined_compression_test_astm_d2166)) },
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
                    onInfoChange = { viewModel.onTestInfoChanged(it) } ,
                    // 🟢 (تصحيح)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                UnconfinedInputCard(
                    data = report.data,
                    onDataChanged = { viewModel.onDataChanged(it) }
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
                    UnconfinedResultCard(result = it)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun UnconfinedInputCard(
    data: UnconfinedTestData,
    onDataChanged: (UnconfinedTestData) -> Unit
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
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                stringResource(R.string.test_readings),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = data.peakLoad,
                    onValueChange = { onDataChanged(data.copy(peakLoad = it)) },
                    label = { Text(stringResource(R.string.peak_load_n)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = data.strainAtFailure,
                    onValueChange = { onDataChanged(data.copy(strainAtFailure = it)) },
                    label = { Text(stringResource(R.string.strain_at_failure_percent)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun UnconfinedResultCard(result: UnconfinedTestResult) {
    val df = DecimalFormat("#.##")
    val df_sci = DecimalFormat("0.00E0")

    ExpandableInfoCard(
        title = stringResource(R.string.analysis_results) // 🟢 (تصحيح)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.calculated_results),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReadOnlyTextField(
                    label = stringResource(R.string.initial_area_m2),
                    value = df_sci.format(result.sampleArea),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyTextField(
                    label = stringResource(R.string.corrected_area_m2),
                    value = df_sci.format(result.correctedArea),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(R.string.strength_parameters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReadOnlyTextField(
                    label = stringResource(R.string.unconfined_compressive_strength_qu_kpa),
                    value = df.format(result.unconfinedCompressiveStrength),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyTextField(
                    label = stringResource(R.string.shear_strength_su_kpa),
                    value = df.format(result.shearStrength),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}