package com.example.soillab.relativesandtest

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PictureAsPdf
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
fun RelativeSandScreen(
    viewModel: RelativeSandViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(), // Injected for Borehole Selector
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        // Handle result if needed, e.g., show a toast that the PDF viewer was closed.
    }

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
            RelativeDensityDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Relative Density", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1wjPbyiu3judycveKSquFDHz7SEUpuLGR?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D4253 / D4254")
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

                        IconButton(onClick = {
                            viewModel.exportToPdf(
                                onComplete = { uri ->
                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.pdf_export_success),
                                            actionLabel = context.getString(R.string.open),
                                            duration = SnackbarDuration.Long
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, "application/pdf")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            pdfLauncher.launch(Intent.createChooser(intent, "Open PDF"))
                                        }
                                    }
                                },
                                onError = { errorMessage ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(errorMessage)
                                    }
                                }
                            )
                        }) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = stringResource(R.string.export_to_pdf))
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
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    RelativeDensityInputParameters(
                        data = uiState.report.data,
                        onDataChange = viewModel::onDataChange
                    )
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            RelativeDensityResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelativeDensityDrawerContent(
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
fun RelativeDensityInputParameters(
    data: RelativeDensityData,
    onDataChange: (RelativeDensityData) -> Unit
) {
    SectionCard(title = "Test Data", icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.wetSoilContainer, onValueChange = { onDataChange(data.copy(wetSoilContainer = it)) }, label = "Wet Soil + Container (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.containerWeight, onValueChange = { onDataChange(data.copy(containerWeight = it)) }, label = "Container (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.drySoilWeight, onValueChange = { onDataChange(data.copy(drySoilWeight = it)) }, label = "Dry Soil (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.volume, onValueChange = { onDataChange(data.copy(volume = it)) }, label = "Volume (cc)", keyboardType = KeyboardType.Decimal)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = data.maxDensity, onValueChange = { onDataChange(data.copy(maxDensity = it)) }, label = "Max Density (g/cc)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = data.minDensity, onValueChange = { onDataChange(data.copy(minDensity = it)) }, label = "Min Density (g/cc)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = data.requiredCompaction, onValueChange = { onDataChange(data.copy(requiredCompaction = it)) }, label = "Required Rel. Density (%)", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun RelativeDensityResultSection(result: RelativeDensityResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = "Moisture Content",
            value = "${String.format(Locale.US, "%.1f", result.moistureContent)}%"
        )
        ResultDisplay(
            title = "Dry Density",
            value = "${String.format(Locale.US, "%.3f", result.dryDensity)} g/cc"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = "Relative Density (Dr)",
            value = "${String.format(Locale.US, "%.1f", result.relativeDensity)}%",
            isPrimary = true,
            valueColor = if (result.isPass) com.example.soillab.ui.theme.Green500 else MaterialTheme.colorScheme.error
        )
    }
}
