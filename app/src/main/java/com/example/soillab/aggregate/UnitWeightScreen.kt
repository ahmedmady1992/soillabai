package com.example.soillab.aggregate

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightScreen(
    viewModel: UnitWeightViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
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
            onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
            onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
        )
    }

    LaunchedEffect(reportIdToLoad) { viewModel.loadReportForEditing(reportIdToLoad) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Unit Weight") },
                navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = { IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { viewModel.requestBoreholeLink() },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )
            TestInfoSection(info = uiState.testInfo, onInfoChange = viewModel::onTestInfoChange, isEnabled = uiState.selectedBorehole == null)

            DataPanel(title = "Measurements") {
                // 🟢 تصحيح الاستدعاءات: تمرير القيم الحالية مع القيمة الجديدة
                NeuralInput(
                    value = uiState.measureMass,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(m = newValue, s = uiState.measurePlusAggMass, v = uiState.measureVolume, gs = uiState.bulkDrySpecificGravity)
                    },
                    label = "Measure Mass (kg)"
                )
                NeuralInput(
                    value = uiState.measurePlusAggMass,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(m = uiState.measureMass, s = newValue, v = uiState.measureVolume, gs = uiState.bulkDrySpecificGravity)
                    },
                    label = "Measure + Aggregate (kg)"
                )
                NeuralInput(
                    value = uiState.measureVolume,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(m = uiState.measureMass, s = uiState.measurePlusAggMass, v = newValue, gs = uiState.bulkDrySpecificGravity)
                    },
                    label = "Volume (m³)"
                )
                Divider(Modifier.padding(vertical = 8.dp))
                NeuralInput(
                    value = uiState.bulkDrySpecificGravity,
                    onValueChange = { newValue ->
                        viewModel.onDataChange(m = uiState.measureMass, s = uiState.measurePlusAggMass, v = uiState.measureVolume, gs = newValue)
                    },
                    label = "Bulk Dry SG (Optional for Voids)"
                )
            }

            ActionButtons(onCompute = { viewModel.calculate() }, onLoadExample = viewModel::loadExampleData)

            if (uiState.isCalculated) {
                DataPanel(title = "Results") {
                    ResultDisplay("Unit Weight", "${String.format(Locale.US, "%.1f", uiState.unitWeight)} kg/m³", isPrimary = true)
                    if (uiState.voidsPercent != null) {
                        ResultDisplay("Voids", "${String.format(Locale.US, "%.1f", uiState.voidsPercent)}%")
                    }
                }
            }
        }
    }
}