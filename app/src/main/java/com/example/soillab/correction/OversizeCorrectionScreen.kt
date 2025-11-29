
package com.example.soillab.correction

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.OversizeCorrectionReportRenderer
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OversizeCorrectionScreen(
    viewModel: OversizeCorrectionViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String, // Added reportIdToLoad parameter
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    // Load report if reportIdToLoad is not "new"
    LaunchedEffect(reportIdToLoad) {
        if (reportIdToLoad != "new") {
            viewModel.loadReport(reportIdToLoad)
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
     LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }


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
            OversizeCorrectionDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Oversize Correction", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Outlined.EditNote, "Edit Header") }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") }
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                            if (report != null) {
                                OversizeCorrectionReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                            } else {
                                Toast.makeText(context, "Please save the report first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, "Export PDF")
                        }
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
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item { OversizeInputPanel(data = uiState.data, onDataChange = viewModel::onDataChange) }
                item { ActionButtons(onCompute = viewModel::calculate, onLoadExample = viewModel::loadExampleData) }
                uiState.result?.let {
                    item { OversizeResultsPanel(result = it) }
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
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, "Close") }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun OversizeInputPanel(data: OversizeCorrectionData, onDataChange: (OversizeCorrectionData) -> Unit) {
    val percentFineNum = data.percentFine.toDoubleOrNull()
    val percentCoarse = if (percentFineNum != null && percentFineNum in 0.0..100.0) {
        (100.0 - percentFineNum).toString()
    } else { "" }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = stringResource(R.string.oversize_fine_fraction), icon = Icons.Outlined.Science) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(data.percentFine, { onDataChange(data.copy(percentFine = it)) }, stringResource(R.string.oversize_percent_fine), Modifier.weight(1f))
                NeuralInput(data.fineWaterContent, { onDataChange(data.copy(fineWaterContent = it)) }, stringResource(R.string.oversize_fine_water_content), Modifier.weight(1f))
            }
            NeuralInput(data.fineDryDensity, { onDataChange(data.copy(fineDryDensity = it)) }, stringResource(R.string.oversize_fine_dry_density))
        }

        SectionCard(title = stringResource(R.string.oversize_coarse_fraction), icon = Icons.Outlined.Science) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = percentCoarse, onValueChange = { }, readOnly = true,
                    label = { Text(stringResource(R.string.oversize_percent_coarse)) },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        disabledLabelColor = MaterialTheme.colorScheme.primary,
                        disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    enabled = false
                )
                NeuralInput(data.coarseWaterContent, { onDataChange(data.copy(coarseWaterContent = it)) }, stringResource(R.string.oversize_coarse_water_content), Modifier.weight(1f))
            }
            NeuralInput(data.coarseSpecGravity, { onDataChange(data.copy(coarseSpecGravity = it)) }, stringResource(R.string.oversize_coarse_spec_gravity))
            NeuralInput(data.unitWeightWater, { onDataChange(data.copy(unitWeightWater = it)) }, stringResource(R.string.oversize_unit_weight_water))
        }
    }
}

@Composable
fun OversizeResultsPanel(result: OversizeCorrectionResult) {
    SectionCard(title = stringResource(R.string.oversize_results), icon = Icons.Default.Analytics) {
        ResultDisplay(stringResource(R.string.oversize_corrected_density), String.format(Locale.US, "%.3f", result.correctedDryDensity), isPrimary = true)
        ResultDisplay(stringResource(R.string.oversize_corrected_water_content), String.format(Locale.US, "%.2f %%", result.correctedWaterContent), isPrimary = true)
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(stringResource(R.string.oversize_percent_fine), String.format(Locale.US, "%.1f %%", result.percentFine * 100))
        ResultDisplay(stringResource(R.string.oversize_percent_coarse), String.format(Locale.US, "%.1f %%", result.percentCoarse * 100))
    }
}
