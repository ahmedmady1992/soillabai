package com.example.soillab.triaxial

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
import com.example.soillab.directshear.TriaxialSpecimenPoint
import com.example.soillab.directshear.TriaxialTestResult
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialScreen(
    viewModel: TriaxialViewModel = hiltViewModel(),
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
                title = { Text(stringResource(R.string.triaxial_test_astm_d2850)) },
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
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Borehole Linker
            item {
                BoreholeLinker(
                    selectedBorehole = uiState.selectedBorehole,
                    onLinkClick = { showBoreholeSelector = true },
                    onUnlinkClick = { viewModel.onBoreholeUnlink() }
                )
            }

            // 2. Test Info
            item {
                TestInfoSection(
                    info = uiState.testInfo,
                    onInfoChange = viewModel::onTestInfoChange,
                    isEnabled = uiState.selectedBorehole == null
                )
            }

            // 3. Specimens Header & Add Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Test Specimens", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = viewModel::addSpecimen) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Specimen")
                    }
                }
            }

            // 4. Specimens List
            itemsIndexed(uiState.specimens) { index, specimen ->
                TriaxialSpecimenRow(
                    index = index + 1,
                    specimen = specimen,
                    onUpdate = { updatedSpecimen -> viewModel.updateSpecimen(index, updatedSpecimen) },
                    onDelete = { viewModel.removeSpecimen(index) }
                )
                if (index < uiState.specimens.lastIndex) Divider()
            }

            // 5. Calculate Button
            item {
                Button(
                    onClick = viewModel::calculateResults,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.specimens.size >= 2
                ) {
                    Text("Calculate Parameters (C & Phi)")
                }
            }

            // 6. Results
            if (uiState.result != null) {
                item {
                    TriaxialResultSection(result = uiState.result!!)
                }
            }
        }
    }
}

@Composable
fun TriaxialSpecimenRow(
    index: Int,
    specimen: TriaxialSpecimenPoint,
    onUpdate: (TriaxialSpecimenPoint) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Specimen #$index", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = specimen.confiningStress, // 🟢 تصحيح الاسم ليطابق DcpModel (confiningStress وليس cellPressure)
                    onValueChange = { onUpdate(specimen.copy(confiningStress = it)) },
                    label = { Text("Cell Pres. (σ3)") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                OutlinedTextField(
                    value = specimen.deviatorStress,
                    onValueChange = { onUpdate(specimen.copy(deviatorStress = it)) },
                    label = { Text("Deviator (Δσ)") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun TriaxialResultSection(result: TriaxialTestResult) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Shear Strength Parameters", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Cohesion (c)", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${String.format(Locale.US, "%.2f", result.cohesion)} kPa",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Column {
                    Text("Friction Angle (φ)", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", result.frictionAngle)}°",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    }
}