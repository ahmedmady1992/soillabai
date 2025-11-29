package com.example.soillab.aggquality

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessScreen(
    viewModel: SoundnessViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onBoreholeSelected(project, borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeCreated(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SoundnessScreenDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.soundness_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = if (uiState.report.testInfo.boreholeNo.isNotEmpty()) uiState.report.testInfo.boreholeNo else stringResource(R.string.not_linked),
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    SoundnessParametersInput(
                        data = uiState.report.data,
                        onSolutionTypeChange = viewModel::onSolutionTypeChange,
                        onSpecLimitChange = viewModel::onSpecLimitChange
                    )
                }
                item {
                    Text("Fractions Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                
                items(uiState.report.data.fractions.size) { index ->
                    val fraction = uiState.report.data.fractions[index]
                    SoundnessFractionInputRow(
                        fraction = fraction,
                        onWeightChange = { initial, final -> viewModel.onFractionWeightChange(index, initial, final) }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = { /* viewModel::loadExampleData if implemented */ }
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            SoundnessResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessScreenDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundnessParametersInput(
    data: SoundnessData,
    onSolutionTypeChange: (SoundnessSolutionType) -> Unit,
    onSpecLimitChange: (String) -> Unit
) {
    SectionCard(title = stringResource(R.string.parameters_label), icon = Icons.Outlined.Tune) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = stringResource(id = data.solutionType.displayResId),
                    onValueChange = {}, readOnly = true,
                    label = { Text("Solution Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    SoundnessSolutionType.entries.forEach { type ->
                        DropdownMenuItem(text = { Text(stringResource(id = type.displayResId)) }, onClick = { onSolutionTypeChange(type); expanded = false })
                    }
                }
            }
            NeuralInput(value = data.specLimit, onValueChange = onSpecLimitChange, label = "Specification Limit (%)", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun SoundnessFractionInputRow(
    fraction: SoundnessFraction,
    onWeightChange: (initial: String, final: String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = fraction.sieveSize, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = fraction.initialWeight, onValueChange = { onWeightChange(it, fraction.finalWeight) }, label = "Initial Weight (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = fraction.finalWeight, onValueChange = { onWeightChange(fraction.initialWeight, it) }, label = "Final Weight (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun SoundnessResultSection(result: SoundnessTestResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        result.individualLosses.forEachIndexed { index, loss ->
            ResultDisplay(
                title = "Fraction ${index + 1} Loss",
                value = "${String.format(Locale.US, "%.1f", loss)}%"
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = stringResource(R.string.soundness_title),
            value = "${String.format(Locale.US, "%.1f", result.weightedAverageLoss)}%",
            isPrimary = true
        )
    }
}
