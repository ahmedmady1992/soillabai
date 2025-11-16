package com.example.soillab.specificgravity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificGravityScreen(
    viewModel: SpecificGravityViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // --- منطق ربط الجسّة ---
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { snackbarHostState.showSnackbar("Operation Update") }
    }

    // تحميل التقرير
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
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
                title = { Text(stringResource(R.string.gs_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::saveReport) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Borehole Linker
            BoreholeLinker(
                selectedBorehole = uiState.selectedBorehole,
                onLinkClick = { showBoreholeSelector = true },
                onUnlinkClick = { viewModel.onBoreholeUnlink() }
            )

            // 2. Test Info
            TestInfoSection(
                info = uiState.testInfo,
                onInfoChange = viewModel::onTestInfoChange,
                isEnabled = uiState.selectedBorehole == null
            )

            // 3. Data Entry
            DataPanel(title = stringResource(R.string.measurements)) {
                NeuralInput(
                    value = uiState.massDrySoil,
                    onValueChange = viewModel::onDrySoilMassChange,
                    label = "Mass Dry Soil (Mo)"
                )
                NeuralInput(
                    value = uiState.massPycWater,
                    onValueChange = viewModel::onPycWaterMassChange,
                    label = "Mass Pyc + Water (M2)"
                )
                NeuralInput(
                    value = uiState.massPycSoilWater,
                    onValueChange = viewModel::onPycSoilWaterMassChange,
                    label = "Mass Pyc + Soil + Water (M3)"
                )
                NeuralInput(
                    value = uiState.temperature,
                    onValueChange = viewModel::onTempChange,
                    label = "Temperature (°C)"
                )
            }

            // 4. Actions
            ActionButtons(
                onCompute = viewModel::calculate,
                onLoadExample = viewModel::loadExampleData
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(onClick = { viewModel.clearData() }) {
                    Icon(Icons.Default.Delete, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.clear))
                }
            }

            // 5. Results
            if (uiState.result != null) {
                SpecificGravityResultSection(result = uiState.result!!)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SpecificGravityResultSection(result: GsResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = "Specific Gravity (Gs)",
            value = String.format(Locale.US, "%.3f", result.specificGravity),
            isPrimary = true
        )
        Divider()
        ResultDisplay(
            title = "Correction Factor (K)",
            value = String.format(Locale.US, "%.3f", result.kFactor)
        )
    }
}