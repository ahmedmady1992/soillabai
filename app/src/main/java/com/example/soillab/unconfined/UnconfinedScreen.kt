package com.example.soillab.unconfined

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.directshear.UnconfinedTestResult
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnconfinedScreen(
    viewModel: UnconfinedViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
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
        viewModel.userMessage.collect { snackbarHostState.showSnackbar("Action Completed") }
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
                title = { Text(stringResource(R.string.unconfined_title)) },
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
                    value = uiState.data.sampleDiameter,
                    onValueChange = viewModel::onDiameterChange,
                    label = "Diameter (mm)"
                )
                NeuralInput(
                    value = uiState.data.sampleHeight,
                    onValueChange = viewModel::onHeightChange,
                    label = "Height (mm)"
                )
                NeuralInput(
                    value = uiState.data.sampleMass,
                    onValueChange = viewModel::onMassChange,
                    label = "Mass (g)"
                )

                Divider(modifier = Modifier.padding(vertical = 8.dp))

                NeuralInput(
                    value = uiState.data.maxLoad,
                    onValueChange = viewModel::onLoadChange,
                    label = "Max Load (N / kgf)"
                )
                NeuralInput(
                    value = uiState.data.axialDeformation,
                    onValueChange = viewModel::onDeformationChange,
                    label = "Axial Deformation (mm)"
                )
            }

            // 4. Calculate Button
            Button(
                onClick = viewModel::calculateResults,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.calculate))
            }

            // 5. Results
            if (uiState.result != null) {
                UnconfinedResultSection(result = uiState.result!!)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun UnconfinedResultSection(result: UnconfinedTestResult) {
    val df = DecimalFormat("#.##")

    DataPanel(title = stringResource(R.string.analysis_results)) {
        // Strength Parameters
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ResultDisplay(
                title = "Unconfined Strength (qu)",
                value = "${df.format(result.unconfinedCompressiveStrength)} kPa",
                isPrimary = true
            )
            ResultDisplay(
                title = "Shear Strength (Su)",
                value = "${df.format(result.shearStrength)} kPa"
            )
        }

        Divider()

        // Physical Properties
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Strain at Failure", style = MaterialTheme.typography.labelMedium)
                Text("${df.format(result.axialStrain)} %", style = MaterialTheme.typography.bodyLarge)
            }
            Column {
                Text("Corrected Area", style = MaterialTheme.typography.labelMedium)
                Text(String.format(Locale.US, "%.4f m²", result.correctedArea), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}