package com.example.soillab.aggregate

import android.app.Activity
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
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgScreen(
    viewModel: AggregateSgViewModel = hiltViewModel(),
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
        RewardedAdManager.loadAd(context)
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
                viewModel.onBoreholeSelected(projectSelected, borehole)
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
            AggregateSgDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.agg_sg_abs_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1_jvOF4O0jsfGAMg7A89b6jgxga0V2tFV?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text(stringResource(R.string.agg_sg_astm_standard))
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = stringResource(R.string.open_specification_description),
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
                        IconButton(onClick = {
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        context.startActivity(pdfIntent)
                                    },
                                    onError = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }, enabled = uiState.result != null) {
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
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.test_method), icon = Icons.Outlined.Tune) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FilterChip(
                                selected = uiState.testType == AggregateSgTestType.COARSE,
                                onClick = { viewModel.onTestTypeChange(AggregateSgTestType.COARSE) },
                                label = { Text(stringResource(R.string.agg_coarse_c127)) }
                            )
                            FilterChip(
                                selected = uiState.testType == AggregateSgTestType.FINE,
                                onClick = { viewModel.onTestTypeChange(AggregateSgTestType.FINE) },
                                label = { Text(stringResource(R.string.agg_fine_c128)) }
                            )
                        }
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.measurements), icon = Icons.Outlined.Science) {
                        AnimatedVisibility(visible = uiState.testType == AggregateSgTestType.COARSE) {
                            CoarseAggDataInputs(
                                dryMass = uiState.data.coarseDryMass,
                                ssdMass = uiState.data.coarseSsdMass,
                                submergedMass = uiState.data.coarseSubmergedMass,
                                onDataChange = { dry, ssd, sub -> viewModel.onCoarseInputChanged(dry, ssd, sub) }
                            )
                        }
                        AnimatedVisibility(visible = uiState.testType == AggregateSgTestType.FINE) {
                            FineAggDataInputs(
                                dryMass = uiState.data.fineDryMass,
                                pycWater = uiState.data.pycnometerWaterMass,
                                pycSampleWater = uiState.data.pycnometerSampleWaterMass,
                                ssdMass = uiState.data.fineSsdMass,
                                onDataChange = { dry, pycWater, pycSampleWater, ssd -> viewModel.onFineInputChanged(dry, pycWater, pycSampleWater, ssd) }
                            )
                        }
                    }
                }

                item {
                    ActionButtons(
                        onCompute = viewModel::calculateSg,
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.result != null) {
                    item {
                        AggregateSgResultPanel(
                            bulkDry = uiState.result?.bulkDryGs,
                            bulkSsd = uiState.result?.bulkSsdGs,
                            apparent = uiState.result?.apparentGs,
                            absorption = uiState.result?.absorption
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateSgDrawerContent(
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
fun CoarseAggDataInputs(
    dryMass: String,
    ssdMass: String,
    submergedMass: String,
    onDataChange: (String, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, ssdMass, submergedMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, it, submergedMass) },
            label = stringResource(R.string.agg_ssd_mass_b) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
        NeuralInput(
            value = submergedMass,
            onValueChange = { onDataChange(dryMass, ssdMass, it) },
            label = stringResource(R.string.agg_submerged_mass_c) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
    }
}

@Composable
fun FineAggDataInputs(
    dryMass: String,
    pycWater: String,
    pycSampleWater: String,
    ssdMass: String,
    onDataChange: (String, String, String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuralInput(
            value = dryMass,
            onValueChange = { onDataChange(it, pycWater, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_dry_mass_a) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
        NeuralInput(
            value = pycWater,
            onValueChange = { onDataChange(dryMass, it, pycSampleWater, ssdMass) },
            label = stringResource(R.string.agg_pyc_water_b) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
        NeuralInput(
            value = pycSampleWater,
            onValueChange = { onDataChange(dryMass, pycWater, it, ssdMass) },
            label = stringResource(R.string.agg_pyc_sample_water_c) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
        NeuralInput(
            value = ssdMass,
            onValueChange = { onDataChange(dryMass, pycWater, pycSampleWater, it) },
            label = stringResource(R.string.agg_ssd_mass_s) + " (g)",
            keyboardType = KeyboardType.Decimal
        )
    }
}

@Composable
fun AggregateSgResultPanel(
    bulkDry: Double?,
    bulkSsd: Double?,
    apparent: Double?,
    absorption: Double?
) {
    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_dry_sg),
            value = bulkDry?.let { String.format(Locale.US, "%.3f", it) } ?: "-",
            isPrimary = true
        )
        ResultDisplay(
            title = stringResource(R.string.agg_bulk_ssd_sg),
            value = bulkSsd?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        ResultDisplay(
            title = stringResource(R.string.agg_apparent_sg),
            value = apparent?.let { String.format(Locale.US, "%.3f", it) } ?: "-"
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ResultDisplay(
            title = stringResource(R.string.agg_absorption),
            value = absorption?.let { String.format(Locale.US, "%.2f %%", it) } ?: "-",
            isPrimary = true
        )
    }
}
