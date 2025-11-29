package com.example.soillab.dcp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcpScreen(
    viewModel: DcpViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dcp_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::saveReport) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BoreholeLinker(
                    selectedBorehole = uiState.selectedBorehole,
                    onLinkClick = { showBoreholeSelector = true },
                    onUnlinkClick = { viewModel.onBoreholeUnlink() }
                )
            }

            item {
                TestInfoSection(
                    info = uiState.testInfo,
                    onInfoChange = viewModel::onTestInfoChange,
                    isEnabled = uiState.selectedBorehole == null
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Readings (Cumulative)", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = viewModel::addReading) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            itemsIndexed(uiState.readings) { index, reading ->
                DcpReadingRow(
                    index = index, // عرض 0 كنقطة بداية
                    reading = reading,
                    onBlowsChange = { viewModel.updateReading(index, it, reading.cumulativePenetration) },
                    onPenetrationChange = { viewModel.updateReading(index, reading.cumulativeBlows, it) },
                    onDelete = { viewModel.removeReading(index) }
                )
                if (index < uiState.readings.lastIndex) Divider()
            }

            item {
                Button(
                    onClick = viewModel::calculateResults,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Calculate Results")
                }
            }

            if (uiState.result != null) {
                item {
                    DcpResultSection(result = uiState.result!!)
                }
            }
        }
    }
}

@Composable
fun DcpReadingRow(
    index: Int,
    reading: DcpReadingPoint,
    onBlowsChange: (String) -> Unit,
    onPenetrationChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("#$index", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(30.dp))

        OutlinedTextField(
            value = reading.cumulativeBlows,
            onValueChange = onBlowsChange,
            label = { Text("Cum. Blows") },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        OutlinedTextField(
            value = reading.cumulativePenetration,
            onValueChange = onPenetrationChange,
            label = { Text("Cum. Pen (mm)") },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun DcpResultSection(result: DcpResult) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Analysis Results", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            Text("Total Depth: ${String.format(Locale.US, "%.1f", result.totalDepth)} mm", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))

            result.layers.forEachIndexed { index, layer ->
                Text(
                    text = "Layer ${index + 1}: ${String.format(Locale.US, "%.0f", layer.depthStart)} - ${String.format(Locale.US, "%.0f", layer.depthEnd)} mm",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "DCP Index: ${String.format(Locale.US, "%.2f", layer.avgDcpIndex)} mm/blow",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Est. CBR: ${String.format(Locale.US, "%.1f", layer.estimatedCbr)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                if (index < result.layers.lastIndex) Divider(Modifier.padding(vertical = 4.dp))
            }
        }
    }
}