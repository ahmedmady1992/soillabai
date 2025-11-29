
package com.example.soillab.aggquality

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ListAlt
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
import com.example.soillab.reports.SandEquivalentReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandEquivalentScreen(
    viewModel: SandEquivalentViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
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
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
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
            SandEquivalentDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.sand_equivalent_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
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
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                            if (report != null) {
                                SandEquivalentReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                            } else {
                                Toast.makeText(context, "Please save the report first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                             Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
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

                item {
                    SectionCard(title = stringResource(R.string.sand_eq_setup_title), icon = Icons.Outlined.Tune) {
                        NeuralInput(
                            value = uiState.data.specLimit,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
                            label = stringResource(R.string.sand_eq_spec_limit)
                        )
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.sand_eq_readings_title), icon = Icons.Outlined.ListAlt) {
                         SandEquivalentReadingsInputs(
                            readings = uiState.data.readings,
                            onAddReading = viewModel::addReading,
                            onRemoveReading = viewModel::removeReading,
                            onReadingChange = viewModel::onReadingChange
                        )
                    }
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculate,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.result != null) {
                    item {
                        SandEquivalentResultPanel(
                            result = uiState.result!!,
                            specLimit = uiState.data.specLimit.toDoubleOrNull()
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun SandEquivalentReadingsInputs(
    readings: List<SandEquivalentReading>,
    onAddReading: () -> Unit,
    onRemoveReading: (Int) -> Unit,
    onReadingChange: (Int, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        readings.forEach { reading ->
            key(reading.id) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeuralInput(
                        value = reading.clayReading,
                        onValueChange = { onReadingChange(reading.id, it, reading.sandReading) },
                        label = stringResource(R.string.sand_eq_clay_reading),
                        modifier = Modifier.weight(1f)
                    )
                    NeuralInput(
                        value = reading.sandReading,
                        onValueChange = { onReadingChange(reading.id, reading.clayReading, it) },
                        label = stringResource(R.string.sand_eq_sand_reading),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveReading(reading.id) }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remove Reading",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onAddReading,
            modifier = Modifier.fillMaxWidth(),
            enabled = readings.size < 3
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.sand_eq_add_reading))
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandEquivalentDrawerContent(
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
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun SandEquivalentResultPanel(
    result: SandEquivalentResult,
    specLimit: Double?
) {
    val isPass = specLimit != null && result.averageResult >= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error

    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
         if (specLimit != null) {
                val (text, color) = if (isPass) {
                    Pair(stringResource(R.string.pass), Green500)
                } else {
                    Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
                }
                Box(
                    modifier = Modifier.fillMaxWidth().background(color, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = text, color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        ResultDisplay(
            title = stringResource(R.string.sand_eq_average_result),
            value = "${String.format(Locale.US, "%.0f", result.averageResult)}%",
            isPrimary = true,
            valueColor = resultColor
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text(
            text = stringResource(R.string.sand_eq_individual_results),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        result.individualResults.forEachIndexed { index, individualResult ->
            ResultDisplay(
                title = "Reading ${index + 1}",
                value = "${String.format(Locale.US, "%.0f", individualResult)}%",
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
