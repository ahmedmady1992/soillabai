package com.example.soillab.specificgravity

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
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
fun SpecificGravityScreen(
    viewModel: SpecificGravityViewModel = hiltViewModel(),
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
        viewModel.userMessage.collect { message ->
            message?.let { snackbarHostState.showSnackbar(it) }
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
            SpecificGravityDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.gs_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1R46PAG13MQSwl3USPmsl5vtKnTy5SXeV?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D854")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = "Open Specification",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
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
                            value = uiState.report.testInfo.boreholeNo.orEmpty().ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.proctor_test_type_label), style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                            Button(
                                onClick = { viewModel.onTestTypeChange(GsTestType.FINE_SOIL) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                shape = MaterialTheme.shapes.medium.copy(bottomEnd = CornerSize(0.dp), topEnd = CornerSize(0.dp)),
                                colors = if (uiState.report.testType == GsTestType.FINE_SOIL) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
                            ) {
                                Text(stringResource(R.string.gs_fine_soil_tab))
                            }
                            Button(
                                onClick = { viewModel.onTestTypeChange(GsTestType.COARSE_AGG) },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                shape = MaterialTheme.shapes.medium.copy(bottomStart = CornerSize(0.dp), topStart = CornerSize(0.dp)),
                                colors = if (uiState.report.testType == GsTestType.COARSE_AGG) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()
                            ) {
                                Text(stringResource(R.string.gs_coarse_agg_tab))
                            }
                        }
                    }
                }

                item {
                    if (uiState.report.testType == GsTestType.FINE_SOIL) {
                        FineSoilInputSection(
                            data = uiState.report.fineData ?: GsFineSoilData(),
                            onDataChange = viewModel::onFineDataChange
                        )
                    } else {
                        CoarseAggInputSection(
                            data = uiState.report.coarseData ?: GsCoarseSoilData(),
                            onDataChange = viewModel::onCoarseDataChange
                        )
                    }
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadAndSaveSampleData
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            SpecificGravityResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificGravityDrawerContent(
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
fun FineSoilInputSection(data: GsFineSoilData, onDataChange: (GsFineSoilData) -> Unit) {
    SectionCard(title = stringResource(R.string.gs_fine_soil_title), icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.massPycnometer, onValueChange = { onDataChange(data.copy(massPycnometer = it)) }, label = stringResource(R.string.gs_mass_pycnometer_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.massPycnometerSoil, onValueChange = { onDataChange(data.copy(massPycnometerSoil = it)) }, label = stringResource(R.string.gs_mass_pycnometer_dry_soil_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.massPycnometerSoilWater, onValueChange = { onDataChange(data.copy(massPycnometerSoilWater = it)) }, label = stringResource(R.string.gs_mass_pycnometer_soil_water_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.massPycnometerWater, onValueChange = { onDataChange(data.copy(massPycnometerWater = it)) }, label = stringResource(R.string.gs_mass_pycnometer_water_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.temperature.toString(), onValueChange = { val t = it.toDoubleOrNull() ?: 20.0; onDataChange(data.copy(temperature = t)) }, label = stringResource(R.string.gs_test_temperature_c), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun CoarseAggInputSection(data: GsCoarseSoilData, onDataChange: (GsCoarseSoilData) -> Unit) {
    SectionCard(title = stringResource(R.string.gs_coarse_agg_title), icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.massDry, onValueChange = { onDataChange(data.copy(massDry = it)) }, label = stringResource(R.string.gs_mass_dry_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.massSSD, onValueChange = { onDataChange(data.copy(massSSD = it)) }, label = stringResource(R.string.gs_mass_ssd_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.massSubmerged, onValueChange = { onDataChange(data.copy(massSubmerged = it)) }, label = stringResource(R.string.gs_mass_submerged_g), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun SpecificGravityResultSection(result: GsResult) {
    DataPanel(title = stringResource(R.string.gs_results_title)) {
        ResultDisplay(
            title = stringResource(R.string.gs_specific_gravity),
            value = String.format(Locale.US, "%.3f", result.specificGravityAt20C),
            isPrimary = true
        )
        ResultDisplay(
            title = "Mass of Soil (Ws)",
            value = "${String.format(Locale.US, "%.2f", result.massOfSoil)} g"
        )
    }
}
