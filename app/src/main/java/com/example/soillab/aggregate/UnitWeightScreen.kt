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
fun UnitWeightScreen(
    modifier: Modifier = Modifier,
    viewModel: UnitWeightViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.agg_unit_weight_test)) },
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
            // --- 1. قسم الإدخال ---
            item {
                Text(
                    text = "Inputs (ASTM C29)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            item {
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Mass of Measure (M)",
                    value = uiState.measureMass,
                    onValueChange = { viewModel.onInputChanged(m = it) },
                    unit = "kg"
                )
            }
            item {
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Mass of Measure + Aggregate (S)",
                    value = uiState.measurePlusAggMass,
                    onValueChange = { viewModel.onInputChanged(s = it) },
                    unit = "kg"
                )
            }
            item {
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Volume of Measure (V)",
                    value = uiState.measureVolume,
                    onValueChange = { viewModel.onInputChanged(v = it) },
                    unit = "m³"
                )
            }
            item {
                TitledTextField(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Bulk Dry Specific Gravity (Gs)",
                    value = uiState.bulkDrySpecificGravity,
                    onValueChange = { viewModel.onInputChanged(gs = it) },
                    placeholder = "(Required for Voids)"
                )
            }

            // --- 2. رسالة الخطأ ---
            if (uiState.error != null) {
                item {
                    Text(
                        text = uiState.error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateResults() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate Unit Weight & Voids")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated) {
                item {
                    UnitWeightResultCard(uiState)
                }
            }
        }
    }
}


@Composable
fun UnitWeightResultCard(uiState: UnitWeightUiState) {
    val df1 = DecimalFormat("#0.0")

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

            // الوزن الحجمي
            if (uiState.unitWeight != null) {
                Text(
                    text = "Bulk Density (Unit Weight)",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${df1.format(uiState.unitWeight)} kg/m³",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // الفراغات
            if (uiState.voidsPercent != null) {
                Text(
                    text = "Voids in Aggregate",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${df1.format(uiState.voidsPercent)} %",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "(Enter Gs to calculate Voids)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}