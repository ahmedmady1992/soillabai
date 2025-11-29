package com.example.soillab.permeability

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
import com.example.soillab.ui.components.TitledTextField
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityScreen(
    modifier: Modifier = Modifier,
    viewModel: PermeabilityViewModel = viewModel(),
    onNavigateUp: () -> Unit

) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.permeability_test)) },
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
            if (uiState.testType == PermeabilityTestType.CONSTANT_HEAD) {
                item { ConstantHeadInputForm(uiState, viewModel) }
            } else {
                item { FallingHeadInputForm(uiState, viewModel) }
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculatePermeability() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate (K)")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated && uiState.permeabilityResult != null) {
                item {
                    PermeabilityResultCard(result = uiState.permeabilityResult!!)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentedButtonRow(
    modifier: Modifier = Modifier,
    onTestTypeChange: (PermeabilityTestType) -> Unit,
    selectedType: PermeabilityTestType
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = selectedType == PermeabilityTestType.CONSTANT_HEAD,
            onClick = { onTestTypeChange(PermeabilityTestType.CONSTANT_HEAD) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text("Constant Head")
        }
        SegmentedButton(
            selected = selectedType == PermeabilityTestType.FALLING_HEAD,
            onClick = { onTestTypeChange(PermeabilityTestType.FALLING_HEAD) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text("Falling Head")
        }
    }
}

@Composable
fun ConstantHeadInputForm(
    uiState: PermeabilityUiState,
    viewModel: PermeabilityViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Constant Head Test Inputs (ASTM D2434)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Length (L)",
                value = uiState.constHeadSampleLength,
                onValueChange = { viewModel.onConstHeadInputChanged(l = it) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Area (A)",
                value = uiState.constHeadSampleArea,
                onValueChange = { viewModel.onConstHeadInputChanged(a = it) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Constant Head Diff (h)",
            value = uiState.constHeadHeadDiff,
            onValueChange = { viewModel.onConstHeadInputChanged(h = it) },
            unit = "cm"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Time (t)",
                value = uiState.constHeadTime,
                onValueChange = { viewModel.onConstHeadInputChanged(t = it) },
                unit = "sec"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Quantity (Q)",
                value = uiState.constHeadQuantity,
                onValueChange = { viewModel.onConstHeadInputChanged(q = it) },
                unit = "cm³"
            )
        }
    }
}

@Composable
fun FallingHeadInputForm(
    uiState: PermeabilityUiState,
    viewModel: PermeabilityViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Falling Head Test Inputs (ASTM D5084)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Length (L)",
                value = uiState.fallHeadSampleLength,
                onValueChange = { viewModel.onFallHeadInputChanged(l = it) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Sample Area (A)",
                value = uiState.fallHeadSampleArea,
                onValueChange = { viewModel.onFallHeadInputChanged(a = it) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Standpipe Area (a)",
            value = uiState.fallHeadStandpipeArea,
            onValueChange = { viewModel.onFallHeadInputChanged(a_pipe = it) },
            unit = "cm²"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Initial Head (h1)",
                value = uiState.fallHeadInitialHead,
                onValueChange = { viewModel.onFallHeadInputChanged(h1 = it) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = "Final Head (h2)",
                value = uiState.fallHeadFinalHead,
                onValueChange = { viewModel.onFallHeadInputChanged(h2 = it) },
                unit = "cm"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = "Time (t)",
            value = uiState.fallHeadTime,
            onValueChange = { viewModel.onFallHeadInputChanged(t = it) },
            unit = "sec"
        )
    }
}

@Composable
fun PermeabilityResultCard(result: Double) {
    val df = DecimalFormat("0.00E0") // Scientific notation
    val formattedResult = df.format(result)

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
                text = "Permeability (K)",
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
                text = "cm/s",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}