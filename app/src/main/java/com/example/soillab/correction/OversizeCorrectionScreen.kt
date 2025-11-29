package com.example.soillab.correction

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import com.example.soillab.reports.OversizeCorrectionReportRenderer
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OversizeCorrectionScreen(
    viewModel: OversizeCorrectionViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val project by viewModel.project.collectAsState()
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
            onBoreholeSelected = { projectSelected, borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = projectSelected.projectName,
                    clientName = projectSelected.clientName ?: "",
                    location = projectSelected.location ?: ""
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
            OversizeCorrectionDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Oversize Correction", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1pyR5JNMmIBCjB_ZKd0e4kNrpfJbTaeVf?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D4718")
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
                        IconButton(onClick = {
                            Toast.makeText(context, "Exporting PDF...", Toast.LENGTH_SHORT).show()
                            OversizeCorrectionReportRenderer.createPdf(context, uiState.report, project)
                        }, enabled = uiState.report.result != null) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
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
                    OversizeCorrectionInputParameters(
                        data = uiState.report.data,
                        onDataChange = viewModel::onDataChange
                    )
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadExampleData,
                        computeEnabled = !uiState.isLoading && uiState.report.data.percentFine.isNotBlank() && uiState.report.data.fineDryDensity.isNotBlank()
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            OversizeCorrectionResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OversizeCorrectionDrawerContent(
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
fun OversizeCorrectionInputParameters(
    data: OversizeCorrectionData,
    onDataChange: (OversizeCorrectionData) -> Unit
) {
    SectionCard(title = "Test Parameters", icon = Icons.Outlined.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = data.percentFine, onValueChange = { onDataChange(data.copy(percentFine = it)) }, label = "Percent Fine (Pf) (%)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.fineDryDensity, onValueChange = { onDataChange(data.copy(fineDryDensity = it)) }, label = "Fine Dry Density (γd,f)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.fineWaterContent, onValueChange = { onDataChange(data.copy(fineWaterContent = it)) }, label = "Fine Water Content (wf) (%)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.coarseSpecGravity, onValueChange = { onDataChange(data.copy(coarseSpecGravity = it)) }, label = "Coarse Specific Gravity (Gs,c)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.coarseWaterContent, onValueChange = { onDataChange(data.copy(coarseWaterContent = it)) }, label = "Coarse Water Content (wc) (%)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = data.unitWeightWater, onValueChange = { onDataChange(data.copy(unitWeightWater = it)) }, label = "Unit Weight of Water (γw) (g/cm³)", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun OversizeCorrectionResultSection(result: OversizeCorrectionResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = "Percent Fine (Pf)",
            value = "${String.format(Locale.US, "%.1f", result.percentFine)}%"
        )
        ResultDisplay(
            title = "Percent Coarse (Pc)",
            value = "${String.format(Locale.US, "%.1f", result.percentCoarse)}%"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = "Corrected Dry Density (γd,T)",
            value = "${String.format(Locale.US, "%.3f", result.correctedDryDensity)}",
            isPrimary = true
        )
        ResultDisplay(
            title = "Corrected Water Content (wT)",
            value = "${String.format(Locale.US, "%.1f", result.correctedWaterContent)}%",
            isPrimary = true
        )
    }
}
