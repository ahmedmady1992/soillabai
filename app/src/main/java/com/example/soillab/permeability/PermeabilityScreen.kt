package com.example.soillab.permeability

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.BoreholeLinker
import com.example.soillab.ui.components.TitledTextField
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import android.content.Intent // Re-added for PDF viewing
import androidx.compose.ui.graphics.vector.ImageVector // Re-added if still needed
import androidx.compose.ui.draw.clip // Re-added if still needed
import androidx.compose.foundation.shape.RoundedCornerShape // Re-added if still needed
import androidx.compose.foundation.clickable // Re-added if still needed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermeabilityScreen(
    modifier: Modifier = Modifier,
    viewModel: PermeabilityViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }

    // --- User Messages ---
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // --- Borehole Linking Logic ---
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

    // --- UI Structure ---
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            PermeabilityDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(id = R.string.permeability_test), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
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
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(intent, context.getString(R.string.open_report)))
                                        } catch (e: Exception) {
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
                        onLinkClick = { showBoreholeSelector = true }, // Direct control
                        onUnlinkClick = { viewModel.onBoreholeUnlink() }
                    )
                }

                item {
                    SegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        onTestTypeChange = viewModel::onTestTypeChange,
                        selectedType = uiState.testType
                    )
                }

                if (uiState.testType == PermeabilityTestType.CONSTANT_HEAD) {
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

                if (uiState.isCalculated && uiState.permeabilityResult != null) {
                    item {
                        PermeabilityResultCard(result = uiState.permeabilityResult!!)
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
                value = uiState.constHeadSampleLength,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = newValue, a = uiState.constHeadSampleArea, h = uiState.constHeadHeadDiff, t = uiState.constHeadTime, q = uiState.constHeadQuantity) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_area_a),
                value = uiState.constHeadSampleArea,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = uiState.constHeadSampleLength, a = newValue, h = uiState.constHeadHeadDiff, t = uiState.constHeadTime, q = uiState.constHeadQuantity) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.constant_head_diff_h),
            value = uiState.constHeadHeadDiff,
            onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = uiState.constHeadSampleLength, a = uiState.constHeadSampleArea, h = newValue, t = uiState.constHeadTime, q = uiState.constHeadQuantity) },
            unit = "cm"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.time_t),
                value = uiState.constHeadTime,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = uiState.constHeadSampleLength, a = uiState.constHeadSampleArea, h = uiState.constHeadHeadDiff, t = newValue, q = uiState.constHeadQuantity) },
                unit = "sec"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.quantity_q),
                value = uiState.constHeadQuantity,
                onValueChange = { newValue -> viewModel.onConstHeadInputChanged(l = uiState.constHeadSampleLength, a = uiState.constHeadSampleArea, h = uiState.constHeadHeadDiff, t = uiState.constHeadTime, q = newValue) },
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
                value = uiState.fallHeadSampleLength,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = newValue, sampleArea = uiState.fallHeadSampleArea, standpipeArea = uiState.fallHeadStandpipeArea, initialHead = uiState.fallHeadInitialHead, finalHead = uiState.fallHeadFinalHead, time = uiState.fallHeadTime) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.sample_area_a),
                value = uiState.fallHeadSampleArea,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = uiState.fallHeadSampleLength, sampleArea = newValue, standpipeArea = uiState.fallHeadStandpipeArea, initialHead = uiState.fallHeadInitialHead, finalHead = uiState.fallHeadFinalHead, time = uiState.fallHeadTime) },
                unit = "cm²"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.standpipe_area_a),
            value = uiState.fallHeadStandpipeArea,
            onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = uiState.fallHeadSampleLength, sampleArea = uiState.fallHeadSampleArea, standpipeArea = newValue, initialHead = uiState.fallHeadInitialHead, finalHead = uiState.fallHeadFinalHead, time = uiState.fallHeadTime) },
            unit = "cm²"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.initial_head_h1),
                value = uiState.fallHeadInitialHead,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = uiState.fallHeadSampleLength, sampleArea = uiState.fallHeadSampleArea, standpipeArea = uiState.fallHeadStandpipeArea, initialHead = newValue, finalHead = uiState.fallHeadFinalHead, time = uiState.fallHeadTime) },
                unit = "cm"
            )
            TitledTextField(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.final_head_h2),
                value = uiState.fallHeadFinalHead,
                onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = uiState.fallHeadSampleLength, sampleArea = uiState.fallHeadSampleArea, standpipeArea = uiState.fallHeadStandpipeArea, initialHead = uiState.fallHeadInitialHead, finalHead = newValue, time = uiState.fallHeadTime) },
                unit = "cm"
            )
        }
        TitledTextField(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(R.string.time_t),
            value = uiState.fallHeadTime,
            onValueChange = { newValue -> viewModel.onFallHeadInputChanged(sampleLength = uiState.fallHeadSampleLength, sampleArea = uiState.fallHeadSampleArea, standpipeArea = uiState.fallHeadStandpipeArea, initialHead = uiState.fallHeadInitialHead, finalHead = uiState.fallHeadFinalHead, time = newValue) },
            unit = "sec"
        )
    }
}

@Composable
fun PermeabilityResultCard(result: Double) {
    val df = DecimalFormat("0.00E0") // Scientific notation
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