package com.example.soillab.strength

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.ui.components.*
import java.text.DecimalFormat



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialStrengthScreen(
    modifier: Modifier = Modifier,
    viewModel: MaterialStrengthViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.material_strength_test)) },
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

            // --- 2. عرض نموذج الإدخال ---
            item {
                StrengthInputForm(uiState, viewModel)
            }


            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateStrength() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate Strength")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated && uiState.calculatedStress != null) {
                item {
                    StrengthResultCard(
                        testType = uiState.testType,
                        result = uiState.calculatedStress!!,
                        unit = uiState.resultUnit
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentedButtonRow(
    modifier: Modifier = Modifier,
    onTestTypeChange: (StrengthTestType) -> Unit,
    selectedType: StrengthTestType
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = selectedType == StrengthTestType.UCS,
            onClick = { onTestTypeChange(StrengthTestType.UCS) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            label = { Text("UCS") }
        )
        SegmentedButton(
            selected = selectedType == StrengthTestType.ITS,
            onClick = { onTestTypeChange(StrengthTestType.ITS) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ,
            label = { Text("ITS") }
        )
    }
}

@Composable
fun StrengthInputForm(
    uiState: MaterialStrengthUiState,
    viewModel: MaterialStrengthViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val title = if (uiState.testType == StrengthTestType.UCS) {
            "UCS Inputs (e.g., D2166)"
        } else {
            "ITS Inputs (e.g., D6931)"
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Diameter",
                value = uiState.sampleDiameter,
                onValueChange = { viewModel.onInputChanged(diameter = it) },
                unit = "mm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Height",
                value = uiState.sampleHeight,
                onValueChange = { viewModel.onInputChanged(height = it) },
                unit = "mm"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Peak Load",
            value = uiState.peakLoad,
            onValueChange = { viewModel.onInputChanged(load = it) },
            unit = "kN"
        )
        // عرض حقل التشوه فقط في حالة UCS
        if (uiState.testType == StrengthTestType.UCS) {
            TitledTextField(
                modifier = Modifier.fillMaxWidth(),
                title = "Deformation at Peak",
                value = uiState.deformationAtPeak,
                onValueChange = { viewModel.onInputChanged(deformation = it) },
                unit = "mm",
                placeholder = "0.0 (for corrected area)"
            )
        }
    }
}


@Composable
fun StrengthResultCard(testType: StrengthTestType, result: Double, unit: String) {
    val df = DecimalFormat("#0.00")
    val formattedResult = df.format(result)
    val title = if (testType == StrengthTestType.UCS) {
        "Unconfined Compressive Strength (UCS)"
    } else {
        "Indirect Tensile Strength (ITS)"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formattedResult,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}