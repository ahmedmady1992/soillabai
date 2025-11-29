
package com.example.soillab.aggquality

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayLumpsScreen(
    viewModel: ClayLumpsViewModel,
    projectViewModel: ProjectViewModel,
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Listen for side effects from the ViewModel
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is ClayLumpsViewModel.UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is ClayLumpsViewModel.UiEvent.ShowSnackbar -> {
                   scope.launch {
                       snackbarHostState.showSnackbar(event.message)
                   }
                }
                is ClayLumpsViewModel.UiEvent.RequestBoreholeLink -> {
                    showBoreholeSelector = true
                }
            }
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

    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ClayLumpsDrawerContent(
                onSaveReport = viewModel::saveReport,
                onExportPdf = { viewModel.exportReportToPdf(context) },
                onLoadExample = viewModel::loadExampleData,
                onEditHeader = { Toast.makeText(context, "Edit Header not implemented yet.", Toast.LENGTH_SHORT).show() }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.clay_lumps_title)) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.menu))
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = viewModel::calculate) {
                    Text(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        text = stringResource(id = R.string.calculate_btn)
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    BoreholeLinker(
                        selectedBorehole = uiState.selectedBorehole,
                        onLinkClick = { showBoreholeSelector = true },
                        onUnlinkClick = { viewModel.onBoreholeUnlink() }
                    )

                    TestInfoSection(
                        info = uiState.testInfo,
                        onInfoChange = viewModel::onTestInfoChange,
                        isEnabled = uiState.selectedBorehole == null
                    )

                    DataPanel(title = stringResource(R.string.clay_lumps_data_title)) {
                        OutlinedTextField(
                            value = uiState.data.initialWeight,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(initialWeight = it)) },
                            label = { Text(stringResource(R.string.clay_lumps_initial_weight)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.data.finalWeight,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(finalWeight = it)) },
                            label = { Text(stringResource(R.string.clay_lumps_final_weight)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.data.specLimit,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
                            label = { Text(stringResource(R.string.clay_lumps_spec_limit)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general))
                    }

                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { result ->
                            ClayLumpsResultPanel(
                                result = result,
                                specLimit = uiState.data.specLimit.toDoubleOrNull()
                            )
                        }
                    }

                    Spacer(Modifier.height(80.dp)) // Space for the FAB
                }

                AnimatedVisibility(
                    visible = uiState.isLoading,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun ClayLumpsDrawerContent(
    onSaveReport: () -> Unit,
    onExportPdf: () -> Unit,
    onLoadExample: () -> Unit,
    onEditHeader: () -> Unit,
) {
    ModalDrawerSheet {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(id = R.string.actions), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 16.dp))
            NavigationDrawerItem(
                label = { Text(stringResource(id = R.string.save)) },
                selected = false,
                onClick = onSaveReport
            )
            NavigationDrawerItem(
                label = { Text(stringResource(id = R.string.export_pdf)) },
                selected = false,
                onClick = onExportPdf
            )
            NavigationDrawerItem(
                label = { Text(stringResource(id = R.string.load_example_btn)) },
                selected = false,
                onClick = onLoadExample
            )
            NavigationDrawerItem(
                label = { Text(stringResource(id = R.string.edit_report_header)) },
                selected = false,
                onClick = onEditHeader
            )
        }
    }
}


@Composable
fun ClayLumpsResultPanel(
    result: ClayLumpsResult,
    specLimit: Double?
) {
    val isPass = specLimit != null && result.percentLoss <= specLimit
    val resultColor = when {
        specLimit == null -> MaterialTheme.colorScheme.primary
        isPass -> Green500
        else -> MaterialTheme.colorScheme.error
    }

    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(
            title = stringResource(R.string.clay_lumps_percent_loss),
            value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
            isPrimary = true,
            valueColor = resultColor
        )

        if (specLimit != null) {
            val (statusText, statusColor) = if (isPass) {
                stringResource(R.string.pass) to Green500
            } else {
                stringResource(R.string.fail) to MaterialTheme.colorScheme.error
            }

            Text(
                text = statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }

        Divider(modifier = Modifier.padding(vertical = 12.dp))

        ResultDisplay(
            title = stringResource(R.string.clay_lumps_weight_loss),
            value = "${String.format(Locale.US, "%.1f", result.weightLoss)} g",
            valueColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
