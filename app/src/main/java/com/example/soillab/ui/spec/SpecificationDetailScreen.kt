package com.example.soillab.ui.spec

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.ui.components.NeuralInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationDetailScreen(
    viewModel: SpecificationViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.spec_custom)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.saveSpecification() },
                        enabled = uiState.name.isNotBlank() && !uiState.isSaving,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.save))
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Define Specification Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
                
                com.example.soillab.ui.components.SegmentedControl(
                    label = "Specification Category",
                    options = listOf("Soil", "Aggregate"),
                    selectedIndex = if (uiState.type == com.example.soillab.data.SampleType.SOIL) 0 else 1,
                    onOptionSelected = { 
                        viewModel.onTypeChange(if (it == 0) com.example.soillab.data.SampleType.SOIL else com.example.soillab.data.SampleType.AGGREGATE) 
                    }
                )
                
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = { viewModel.onNameChange(it) },
                    label = { Text("Specification Name (e.g. Project X Road Base)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Sieve Size", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("Min (%)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("Max (%)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                }
                HorizontalDivider()
            }

            itemsIndexed(uiState.limits) { index, limit ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = limit.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    var minStr by remember { mutableStateOf(if (limit.minPassing == 0f) "" else limit.minPassing.toString()) }
                    var maxStr by remember { mutableStateOf(if (limit.maxPassing == 100f) "" else limit.maxPassing.toString()) }

                    OutlinedTextField(
                        value = minStr,
                        onValueChange = { 
                            minStr = it
                            viewModel.updateLimit(index, it.toFloatOrNull(), maxStr.toFloatOrNull())
                        },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        placeholder = { Text("0") },
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = maxStr,
                        onValueChange = { 
                            maxStr = it
                            viewModel.updateLimit(index, minStr.toFloatOrNull(), it.toFloatOrNull())
                        },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        placeholder = { Text("100") },
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
