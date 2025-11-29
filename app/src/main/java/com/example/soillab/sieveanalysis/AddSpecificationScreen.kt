package com.example.soillab.sieveanalysis

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.ui.components.NeuralInput

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSpecificationScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddSpecificationViewModel = hiltViewModel()
) {
    var specName by remember { mutableStateOf("") }
    var limits by remember { mutableStateOf(listOf(SpecLimit(0.0, 0.0, 100.0))) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.custom_spec_panel_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (specName.isNotBlank()) {
                                viewModel.saveCustomSpecification(specName, limits.filter { it.sizeMm > 0 })
                                onNavigateBack()
                            }
                        },
                        enabled = specName.isNotBlank() && limits.any { it.sizeMm > 0 }
                    ) {
                        Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NeuralInput(
                value = specName,
                onValueChange = { specName = it },
                label = stringResource(R.string.spec_name_label)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.sieve_limits_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { limits = limits + SpecLimit(0.0, 0.0, 100.0) }) {
                    Icon(Icons.Default.Add, null)
                    Text(stringResource(R.string.add_limit_btn))
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(limits) { limit ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeuralInput(
                                value = if (limit.sizeMm == 0.0) "" else limit.sizeMm.toString(),
                                onValueChange = { v ->
                                    val newSize = v.toDoubleOrNull() ?: 0.0
                                    limits = limits.map { if (it === limit) it.copy(sizeMm = newSize) else it }
                                },
                                label = stringResource(R.string.size_mm_label),
                                modifier = Modifier.weight(1f)
                            )
                            NeuralInput(
                                value = if (limit.minPassing == 0.0) "" else limit.minPassing.toString(),
                                onValueChange = { v ->
                                    val newMin = v.toDoubleOrNull() ?: 0.0
                                    limits = limits.map { if (it === limit) it.copy(minPassing = newMin) else it }
                                },
                                label = stringResource(R.string.min_passing_short),
                                modifier = Modifier.weight(1f)
                            )
                            NeuralInput(
                                value = if (limit.maxPassing == 100.0) "" else limit.maxPassing.toString(),
                                onValueChange = { v ->
                                    val newMax = v.toDoubleOrNull() ?: 100.0
                                    limits = limits.map { if (it === limit) it.copy(maxPassing = newMax) else it }
                                },
                                label = stringResource(R.string.max_passing_short),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                limits = limits.filter { it !== limit }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}