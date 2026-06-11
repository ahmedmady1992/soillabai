package com.example.soillab.asphalt.common

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.ui.components.*
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantBatchingScreen(onNavigateBack: () -> Unit) {
    var totalBatchWeight by remember { mutableStateOf("2000") }
    val bins = remember { mutableStateListOf(
        BatchingInput("Bin 1 (Coarse)", "45", "1.5"),
        BatchingInput("Bin 2 (Intermediate)", "30", "2.0"),
        BatchingInput("Bin 3 (Fine)", "25", "5.0")
    ) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Plant Batching Adjustment", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard(title = "Production Parameters", icon = Icons.Default.Factory) {
                NeuralInput(
                    value = totalBatchWeight,
                    onValueChange = { totalBatchWeight = it },
                    label = "Total Batch Weight (kg)",
                    keyboardType = KeyboardType.Number
                )
            }

            Text("Aggregate Bins (Design vs. Moisture)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            bins.forEachIndexed { index, bin ->
                BinAdjustmentCard(
                    bin = bin,
                    onUpdate = { bins[index] = it }
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Results
            val results = calculateAdjustedWeights(totalBatchWeight.toDoubleOrNull() ?: 0.0, bins)
            
            SectionCard(title = "Adjusted Batch Weights", icon = Icons.Default.Scale) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    results.forEach { res ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(res.binName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("Moisture: ${res.moisturePercent}%", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${String.format(Locale.US, "%.1f", res.wetWeight)} kg", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
                                Text("Dry: ${String.format(Locale.US, "%.1f", res.dryWeight)} kg", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    
                    val totalWet = results.sumOf { it.wetWeight }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Adjusted Agg.", fontWeight = FontWeight.Bold)
                            Text("${String.format(Locale.US, "%.1f", totalWet)} kg", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            
            InfoPanel(text = "Engineering Note: Batch weights are adjusted to compensate for aggregate surface moisture. Failure to adjust leads to incorrect Binder-to-Dry-Aggregate ratios.")
        }
    }
}

@Composable
fun BinAdjustmentCard(bin: BatchingInput, onUpdate: (BatchingInput) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(bin.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = bin.designPercent,
                    onValueChange = { onUpdate(bin.copy(designPercent = it)) },
                    label = "Design %",
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = bin.moisturePercent,
                    onValueChange = { onUpdate(bin.copy(moisturePercent = it)) },
                    label = "Moisture %",
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
        }
    }
}

data class BatchingInput(val name: String, val designPercent: String, val moisturePercent: String)

private fun calculateAdjustedWeights(totalWeight: Double, bins: List<BatchingInput>): List<BatchingAdjustmentResult> {
    return bins.map { bin ->
        val designPct = bin.designPercent.toDoubleOrNull() ?: 0.0
        val moistPct = bin.moisturePercent.toDoubleOrNull() ?: 0.0
        
        val dryWeight = totalWeight * (designPct / 100.0)
        val wetWeight = dryWeight * (1.0 + (moistPct / 100.0))
        
        BatchingAdjustmentResult(
            binId = UUID.randomUUID().toString(),
            binName = bin.name,
            dryWeight = dryWeight,
            moisturePercent = moistPct,
            wetWeight = wetWeight
        )
    }
}
