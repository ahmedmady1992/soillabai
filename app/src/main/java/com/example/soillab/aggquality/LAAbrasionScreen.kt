package com.example.soillab.aggquality

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import com.example.soillab.reports.LAAbrasionReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LAAbrasionScreen(
    viewModel: LAAbrasionViewModel = hiltViewModel(),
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
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msg ->
            msg?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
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
            LADrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(id = R.string.agg_la_abrasion_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.back))
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1YV2dRU8P9Hwg-CtCIZuag4DbDLzikzWX?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM C131")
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
                            Icon(Icons.Default.Save, contentDescription = stringResource(id = R.string.save))
                        }
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                            if (report != null) {
                                LAAbrasionReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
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
                            value = uiState.selectedBorehole?.boreholeName ?: uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }

                item {
                    SectionCard(title = stringResource(id = R.string.measurements), icon = Icons.Outlined.Tune) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            NeuralInput(
                                value = uiState.laAbrasionData.grading,
                                onValueChange = {
                                    viewModel.onDataChange(uiState.laAbrasionData.copy(grading = it))
                                },
                                label = stringResource(id = R.string.agg_la_grading_label),
                                keyboardType = KeyboardType.Text
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeuralInput(
                                    value = uiState.laAbrasionData.initialWeight,
                                    onValueChange = {
                                        viewModel.onDataChange(uiState.laAbrasionData.copy(initialWeight = it))
                                    },
                                    label = stringResource(id = R.string.agg_initial_weight_g),
                                    modifier = Modifier.weight(1f)
                                )
                                NeuralInput(
                                    value = uiState.laAbrasionData.finalWeight,
                                    onValueChange = {
                                        viewModel.onDataChange(uiState.laAbrasionData.copy(finalWeight = it))
                                    },
                                    label = stringResource(id = R.string.agg_final_weight_g),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            NeuralInput(
                                value = uiState.laAbrasionData.specLimit,
                                onValueChange = {
                                    viewModel.onDataChange(uiState.laAbrasionData.copy(specLimit = it))
                                },
                                label = stringResource(id = R.string.agg_la_spec_limit_percent)
                            )
                        }
                    }
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculate() },
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.laAbrasionResult != null) {
                    item {
                        LAResultPanel(
                            data = uiState.laAbrasionData,
                            result = uiState.laAbrasionResult!!
                        )
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LADrawerContent(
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

            TestInfoSection(
                info = testInfo,
                onInfoChange = onTestInfoChange,
                isEnabled = true
            )
        }
    }
}

@Composable
fun LAResultPanel(
    data: LAAbrasionData,
    result: LAAbrasionResult
) {
    val specLimitValue = data.specLimit.toDoubleOrNull()
    val isPass = specLimitValue == null || result.percentLoss <= specLimitValue

    SectionCard(title = stringResource(id = R.string.agg_results_tab), icon = Icons.Default.Analytics) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            if (specLimitValue != null) {
                val text = if (isPass) stringResource(id = R.string.pass) else stringResource(id = R.string.fail)
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color, MaterialTheme.shapes.medium)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }


            ResultDisplay(title = stringResource(id = R.string.agg_initial_weight_g), value = "${data.initialWeight} g")
            ResultDisplay(title = stringResource(id = R.string.agg_final_weight_g), value = "${data.finalWeight} g")
            ResultDisplay(title = stringResource(id = R.string.agg_loss_weight_g), value = String.format(Locale.US, "%.1f g", result.lossWeight))

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            ResultDisplay(
                title = stringResource(id = R.string.agg_la_abrasion_loss),
                value = "${String.format(Locale.US, "%.1f", result.percentLoss)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}
