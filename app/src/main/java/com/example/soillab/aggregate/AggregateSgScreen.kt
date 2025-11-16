package com.example.soillab.aggregate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.ui.components.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    modifier: Modifier = Modifier,
    viewModel: AggregateSgViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.agg_sg_test)) },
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
            // --- 1. مبدل نوع الاختبار ---
            item {
                SegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    onTestTypeChange = viewModel::onTestTypeChange,
                    selectedType = uiState.testType
                )
            }

            // --- 2. عرض نموذج الإدخال بناءً على النوع ---
            if (uiState.testType == AggregateTestType.COARSE) {
                item { CoarseSgInputForm(uiState, viewModel) }
            } else {
                item { FineSgInputForm(uiState, viewModel) }
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateSg() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated) {
                item {
                    AggregateSgResultCard(uiState)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentedButtonRow(
    modifier: Modifier = Modifier,
    onTestTypeChange: (AggregateTestType) -> Unit,
    selectedType: AggregateTestType
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = selectedType == AggregateTestType.COARSE,
            onClick = { onTestTypeChange(AggregateTestType.COARSE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text("Coarse Agg. (C127)")
        }
        SegmentedButton(
            selected = selectedType == AggregateTestType.FINE,
            onClick = { onTestTypeChange(AggregateTestType.FINE) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text("Fine Agg. (C128)")
        }
    }
}

@Composable
fun CoarseSgInputForm(
    uiState: AggregateSgUiState,
    viewModel: AggregateSgViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Coarse Aggregate Inputs (ASTM C127)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of Oven-Dry Sample (A)",
            value = uiState.coarseDryMass,
            onValueChange = { viewModel.onCoarseInputChanged(it, uiState.coarseSsdMass, uiState.coarseSubmergedMass) },
            unit = "g"
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of SSD Sample (B)",
            value = uiState.coarseSsdMass,
            onValueChange = { viewModel.onCoarseInputChanged(uiState.coarseDryMass, it, uiState.coarseSubmergedMass) },
            unit = "g"
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of Saturated Sample in Water (C)",
            value = uiState.coarseSubmergedMass,
            onValueChange = { viewModel.onCoarseInputChanged(uiState.coarseDryMass, uiState.coarseSsdMass, it) },
            unit = "g"
        )
    }
}

@Composable
fun FineSgInputForm(
    uiState: AggregateSgUiState,
    viewModel: AggregateSgViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Fine Aggregate Inputs (ASTM C128)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of Oven-Dry Sample (A)",
            value = uiState.fineDryMass,
            onValueChange = { viewModel.onFineInputChanged(it, uiState.pycnometerWaterMass, uiState.pycnometerSampleWaterMass, uiState.fineSsdMass) },
            unit = "g"
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of Pycnometer + Water (B)",
            value = uiState.pycnometerWaterMass,
            onValueChange = { viewModel.onFineInputChanged(uiState.fineDryMass, it, uiState.pycnometerSampleWaterMass, uiState.fineSsdMass) },
            unit = "g"
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of Pycnometer + Sample + Water (C)",
            value = uiState.pycnometerSampleWaterMass,
            onValueChange = { viewModel.onFineInputChanged(uiState.fineDryMass, uiState.pycnometerWaterMass, it, uiState.fineSsdMass) },
            unit = "g"
        )
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Mass of SSD Sample (S)",
            value = uiState.fineSsdMass,
            onValueChange = { viewModel.onFineInputChanged(uiState.fineDryMass, uiState.pycnometerWaterMass, uiState.pycnometerSampleWaterMass, it) },
            unit = "g"
        )
    }
}

@Composable
fun AggregateSgResultCard(uiState: AggregateSgUiState) {
    val df2 = DecimalFormat("#0.00")
    val df3 = DecimalFormat("#0.000")

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Calculated Results",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(16.dp))

            // عرض النتائج في صفوف
            ResultRow(label = "Bulk Specific Gravity (Dry)", value = uiState.bulkDryGs, formatter = df3)
            ResultRow(label = "Bulk Specific Gravity (SSD)", value = uiState.bulkSsdGs, formatter = df3)
            ResultRow(label = "Apparent Specific Gravity", value = uiState.apparentGs, formatter = df3)
            ResultRow(label = "Absorption (%)", value = uiState.absorption, formatter = df2, isPercentage = true)
        }
    }
}

@Composable
private fun ResultRow(label: String, value: Double?, formatter: DecimalFormat, isPercentage: Boolean = false) {
    val displayValue = if (value == null) {
        "N/A"
    } else {
        formatter.format(value) + if (isPercentage) "%" else ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(text = displayValue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}