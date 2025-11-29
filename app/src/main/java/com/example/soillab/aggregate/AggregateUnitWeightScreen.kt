package com.example.soillab.aggregate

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
import androidx.compose.material.icons.outlined.Science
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
fun AggregateUnitWeightScreen(
    viewModel: AggregateUnitWeightViewModel = hiltViewModel(),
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
            AggregateUnitWeightDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.unit_weight_title), fontWeight = FontWeight.Bold) },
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
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    UnitWeightInputParameters(
                        data = uiState.report.data,
                        onDataChange = viewModel::onDataChange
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
                            UnitWeightResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateUnitWeightDrawerContent(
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
fun UnitWeightInputParameters(
    data: UnitWeightData,
    onDataChange: (UnitWeightData) -> Unit
) {
    SectionCard(title = stringResource(R.string.parameters_label), icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.measureMass, onValueChange = { onDataChange(data.copy(measureMass = it)) }, label = "Mass of Measure (M), g", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.measurePlusAggMass, onValueChange = { onDataChange(data.copy(measurePlusAggMass = it)) }, label = "Mass of Measure + Aggregate (S), g", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.measureVolume, onValueChange = { onDataChange(data.copy(measureVolume = it)) }, label = "Volume of Measure (V), cm³", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.bulkDrySpecificGravity, onValueChange = { onDataChange(data.copy(bulkDrySpecificGravity = it)) }, label = "Bulk Dry Specific Gravity (Gs)", keyboardType = KeyboardType.Decimal, infoTitleResId = R.string.info_gs_title, infoContentResId = R.string.info_gs_content)
        }
    }
}

@Composable
fun UnitWeightResultSection(result: UnitWeightResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = stringResource(R.string.agg_unit_weight_test),
            value = "${String.format(Locale.US, "%.2f", result.unitWeight)} kg/m³",
            isPrimary = true
        )
        result.voidsPercent?.let { voids ->
            ResultDisplay(
                title = "Voids (%%)",
                value = "${String.format(Locale.US, "%.1f", voids)}%",
                isPrimary = true
            )
        }
    }
}
