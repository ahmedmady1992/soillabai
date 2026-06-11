package com.example.soillab.fwd

import android.app.Activity
import com.example.soillab.util.RewardedAdManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.BoreholeLinker
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    viewModel: FwdViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("FWD Test", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveReport() }) {
                        Icon(Icons.Default.Save, null)
                    }
                    IconButton(onClick = {
                        val activity = context as Activity
                        RewardedAdManager.showAd(activity) {
                            viewModel.exportToPdf({}, {})
                        }
                    }) {
                        Icon(Icons.Default.PictureAsPdf, null)
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Info") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Data") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Results") })
            }

            when (selectedTab) {
                0 -> FwdInfoTab(uiState, { /* viewModel.requestBoreholeLink() */ }, viewModel)
                1 -> FwdDataTab(uiState, viewModel)
                2 -> FwdResultsTab(uiState)
            }
        }
    }
}

@Composable
fun FwdInfoTab(state: FwdUiState, onRequestLink: () -> Unit, viewModel: FwdViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            // Simplified link display as BoreholeLinker needs borehole object
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Link, null)
                    Spacer(Modifier.width(12.dp))
                    Text(if(state.testInfo.boreholeNo.isEmpty()) "Not Linked" else "BH: ${state.testInfo.boreholeNo}")
                }
            }
        }
        item {
            OutlinedTextField(
                value = state.testInfo.sampleNo,
                onValueChange = { viewModel.onTestInfoChange(state.testInfo.copy(sampleNo = it)) },
                label = { Text("Sample No") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun FwdDataTab(state: FwdUiState, viewModel: FwdViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = state.plateRadius,
                    onValueChange = { viewModel.onPlateRadiusChange(it) },
                    label = { Text("Plate Radius (mm)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.appliedLoad,
                    onValueChange = { viewModel.onAppliedLoadChange(it) },
                    label = { Text("Applied Load (kN)") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Text("Sensor Readings (Microns)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        itemsIndexed(state.readings) { index, reading ->
            UnifiedFwdSensorRow(index, reading) { viewModel.updateReading(reading.offsetMm, it) }
        }
    }
}

@Composable
fun UnifiedFwdSensorRow(index: Int, reading: FwdSensorReadingEntity, onValueChange: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("R${index + 1} (${reading.offsetMm}mm)", Modifier.width(100.dp), fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = reading.deflectionMicrons,
                onValueChange = onValueChange,
                label = { Text("Deflection") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
    }
}

@Composable
fun FwdResultsTab(state: FwdUiState) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        state.result?.let {
            UnifiedFwdResultDashboard(it)
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Enter data to see results", color = Color.Gray)
        }
    }
}

@Composable
fun UnifiedFwdResultDashboard(result: FwdResult) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Analysis Results", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            ResultRow("Elastic Modulus", String.format(Locale.US, "%.1f", result.elasticModulus), "MPa")
            ResultRow("Subgrade Modulus", String.format(Locale.US, "%.1f", result.subgradeModulus), "MPa")
        }
    }
}

@Composable
fun ResultRow(label: String, value: String, unit: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = FontWeight.Medium)
        Text("$value $unit", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun FwdDrawerContent(testInfo: TestInfo, onUpdate: (TestInfo) -> Unit, onClose: () -> Unit) {
    // Basic drawer implementation
}
