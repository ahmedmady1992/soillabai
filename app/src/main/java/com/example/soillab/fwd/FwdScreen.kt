package com.example.soillab.fwd

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.* 
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack // Added for AutoMirrored ArrowBack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    viewModel: FwdViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String, // Added reportIdToLoad parameter
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Load report if reportIdToLoad is not "new"
    LaunchedEffect(reportIdToLoad) {
        if (reportIdToLoad != "new") {
            viewModel.loadReport(reportIdToLoad)
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Removed LaunchedEffect for viewModel.onRequestBoreholeLink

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


    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { snackbarHostState.showSnackbar("Operation Update") }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            FwdDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.fwd_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }, // Fixed deprecated ArrowBack
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = "Save") }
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

                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                                onAction = { showBoreholeSelector = true }, // Direct control
                                actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                            )
                        }
                    }
                }
                item {
                    DataPanel("Test Configuration") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 🟢 استخدام المسارات الصحيحة للمتغيرات
                            NeuralInput(
                                value = uiState.data.plateRadius,
                                onValueChange = viewModel::onRadiusChange,
                                label = "Plate Radius (mm)",
                                modifier = Modifier.weight(1f)
                            )
                            NeuralInput(
                                value = uiState.data.appliedLoad,
                                onValueChange = viewModel::onLoadChange,
                                label = "Load (kN)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item { Text("Deflection Sensors (microns)", style = MaterialTheme.typography.titleMedium) }

                // 🟢 استخدام readings بدلاً من sensorReadings
                itemsIndexed(uiState.readings) { index, reading ->
                    FwdSensorRow(
                        index = index,
                        reading = reading,
                        onUpdate = { viewModel.updateReading(index, it) }
                    )
                }

                item {
                    Button(
                        onClick = viewModel::calculate,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Calculate Modulus") }
                }

                if (uiState.result != null) {
                    item {
                        DataPanel("Results") {
                            ResultDisplay(
                                title = "Surface Modulus (E0)",
                                value = "${String.format(Locale.US, "%.1f", uiState.result!!.elasticModulus)} MPa",
                                isPrimary = true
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
fun FwdDrawerContent(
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
                Text(
                    stringResource(R.string.report_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = testInfo.sampleNo,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) },
                label = { Text(stringResource(R.string.sample_no)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.depth,
                onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.sampleDescription,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) },
                label = { Text(stringResource(R.string.sample_description)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testDate,
                onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) },
                label = { Text(stringResource(R.string.test_date)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) },
                label = { Text(stringResource(R.string.tested_by)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.checkedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) },
                label = { Text(stringResource(R.string.checked_by)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Composable
fun FwdSensorRow(
    index: Int,
    reading: FwdSensorReading, // 🟢 استخدام الكلاس الصحيح
    onUpdate: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "D$index (${reading.offsetMm} mm):",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(100.dp)
        )
        OutlinedTextField(
            value = reading.deflectionMicrons,
            onValueChange = onUpdate,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Deflection") },
            singleLine = true
        )
    }
}