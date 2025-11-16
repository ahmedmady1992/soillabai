package com.example.soillab.triaxial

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
// 🟢 (تصحيح) استيراد TriaxialTestData بدلاً من TriaxialData
import com.example.soillab.data.TriaxialTestData
import com.example.soillab.data.TriaxialTestReport
import com.example.soillab.data.TriaxialSpecimenPoint
import com.example.soillab.data.TriaxialTestResult
import com.example.soillab.ui.components.ExpandableInfoCard // 🟢 (إضافة)
import com.example.soillab.ui.components.ReadOnlyTextField // 🟢 (إضافة)
import com.example.soillab.ui.components.TestInfoSection
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialScreen(
    onNavigateUp: () -> Unit,
    viewModel: TriaxialViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val report by viewModel.reportState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.triaxial_test_astm_d2850)) },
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
            SmallFloatingActionButton(onClick = { viewModel.addSpecimen() }) {
                Icon(Icons.Default.Add, contentDescription = "Add Specimen")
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
                TriaxialInputCard(
                    data = report.data,
                    onDataChanged = { viewModel.onDataChanged(it) },
                    onSpecimenChanged = { index, specimen ->
                        viewModel.onSpecimenChanged(index, specimen)
                    },
                    onRemoveSpecimen = { viewModel.removeSpecimen(it) }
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
                    TriaxialResultCard(result = it)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun TriaxialInputCard(
    data: TriaxialTestData,
    onDataChanged: (TriaxialTestData) -> Unit,
    onSpecimenChanged: (Int, TriaxialSpecimenPoint) -> Unit,
    onRemoveSpecimen: (TriaxialSpecimenPoint) -> Unit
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
            Divider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(R.string.specimen_data),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            data.specimens.forEachIndexed { index, specimen ->
                TriaxialSpecimenInputRow(
                    specimen = specimen,
                    onSpecimenChanged = { onSpecimenChanged(index, it) },
                    onRemoveSpecimen = { onRemoveSpecimen(specimen) },
                    canRemove = data.specimens.size > 1
                )
                if (index < data.specimens.size - 1) {
                    Divider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
fun TriaxialSpecimenInputRow(
    specimen: TriaxialSpecimenPoint,
    onSpecimenChanged: (TriaxialSpecimenPoint) -> Unit,
    onRemoveSpecimen: () -> Unit,
    canRemove: Boolean
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "${stringResource(R.string.specimen)} ${specimen.id}",
                style = MaterialTheme.typography.titleSmall
            )
            if (canRemove) {
                IconButton(onClick = onRemoveSpecimen) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Remove Specimen",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = specimen.confiningStress,
                onValueChange = { onSpecimenChanged(specimen.copy(confiningStress = it)) },
                label = { Text(stringResource(R.string.confining_stress_s3_kpa)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = specimen.deviatorStress,
                onValueChange = { onSpecimenChanged(specimen.copy(deviatorStress = it)) },
                label = { Text(stringResource(R.string.deviator_stress_ds_kpa)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}


@Composable
fun TriaxialResultCard(result: TriaxialTestResult) {
    val df = DecimalFormat("#.##")

    ExpandableInfoCard(
        title = stringResource(R.string.analysis_results) // 🟢 (تصحيح)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.uu_strength_parameters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReadOnlyTextField(
                    label = stringResource(R.string.cohesion_c_kpa),
                    value = df.format(result.cohesion),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyTextField(
                    label = stringResource(R.string.friction_angle_phi_degrees),
                    value = df.format(result.frictionAngle),
                    modifier = Modifier.weight(1f)
                )
            }
            // يمكن إضافة رسم بياني لدائرة مور هنا لاحقاً
        }
    }
}