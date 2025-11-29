package com.example.soillab.permeability

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.BoreholeLinker
import com.example.soillab.ui.components.TestInfoSection
import com.example.soillab.ui.components.TitledTextField
import com.example.soillab.ui.navigation.AppScreen
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityScreen(
    modifier: Modifier = Modifier,
    viewModel: PermeabilityViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PermeabilityDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(id = R.string.permeability_test), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(AppScreen.PERMEABILITY.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1K8-FYg_BspPFtXjTHZU0Jdi9K7j_rvPN?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D2434 / D5084")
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
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                        }
                        IconButton(
                            onClick = {
                                isExporting = true
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(pdfIntent, context.getString(R.string.open_report)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, context.getString(R.string.no_pdf_viewer_found), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { error ->
                                        isExporting = false
                                        Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !isExporting
                        ) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                 item {
                    BoreholeLinker(
                        selectedBorehole = uiState.selectedBorehole,
                        onLinkClick = { showBoreholeSelector = true },
                        onUnlinkClick = { viewModel.onBoreholeUnlink() }
                    )
                }

                item {
                    SegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        onTestTypeChange = viewModel::onTestTypeChange,
                        selectedType = uiState.report.testType
                    )
                }

                if (uiState.report.testType == PermeabilityTestType.CONSTANT_HEAD) {
                    item { ConstantHeadInputForm(uiState, viewModel) }
                } else {
                    item { FallingHeadInputForm(uiState, viewModel) }
                }

                item {
                    Button(
                        onClick = { viewModel.calculatePermeability() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        Text(stringResource(R.string.calculate_k))
                    }
                }

                if (uiState.isCalculated && uiState.report.result != null) {
                    item {
                        PermeabilityResultCard(result = uiState.report.result!!.permeability)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityDrawerContent(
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
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentedButtonRow(
    modifier: Modifier = Modifier,
    onTestTypeChange: (PermeabilityTestType) -> Unit,
    selectedType: PermeabilityTestType
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        SegmentedButton(
            selected = selectedType == PermeabilityTestType.CONSTANT_HEAD,
            onClick = { onTestTypeChange(PermeabilityTestType.CONSTANT_HEAD) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text(stringResource(R.string.constant_head))
        }
        SegmentedButton(
            selected = selectedType == PermeabilityTestType.FALLING_HEAD,
            onClick = { onTestTypeChange(PermeabilityTestType.FALLING_HEAD) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text(stringResource(R.string.falling_head))
        }
    }
}

@Composable
fun ConstantHeadInputForm(
    uiState: PermeabilityUiState,
    viewModel: PermeabilityViewModel
) {
    val data = uiState.report.data
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.constant_head_inputs_astm_d2434),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_length_l),
                value = data.constHeadSampleLength,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = newValue) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_area_a),
                value = data.constHeadSampleArea,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(a = newValue) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.constant_head_diff_h),
            value = data.constHeadHeadDiff,
            onValueChange = { newValue -> viewModel.onConstHeadInputChanged(h = newValue) },
            unit = "cm"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.time_t),
                value = data.constHeadTime,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(t = newValue) },
                unit = "sec"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.quantity_q),
                value = data.constHeadQuantity,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(q = newValue) },
                unit = "cm³"
            )
        }
    }
}

@Composable
fun FallingHeadInputForm(
    uiState: PermeabilityUiState,
    viewModel: PermeabilityViewModel
) {
    val data = uiState.report.data
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.falling_head_inputs_astm_d5084),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_length_l),
                value = data.fallHeadSampleLength,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = newValue) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_area_a),
                value = data.fallHeadSampleArea,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleArea = newValue) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.standpipe_area_a),
            value = data.fallHeadStandpipeArea,
            onValueChange = { newValue -> viewModel.onFallHeadInputChanged(standpipeArea = newValue) },
            unit = "cm²"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.initial_head_h1),
                value = data.fallHeadInitialHead,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(initialHead = newValue) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.final_head_h2),
                value = data.fallHeadFinalHead,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(finalHead = newValue) },
                unit = "cm"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.time_t),
            value = data.fallHeadTime,
            onValueChange = { newValue -> viewModel.onFallHeadInputChanged(time = newValue) },
            unit = "sec"
        )
    }
}

@Composable
fun PermeabilityResultCard(result: Double) {
    val df = DecimalFormat("0.00E0")
    val formattedResult = df.format(result)

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.permeability_k),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formattedResult,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "cm/s",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
