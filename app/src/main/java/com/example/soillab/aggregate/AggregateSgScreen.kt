package com.example.soillab.aggregate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    viewModel: AggregateSgViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // --- منطق ربط الجسّة ---
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect {
            showBoreholeSelector = true
        }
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

    LaunchedEffect(reportIdToLoad) {
        if (reportIdToLoad != null && reportIdToLoad != "new") {
            viewModel.loadReport(reportIdToLoad)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header & Borehole Linking
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null
            )

            // Test Type Selection
            DataPanel(title = stringResource(R.string.test_method)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FilterChip(
                        selected = uiState.testType == AggregateSgTestType.COARSE,
                        onClick = { viewModel.onTestTypeChange(AggregateSgTestType.COARSE) },
                        label = { Text(stringResource(R.string.agg_coarse_c127)) }
                    )
                    FilterChip(
                        selected = uiState.testType == AggregateSgTestType.FINE,
                        onClick = { viewModel.onTestTypeChange(AggregateSgTestType.FINE) },
                        label = { Text(stringResource(R.string.agg_fine_c128)) }
                    )
                }
            }

            // Data Entry Panel
            if (uiState.testType == AggregateSgTestType.COARSE) {
                CoarseAggDataPanel(
                    dryMass = uiState.coarseDryMass,
                    ssdMass = uiState.coarseSsdMass,
                    submergedMass = uiState.coarseSubmergedMass,
                    onDataChange = viewModel::onCoarseInputChanged
                )
            } else {
                FineAggDataPanel(
                    dryMass = uiState.fineDryMass,
                    pycWater = uiState.pycnometerWaterMass,
                    pycSampleWater = uiState.pycnometerSampleWaterMass,
                    ssdMass = uiState.fineSsdMass,
                    onDataChange = viewModel::onFineInputChanged
                )
            }

            // Actions — استبدال ActionButtons غير المتوافق بأزرار واضحة
            DataPanel(title = stringResource(R.string.actions)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(onClick = { viewModel.calculateSg() }) {
                        Text(stringResource(R.string.compute))
                    }
                    Button(
                        onClick = { viewModel.saveReport() },
                        enabled = uiState.isCalculated && uiState.bulkDryGs != null
                    ) {
                        Text(stringResource(R.string.save))
                    }
                    OutlinedButton(onClick = { viewModel.clearData() }) {
                        Text(stringResource(R.string.clear))
                    }
                }
            }

            // Results
            AnimatedVisibility(visible = uiState.isCalculated) {
                AggregateSgResultPanel(
                    bulkDry = uiState.bulkDryGs,
                    bulkSsd = uiState.bulkSsdGs,
                    apparent = uiState.apparentGs,
                    absorption = uiState.absorption
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
fun CoarseAggDataPanel(
    dryMass: String,
    ssdMass: String,
    submergedMass: String,
    onDataChange: (String, String, String) -> Unit
) {
    DataPanel(title = stringResource(R.string.measurements)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, ssdMass, submergedMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)"
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, it, submergedMass) },
            label = stringResource(R.string.agg_ssd_mass_b) + " (g)"
        )
        NeuralInput(
            value = submergedMass,
            onValueChange = { onDataChange(dryMass, ssdMass, it) },
            label = stringResource(R.string.agg_submerged_mass_c) + " (g)"
        )
    }
}

@Composable
fun FineAggDataPanel(
    dryMass: String,
    pycWater: String,
    pycSampleWater: String,
    ssdMass: String,
    onDataChange: (String, String, String, String) -> Unit
) {
    DataPanel(title = stringResource(R.string.measurements)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, pycWater, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)"
        )
        NeuralInput(
            value = pycWater,
            onValueChange = { onDataChange(dryMass, it, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_pyc_water_b) + " (g)"
        )
        NeuralInput(
            value = pycSampleWater,
            onValueChange = { onDataChange(dryMass, pycWater, it, ssdMass) },
            label = stringResource(R.string.agg_pyc_sample_water_c) + " (g)"
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, pycWater, pycSampleWater, it) },
            label = stringResource(R.string.agg_ssd_mass_s) + " (g)"
        )
    }
}

@Composable
fun AggregateSgResultPanel(
    bulkDry: Double?,
    bulkSsd: Double?,
    apparent: Double?,
    absorption: Double?
) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_dry_sg),
            value = bulkDry?.let { String.format(Locale.US, "%.3f", it) } ?: "-",
            isPrimary = true
        )
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_ssd_sg),
            value = bulkSsd?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        ResultDisplay(
            title = stringResource(R.string.agg_apparent_sg),
            value = apparent?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        Divider()
        ResultDisplay(
            title = stringResource(R.string.agg_absorption),
            value = absorption?.let { String.format(Locale.US, "%.2f %%", it) } ?: "-",
            isPrimary = true
        )
    }
}
