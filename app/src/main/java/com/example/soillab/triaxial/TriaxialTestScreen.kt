package com.example.soillab.triaxial

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialTestScreen(
    viewModel: TriaxialTestViewModel = hiltViewModel(),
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
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                ))
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                ))
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TriaxialTestDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Triaxial Test", fontWeight = FontWeight.Bold) },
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
                        // Export PDF functionality can be added here if needed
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
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    SampleDimensionsInput(
                        diameter = uiState.report.data.sampleDiameter,
                        height = uiState.report.data.sampleHeight,
                        onDimensionsChange = viewModel::onSampleDimensionsChange
                    )
                }
                item {
                    Text("Specimens", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    uiState.report.data.specimens.forEachIndexed { index, specimen ->
                        TriaxialSpecimenInputRow(
                            index = index,
                            specimen = specimen,
                            onSpecimenChanged = { updatedSpecimen -> viewModel.onSpecimenPointChange(specimen.id, updatedSpecimen.confiningStress, updatedSpecimen.deviatorStress) },
                            onRemove = { viewModel.removeSpecimen(specimen.id) }
                        )
                    }
                    Button(
                        onClick = viewModel::addSpecimen,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Specimen")
                    }
                    
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadAndSaveSampleData
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            TriaxialTestResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialTestDrawerContent(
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

@Composable
fun SampleDimensionsInput(
    diameter: String,
    height: String,
    onDimensionsChange: (String, String) -> Unit
) {
    SectionCard(title = "Sample Dimensions", icon = Icons.Outlined.Science) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = diameter, onValueChange = { onDimensionsChange(it, height) }, label = "Diameter (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = height, onValueChange = { onDimensionsChange(diameter, it) }, label = "Height (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun TriaxialSpecimenInputRow(
    index: Int,
    specimen: TriaxialSpecimenPoint,
    onSpecimenChanged: (TriaxialSpecimenPoint) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Specimen ${index + 1}", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.labelLarge)
        NeuralInput(value = specimen.confiningStress, onValueChange = { onSpecimenChanged(specimen.copy(confiningStress = it)) }, label = "Confining (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        NeuralInput(value = specimen.deviatorStress, onValueChange = { onSpecimenChanged(specimen.copy(deviatorStress = it)) }, label = "Deviator (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Delete, contentDescription = "Remove Specimen", tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun TriaxialTestResultSection(result: TriaxialTestResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(title = "Cohesion (c)", value = "${String.format(Locale.US, "%.2f", result.cohesion)} kPa", isPrimary = true)
        ResultDisplay(title = "Friction Angle (φ)", value = "${String.format(Locale.US, "%.1f", result.frictionAngle)}°", isPrimary = true)
    }
}
