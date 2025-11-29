
package com.example.soillab.aggregate

import android.app.Activity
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
import androidx.compose.material.icons.outlined.Science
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
import com.example.soillab.reports.engine.renderers.UnitWeightReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.* // Import UUID
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightScreen(
    viewModel: UnitWeightViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateUp: () -> Unit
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

    LaunchedEffect(reportIdToLoad) { viewModel.loadReportForEditing(reportIdToLoad) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            UnitWeightDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Unit Weight", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1LLV8jaWwJAk5P9KXy4Rlch5X_NTze9qv?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM C29")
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
                        IconButton(onClick = {
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                val unitWeight = uiState.unitWeight
                                if (uiState.isCalculated && unitWeight != null) {
                                    val data = UnitWeightData(
                                        measureMass = uiState.measureMass,
                                        measurePlusAggMass = uiState.measurePlusAggMass,
                                        measureVolume = uiState.measureVolume,
                                        bulkDrySpecificGravity = uiState.bulkDrySpecificGravity
                                    )
                                    val result = UnitWeightResult(
                                        unitWeight = unitWeight,
                                        voidsPercent = uiState.voidsPercent
                                    )
                                    val boreholeId = uiState.selectedBorehole?.boreholeId?.toString() ?: ""

                                    val report = UnitWeightReport(
                                        id = uiState.currentReportId?.toString() ?: UUID.randomUUID().toString(),
                                        boreholeId = boreholeId,
                                        testInfo = uiState.testInfo,
                                        data = data,
                                        result = result
                                    )
                                    UnitWeightReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                                } else {
                                    Toast.makeText(context, "Please calculate the report first", Toast.LENGTH_SHORT).show()
                                }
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
                    SectionCard(title = "Measurements", icon = Icons.Outlined.Science) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                             NeuralInput(
                                value = uiState.measureMass,
                                onValueChange = { viewModel.onDataChange(m = it, s = uiState.measurePlusAggMass, v = uiState.measureVolume, gs = uiState.bulkDrySpecificGravity) },
                                label = "Measure Mass (kg)"
                            )
                            NeuralInput(
                                value = uiState.measurePlusAggMass,
                                onValueChange = { viewModel.onDataChange(m = uiState.measureMass, s = it, v = uiState.measureVolume, gs = uiState.bulkDrySpecificGravity) },
                                label = "Measure + Aggregate (kg)"
                            )
                            NeuralInput(
                                value = uiState.measureVolume,
                                onValueChange = { viewModel.onDataChange(m = uiState.measureMass, s = uiState.measurePlusAggMass, v = it, gs = uiState.bulkDrySpecificGravity) },
                                label = "Volume (m³)"
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            NeuralInput(
                                value = uiState.bulkDrySpecificGravity,
                                onValueChange = { viewModel.onDataChange(m = uiState.measureMass, s = uiState.measurePlusAggMass, v = uiState.measureVolume, gs = it) },
                                label = "Bulk Dry SG (Optional for Voids)"
                            )
                        }
                    }
                }
                item {
                    ActionButtons(onCompute = { viewModel.calculate() }, onLoadExample = viewModel::loadAndSaveSampleData)
                }

                if (uiState.isCalculated) {
                    item {
                        SectionCard(title = "Results", icon = Icons.Default.Analytics) {
                            ResultDisplay("Unit Weight", "${String.format(Locale.US, "%.1f", uiState.unitWeight)} kg/m³", isPrimary = true)
                            if (uiState.voidsPercent != null) {
                                ResultDisplay("Voids", "${String.format(Locale.US, "%.1f", uiState.voidsPercent)}%")
                            }
                        }
                    }
                }
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitWeightDrawerContent(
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
