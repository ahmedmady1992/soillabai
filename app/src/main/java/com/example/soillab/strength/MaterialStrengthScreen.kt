package com.example.soillab.strength

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialStrengthScreen(
    modifier: Modifier = Modifier,
    viewModel: MaterialStrengthViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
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
            MaterialStrengthDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.strength_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "Edit Report Header")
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
                modifier = modifier
                    .padding(paddingValues)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Example Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Simulate randomized strength test", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Button(
                                onClick = { viewModel.loadExampleData() },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Randomize")
                            }
                        }
                    }
                }
                item {
                    SegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth(),
                        onTestTypeChange = viewModel::onTestTypeChange,
                        selectedType = uiState.testType
                    )
                }
                item {
                    StrengthInputForm(uiState.data, uiState.testType, viewModel::onInputChanged)
                }
                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.result != null) {
                        uiState.result?.let { result ->
                            StrengthResultCard(
                                testType = uiState.testType,
                                result = result.calculatedStress,
                                unit = result.resultUnit
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialStrengthDrawerContent(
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
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = "Close Drawer")
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentedButtonRow(
    modifier: Modifier = Modifier,
    onTestTypeChange: (StrengthTestType) -> Unit,
    selectedType: StrengthTestType
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = selectedType == StrengthTestType.UCS,
            onClick = { onTestTypeChange(StrengthTestType.UCS) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text("UCS")
        }
        SegmentedButton(
            selected = selectedType == StrengthTestType.ITS,
            onClick = { onTestTypeChange(StrengthTestType.ITS) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text("ITS")
        }
    }
}

@Composable
fun StrengthInputForm(
    data: MaterialStrengthData,
    testType: StrengthTestType,
    onInputChanged: (diameter: String, height: String, load: String, deformation: String) -> Unit
) {
    SectionCard(title = "Test Parameters", icon = Icons.Outlined.Tune) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val title = if (testType == StrengthTestType.UCS) "UCS Inputs (e.g., D2166)" else "ITS Inputs (e.g., D6931)"
            Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    modifier = Modifier.weight(1f),
                    label = "Sample Diameter (mm)",
                    value = data.sampleDiameter,
                    onValueChange = { onInputChanged(it, data.sampleHeight, data.peakLoad, data.deformationAtPeak) },
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    modifier = Modifier.weight(1f),
                    label = "Sample Height (mm)",
                    value = data.sampleHeight,
                    onValueChange = { onInputChanged(data.sampleDiameter, it, data.peakLoad, data.deformationAtPeak) },
                    keyboardType = KeyboardType.Decimal
                )
            }
            NeuralInput(
                modifier = Modifier.fillMaxWidth(),
                label = "Peak Load (kN)",
                value = data.peakLoad,
                onValueChange = { onInputChanged(data.sampleDiameter, data.sampleHeight, it, data.deformationAtPeak) },
                keyboardType = KeyboardType.Decimal
            )
            if (testType == StrengthTestType.UCS) {
                NeuralInput(
                    modifier = Modifier.fillMaxWidth(),
                    label = "Deformation at Peak (mm)",
                    value = data.deformationAtPeak,
                    onValueChange = { onInputChanged(data.sampleDiameter, data.sampleHeight, data.peakLoad, it) },
                    keyboardType = KeyboardType.Decimal
                )
            }
        }
    }
}

@Composable
fun StrengthResultCard(testType: StrengthTestType, result: Double, unit: String) {
    val df = DecimalFormat("#0.00")
    val formattedResult = df.format(result)
    val title = if (testType == StrengthTestType.UCS) "Unconfined Compressive Strength (UCS)" else "Indirect Tensile Strength (ITS)"

    DataPanel(title = title) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = formattedResult, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)
            Text(text = unit, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
