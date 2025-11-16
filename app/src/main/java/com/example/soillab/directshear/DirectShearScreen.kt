package com.example.soillab.directshear

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.di.AppViewModelProvider // 🟢 (إضافة)
import com.example.soillab.R // 🟢 (إضافة)
import com.example.soillab.data.DirectShearData
import com.example.soillab.data.DirectShearReport
import com.example.soillab.data.DirectShearSpecimenPoint

import com.example.soillab.data.DirectShearResult // 🟢 (إضافة)
import com.example.soillab.ui.components.ExpandableInfoCard // 🟢 (إضافة)
import com.example.soillab.ui.components.ReadOnlyTextField // 🟢 (إضافة)
import java.text.DecimalFormat
import com.example.soillab.ui.components.TestInfoSection // 🟢 (إضافة وتصحيح الاسم)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectShearScreen(
    onNavigateUp: () -> Unit,
    viewModel: DirectShearViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val report by viewModel.reportState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.direct_shear_test_astm_d3080)) },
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
                DirectShearInputCard(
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
                    DirectShearResultCard(result = it)
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun DirectShearInputCard(
    data: DirectShearData,
    onDataChanged: (DirectShearData) -> Unit,
    onSpecimenChanged: (Int, DirectShearSpecimenPoint) -> Unit,
    onRemoveSpecimen: (DirectShearSpecimenPoint) -> Unit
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
            // حقول لقطر العينة، ارتفاعها، إلخ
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
            // يمكن إضافة المزيد من الخيارات مثل نوع العينة (مقلقل أو غير مقلقل)
            Spacer(modifier = Modifier.height(16.dp))
            Divider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(R.string.specimen_data),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // قائمة العينات
            data.specimens.forEachIndexed { index, specimen ->
                SpecimenInputRow(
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
fun SpecimenInputRow(
    specimen: DirectShearSpecimenPoint,
    onSpecimenChanged: (DirectShearSpecimenPoint) -> Unit,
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
                value = specimen.normalStress,
                onValueChange = { onSpecimenChanged(specimen.copy(normalStress = it)) },
                label = { Text(stringResource(R.string.normal_stress_kpa)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = specimen.peakShearStress,
                onValueChange = { onSpecimenChanged(specimen.copy(peakShearStress = it)) },
                label = { Text(stringResource(R.string.peak_shear_stress_kpa)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = specimen.residualShearStress,
            onValueChange = { onSpecimenChanged(specimen.copy(residualShearStress = it)) },
            label = { Text(stringResource(R.string.residual_shear_stress_kpa_optional)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun DirectShearResultCard(result: DirectShearResult) {
    val df = DecimalFormat("#.##")

    ExpandableInfoCard(
        title = stringResource(R.string.analysis_results) // 🟢 (تصحيح)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.peak_strength_parameters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ReadOnlyTextField(
                    label = stringResource(R.string.peak_cohesion_c_kpa),
                    value = df.format(result.peakCohesion),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyTextField(
                    label = stringResource(R.string.peak_friction_angle_phi_degrees),
                    value = df.format(result.peakFrictionAngle),
                    modifier = Modifier.weight(1f)
                )
            }

            if (result.residualCohesion != null && result.residualFrictionAngle != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Divider()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    stringResource(R.string.residual_strength_parameters),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ReadOnlyTextField(
                        label = stringResource(R.string.residual_cohesion_cr_kpa),
                        value = df.format(result.residualCohesion),
                        modifier = Modifier.weight(1f)
                    )
                    ReadOnlyTextField(
                        label = stringResource(R.string.residual_friction_angle_phir_degrees),
                        value = df.format(result.residualFrictionAngle),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // يمكن إضافة رسم بياني هنا لاحقاً باستخدام result.peakRegressionPoints
        }
    }
}